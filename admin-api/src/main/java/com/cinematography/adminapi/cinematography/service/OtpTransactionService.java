package com.cinematography.adminapi.cinematography.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.cinematography.adminapi.cinematography.config.OtpProperties;
import com.cinematography.adminapi.cinematography.dtos.VerifyOtpDetails;
import com.cinematography.adminapi.cinematography.entities.AdminUserValue;
import com.cinematography.adminapi.cinematography.entities.UserLoginOtpValue;
import com.cinematography.adminapi.cinematography.enums.OtpChannel;
import com.cinematography.adminapi.cinematography.enums.OtpPurpose;
import com.cinematography.adminapi.cinematography.enums.OtpStatus;
import com.cinematography.adminapi.cinematography.enums.LoginMethod;
import com.cinematography.adminapi.cinematography.repository.AdminUserRepository;
import com.cinematography.adminapi.cinematography.repository.UserLoginOtpRepository;
import com.cinematography.adminapi.cinematography.util.OtpUtil;
import com.cinematography.core.constants.CommonResponseCodes;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class OtpTransactionService {

        private static final String PURPOSE = OtpPurpose.LOGIN.name();

        private static final String SYSTEM = "SYSTEM";

        private final AdminUserRepository adminUserRepository;

        private final UserLoginOtpRepository otpRepository;

        private final OtpProperties otpProperties;

        private final OtpUtil otpUtility;
        private final LoginRiskService loginRisk;

        public record OtpDelivery(
                        String challengeId,
                        String email,
                        String name,
                        String otp, OtpPolicyService.Policy policy, LocalDateTime expiresAt) {

                @Override
                public String toString() {
                        return "OtpDelivery[REDACTED]";
                }
        }

        public record VerifiedUser(
                        Long userId,
                        String username,
                        String name,
                        String surname,
                        String email,
                        Long roleId) {
        }

        /**
         * Generate and persist an OTP.
         */
        @Transactional
        public Optional<OtpDelivery> createOtp(
                        String email,
                        String previousChallengeId, OtpPolicyService.Policy policy) {

                if (!otpProperties.isEnabled()
                                || !otpProperties.isEmailEnabled()) {

                        log.debug("OTP rejected: OTP or email channel disabled");
                        return Optional.empty();
                }

                String normalizedEmail = otpUtility.normalizeDestination(
                                email,
                                OtpChannel.EMAIL);

                List<AdminUserValue> users = adminUserRepository.findActiveUsersByEmail(
                                normalizedEmail);

                if (users.size() != 1) {

                        log.debug(
                                        "OTP rejected: Expected one active user, found {}",
                                        users.size());

                        return Optional.empty();
                }

                Long userId = users.get(0).getUserId();

                Optional<AdminUserValue> lockedUser = adminUserRepository.findByUserIdForUpdate(
                                userId);

                if (lockedUser.isEmpty()) {

                        log.debug("OTP rejected: User lock lookup returned no user");
                        return Optional.empty();
                }

                AdminUserValue user = lockedUser.get();

                LocalDateTime now = utcNow();

                if (!isEligible(user, now)) {

                        return Optional.empty();
                }

                if (!normalizedEmail.equals(
                                otpUtility.normalizeDestination(
                                                user.getEmail(),
                                                OtpChannel.EMAIL))) {

                        log.debug("OTP rejected: Email changed");
                        return Optional.empty();
                }

                // Recheck duplicate email accounts.
                if (adminUserRepository.findActiveUsersByEmail(
                                normalizedEmail).size() != 1) {

                        log.debug("OTP rejected: Duplicate active email");
                        return Optional.empty();
                }

                Optional<UserLoginOtpValue> latestOtp = otpRepository
                                .findFirstByUserIdAndOtpPurposeOrderByCreatedAtDesc(
                                                userId,
                                                PURPOSE);

                // Resend is allowed only for the latest challenge.
                if (previousChallengeId != null) {

                        if (latestOtp.isEmpty()
                                        || !latestOtp.get()
                                                        .getChallengeId()
                                                        .equals(previousChallengeId)) {

                                log.debug("OTP resend rejected: Challenge is not the latest challenge");
                                return Optional.empty();
                        }

                        String status = latestOtp.get().getOtpStatus();

                        if (!OtpStatus.SENT.name().equals(status)
                                        && !OtpStatus.EXPIRED.name().equals(status)
                                        && !OtpStatus.FAILED.name().equals(status)) {

                                log.debug("OTP resend rejected: Invalid OTP status {}", status);
                                return Optional.empty();
                        }

                        String currentDestinationHash = otpUtility.hashDestination(
                                        user.getEmail(),
                                        OtpChannel.EMAIL);

                        if (!currentDestinationHash.equals(
                                        latestOtp.get().getDestinationHash())) {

                                log.debug("OTP resend rejected: Destination hash mismatch");
                                return Optional.empty();
                        }
                }

                // Enforce resend cooldown.
                if (latestOtp.isPresent()) {

                        LocalDateTime nextAllowedTime = latestOtp.get().getResendAvailableAt() != null ? latestOtp.get().getResendAvailableAt() : latestOtp.get().getCreatedAt().plusSeconds(otpProperties.getResendIntervalSeconds());

                        if (now.isBefore(nextAllowedTime)) {

                                log.debug("OTP rejected: Resend cooldown active. Current time: {}, Next allowed time: {}", now, nextAllowedTime);
                                return Optional.empty();
                        }
                }

                LocalDateTime oneHourAgo = now.minusHours(1);

                long requestCount = otpRepository
                                .countByUserIdAndOtpPurposeAndCreatedAtGreaterThanEqual(
                                                userId,
                                                PURPOSE,
                                                oneHourAgo);

                if (requestCount >= policy.hourlyLimit()) {

                        log.debug("OTP rejected: Hourly request limit reached. Count: {}, Maximum: {}", requestCount, policy.hourlyLimit());
                        return Optional.empty();
                }

                long failedAttempts = otpRepository.countVerificationAttempts(
                                userId,
                                PURPOSE,
                                oneHourAgo);

                if (failedAttempts >= policy.maxAttempts()) {

                        log.debug("OTP rejected: Maximum failed verification attempts reached. Count: {}", failedAttempts);
                        return Optional.empty();
                }

                // Cancel existing active challenges.
                List<UserLoginOtpValue> activeOtps = otpRepository.findActiveOtps(
                                userId,
                                PURPOSE);

                for (UserLoginOtpValue activeOtp : activeOtps) {

                        activeOtp.setOtpStatus(
                                        OtpStatus.CANCELLED.name());

                        activeOtp.setModifiedAt(now);

                        activeOtp.setModifiedBy(SYSTEM);
                }

                otpRepository.saveAll(activeOtps);

                String otp = otpUtility.generateOtp(policy.length());

                String challengeId = otpUtility.generateChallengeId();

                String otpHash = otpUtility.hashOtp(
                                otp,
                                challengeId,
                                userId,
                                OtpPurpose.LOGIN);

                String destinationHash = otpUtility.hashDestination(
                                user.getEmail(),
                                OtpChannel.EMAIL);

                UserLoginOtpValue otpValue = UserLoginOtpValue.builder()
                                .challengeId(challengeId)
                                .userId(userId)
                                .otpHash(otpHash)
                                .otpChannel(OtpChannel.EMAIL.name())
                                .otpPurpose(PURPOSE)
                                .destinationHash(destinationHash)
                                .otpStatus(OtpStatus.PENDING.name())
                                .attemptCount(0)
                                .otpLength(policy.length()).policyVersion(policy.version()).resendAvailableAt(now.plusSeconds(policy.resendSeconds()))
                                .maxAttempts(
                                                policy.maxAttempts())
                                .expiresAt(
                                                now.plusMinutes(
                                                                policy.expiryMinutes()))
                                .build();

                otpValue.setCreatedAt(now);

                otpValue.setCreatedBy(SYSTEM);

                otpRepository.save(otpValue);

                return Optional.of(
                                new OtpDelivery(
                                                challengeId,
                                                user.getEmail(),
                                                user.getName(),
                                                otp, policy, otpValue.getExpiresAt()));
        }

        /**
         * Update OTP delivery status.
         */
        @Transactional
        public void updateDeliveryStatus(
                        String challengeId,
                        boolean delivered) {

                Optional<UserLoginOtpValue> initial = otpRepository.findByChallengeId(
                                challengeId);

                if (initial.isEmpty()) {
                        return;
                }

                // Always lock user before OTP record.
                if (adminUserRepository.findByUserIdForUpdate(
                                initial.get().getUserId()).isEmpty()) {

                        return;
                }

                otpRepository.findByChallengeIdForUpdate(
                                challengeId).ifPresent(otp -> {

                                        if (!OtpStatus.PENDING.name()
                                                        .equals(otp.getOtpStatus())) {

                                                return;
                                        }

                                        LocalDateTime now = utcNow();

                                        if (!otp.getExpiresAt().isAfter(now)) {

                                                otp.setOtpStatus(
                                                                OtpStatus.EXPIRED.name());

                                        } else if (delivered) {

                                                otp.setOtpStatus(
                                                                OtpStatus.SENT.name());

                                                otp.setSentAt(now);

                                        } else {

                                                otp.setOtpStatus(
                                                                OtpStatus.FAILED.name());
                                        }

                                        otp.setModifiedAt(now);

                                        otp.setModifiedBy(SYSTEM);

                                        otpRepository.save(otp);
                                });
        }

        /**
         * Find the registered email for a resend request.
         */
        @Transactional(readOnly = true)
        public Optional<String> findResendEmail(
                        String challengeId) {

                return otpRepository
                                .findByChallengeId(challengeId)
                                .filter(otp -> PURPOSE.equals(otp.getOtpPurpose()))
                                .filter(otp -> OtpChannel.EMAIL.name()
                                                .equals(otp.getOtpChannel()))
                                .flatMap(otp -> adminUserRepository.findById(
                                                otp.getUserId()))
                                .map(AdminUserValue::getEmail);
        }

        /**
         * Verify and consume an OTP.
         *
         * Invalid attempts return Optional.empty()
         * so that database updates are committed.
         */
        @Transactional
        public Optional<VerifiedUser> verifyAndConsume(
                        VerifyOtpDetails details) {

                if (!otpProperties.isEnabled()
                                || !otpProperties.isEmailEnabled()) {

                        return Optional.empty();
                }

                Optional<UserLoginOtpValue> initial = otpRepository.findByChallengeId(
                                details.getChallengeId());

                if (initial.isEmpty()) {

                        return Optional.empty();
                }

                Long userId = initial.get().getUserId();

                Optional<AdminUserValue> lockedUser = adminUserRepository.findByUserIdForUpdate(
                                userId);

                if (lockedUser.isEmpty()) {

                        return Optional.empty();
                }

                Optional<UserLoginOtpValue> lockedOtp = otpRepository.findByChallengeIdForUpdate(
                                details.getChallengeId());

                if (lockedOtp.isEmpty()) {

                        return Optional.empty();
                }

                AdminUserValue user = lockedUser.get();

                UserLoginOtpValue otp = lockedOtp.get();

                LocalDateTime now = utcNow();

                if (!OtpStatus.SENT.name()
                                .equals(otp.getOtpStatus())
                                || !PURPOSE.equals(otp.getOtpPurpose())
                                || !OtpChannel.EMAIL.name()
                                                .equals(otp.getOtpChannel())) {

                        return Optional.empty();
                }

                if (!otp.getExpiresAt().isAfter(now)) {

                        updateStatus(
                                        otp,
                                        OtpStatus.EXPIRED,
                                        now);

                        return Optional.empty();
                }

                if (!isEligible(user, now)) {

                        updateStatus(
                                        otp,
                                        OtpStatus.CANCELLED,
                                        now);

                        return Optional.empty();
                }

                String normalizedEmail = otpUtility.normalizeDestination(
                                user.getEmail(),
                                OtpChannel.EMAIL);

                String destinationHash = otpUtility.hashDestination(
                                user.getEmail(),
                                OtpChannel.EMAIL);

                if (!destinationHash.equals(otp.getDestinationHash())
                                || adminUserRepository
                                                .findActiveUsersByEmail(normalizedEmail)
                                                .size() != 1) {

                        updateStatus(
                                        otp,
                                        OtpStatus.CANCELLED,
                                        now);

                        return Optional.empty();
                }

                long failedAttempts = otpRepository.countVerificationAttempts(
                                userId,
                                PURPOSE,
                                now.minusHours(1));

                if (otp.getAttemptCount() >= otp.getMaxAttempts()
                                || failedAttempts >= otp.getMaxAttempts()) {

                        updateStatus(
                                        otp,
                                        OtpStatus.BLOCKED,
                                        now);

                        return Optional.empty();
                }

                boolean validOtp = details.getOtp() != null && details.getOtp().length() == (otp.getOtpLength() == null ? otpProperties.getLength() : otp.getOtpLength()) && otpUtility.verifyOtp(
                                details.getOtp(),
                                otp.getChallengeId(),
                                userId,
                                OtpPurpose.LOGIN,
                                otp.getOtpHash());

                if (!validOtp) {

                        otp.setAttemptCount(
                                        otp.getAttemptCount() + 1);

                        if (otp.getAttemptCount() >= otp.getMaxAttempts()
                                        || failedAttempts + 1 >= otp.getMaxAttempts()) {

                                otp.setOtpStatus(
                                                OtpStatus.BLOCKED.name());
                        }

                        otp.setModifiedAt(now);

                        otp.setModifiedBy(SYSTEM);

                        otpRepository.save(otp);
                        boolean blocked = OtpStatus.BLOCKED.name().equals(otp.getOtpStatus());
                        loginRisk.failure(userId,user.getUsername(),"EMAIL_OTP",blocked?"OTP_BLOCKED":"INCORRECT_OTP",blocked);

                        return Optional.empty();
                }

                // Correct OTP: consume it within this transaction.
                otp.setVerifiedAt(now);

                otp.setConsumedAt(now);

                updateStatus(
                                otp,
                                OtpStatus.CONSUMED,
                                now);

                user.setLoginDt(now);

                user.setLastLoginMethod(
                                LoginMethod.EMAIL_OTP.name());

                adminUserRepository.save(user);

                return Optional.of(
                                new VerifiedUser(
                                                user.getUserId(),
                                                user.getUsername(),
                                                user.getName(),
                                                user.getSurname(),
                                                user.getEmail(),
                                                user.getRoleId()));
        }

        private boolean isEligible(
                        AdminUserValue user,
                        LocalDateTime now) {

                if (user.isAdminLocked() || user.isForcePasswordChange()) return false;
                if (!"ACTIVE".equals(user.getStatus())) {

                        log.debug("OTP rejected: User is not active");
                        return false;
                }

                if (!user.isOtpLoginEnabled()) {

                        log.debug("OTP rejected: OTP login is disabled");
                        return false;
                }

                if (!user.isEmailVerified()) {

                        log.debug("OTP rejected: Email is not verified");
                        return false;
                }

                if (!StringUtils.hasText(user.getEmail())) {

                        log.debug("OTP rejected: Email is unavailable");
                        return false;
                }

                if (!StringUtils.hasText(user.getUsername())) {

                        log.debug("OTP rejected: Username is unavailable");
                        return false;
                }

                if (user.getExpiry() == null
                                || !user.getExpiry().isAfter(now)) {

                        log.debug("OTP rejected: Account has expired");
                        return false;
                }

                if (user.getRoleId() == null
                                || !otpProperties.getAllowedRoleIds()
                                                .contains(user.getRoleId())) {

                        log.debug("OTP rejected: User role is not allowed");
                        return false;
                }

                log.debug("OTP user eligibility validation successful");

                return true;
        }

        private void updateStatus(
                        UserLoginOtpValue otp,
                        OtpStatus status,
                        LocalDateTime now) {

                otp.setOtpStatus(status.name());

                otp.setModifiedAt(now);

                otp.setModifiedBy(SYSTEM);

                otpRepository.save(otp);
        }

        private LocalDateTime utcNow() {

                return LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID);
        }
}
