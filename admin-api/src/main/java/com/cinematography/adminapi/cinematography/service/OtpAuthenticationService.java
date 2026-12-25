package com.cinematography.adminapi.cinematography.service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.cinematography.adminapi.cinematography.config.OtpProperties;
import com.cinematography.adminapi.cinematography.dtos.ApiResponseCode;
import com.cinematography.adminapi.cinematography.dtos.SendOtpDetails;
import com.cinematography.adminapi.cinematography.dtos.VerifyOtpDetails;
import com.cinematography.adminapi.cinematography.dtos.ResendOtpDetails;
import com.cinematography.adminapi.cinematography.dtos.OtpResponseDetails;
import com.cinematography.adminapi.cinematography.dtos.OtpLoginResponseDetails;
import com.cinematography.adminapi.cinematography.enums.OtpChannel;
import com.cinematography.adminapi.cinematography.enums.LoginMethod;
import com.cinematography.adminapi.cinematography.util.OtpUtil;
import com.cinematography.adminapi.exception.OtpAuthenticationException;
import com.cinematography.cust.service.JwtService;
import org.springframework.core.task.TaskRejectedException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class OtpAuthenticationService {

    private final org.springframework.jdbc.core.JdbcTemplate db;
    private final MfaPolicyService mfaPolicy;
    private final MfaChallengeService mfaChallenges;
    private final SessionAuthenticationService sessions;
    private final LoginPolicyService loginPolicy;
    private final OtpPolicyService otpPolicy;
    private final OtpProperties otpProperties;
    private final CaptchaAttemptGate captchaGate;
    private final CaptchaVerifier captcha;

    private final OtpUtil otpUtility;

    private final OtpTransactionService otpTransactionService;

    private final EmailService emailService;

    private final JwtService jwtService;
    private final OtpRateLimitService otpRateLimitService;
    private final OtpEmailDeliveryService otpEmailDeliveryService;

    @Value("${microservice.security.jwt.expiration-time}")
    private long jwtExpirationTime;

    @Value("${microservice.security.otp.jwt-issuer:}")
    private String jwtIssuer;


    /**
     * Send OTP for authentication.
     */
    public OtpResponseDetails sendOtp(
        SendOtpDetails details) {

    validateOtpEnabled();
    var policy = otpPolicy.current();

    if (!OtpChannel.EMAIL.equals(
            details.getOtpChannel())
            || !otpProperties.isEmailEnabled()) {

        throw new OtpAuthenticationException(
                "Selected OTP channel is unavailable.",
                400);
    }

    String email =
            otpUtility.normalizeDestination(
                    details.getIdentifier(),
                    OtpChannel.EMAIL);

    // NEW: Destination-level rate limit.
    if (!otpRateLimitService.allowDestinationSend(email)) {

        return buildOtpResponse(
                otpUtility.generateChallengeId(),
                otpUtility.maskEmail(email), policy);
    }

    Optional<OtpTransactionService.OtpDelivery> delivery =
            otpTransactionService.createOtp(
                    email,
                    null, policy);

    String challengeId =
            otpUtility.generateChallengeId();

    if (delivery.isPresent()) {

        challengeId =
                delivery.get().challengeId();

        deliverOtp(delivery.get());
    }

    // Same response for eligible and ineligible accounts.
    return buildOtpResponse(
            challengeId,
            otpUtility.maskEmail(email), policy);
}


    /**
     * Resend OTP using the previous challenge.
     */
    public OtpResponseDetails resendOtp(ResendOtpDetails details) {
        validateOtpEnabled();
    var policy = otpPolicy.current();
        String previousChallengeId = UUID.fromString(details.getChallengeId()).toString();
        Optional<String> email = otpTransactionService.findResendEmail(previousChallengeId);
        if (email.isEmpty()) {
            log.debug("OTP resend rejected: challenge unavailable");
            throw new OtpAuthenticationException("Unable to resend OTP.", 400);
        }
        String normalizedEmail = otpUtility.normalizeDestination(email.get(), OtpChannel.EMAIL);
        if (!otpRateLimitService.allowDestinationSend(normalizedEmail)) {
            log.debug("OTP resend rejected: destination rate limit");
            throw new OtpAuthenticationException("Too many requests. Please try again later.", 429);
        }
        Optional<OtpTransactionService.OtpDelivery> delivery =
                otpTransactionService.createOtp(normalizedEmail, previousChallengeId, policy);
        if (delivery.isEmpty()) {
            log.debug("OTP resend rejected: generation validation failed");
            throw new OtpAuthenticationException("Unable to resend OTP.", 400);
        }
        deliverOtp(delivery.get());
        return buildOtpResponse(delivery.get().challengeId(), null, policy);
    }


    /**
     * Verify OTP and generate JWT.
     */
    public static final class OtpRejectedException extends OtpAuthenticationException {
        public OtpRejectedException() { super("Invalid or expired OTP. Please try again.", 401); }
    }

    @org.springframework.transaction.annotation.Transactional(noRollbackFor = OtpRejectedException.class)
    public OtpLoginResponseDetails verifyOtp(
            VerifyOtpDetails details, String clientIp, jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {

        validateOtpEnabled();
        if(captchaGate.required(clientIp,"OTP")&&!captcha.verify(details.getCaptchaToken()))throw new OtpAuthenticationException("CAPTCHA_REQUIRED",428);

        if (!StringUtils.hasText(jwtIssuer)
                || jwtExpirationTime <= 0) {

            throw new OtpAuthenticationException(
                    "OTP authentication is unavailable.",
                    503);
        }

        details.setChallengeId(
                UUID.fromString(
                        details.getChallengeId())
                        .toString());

        validateOtpEnabledLocked();
        var policy = mfaPolicy.currentLocked();
        Optional<OtpTransactionService.VerifiedUser> result =
                otpTransactionService.verifyAndConsume(
                        details);

        if (result.isEmpty()) {

            throw new OtpRejectedException();
        }

        OtpTransactionService.VerifiedUser user =
                result.get();

        boolean enrolled = Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.user_mfa WHERE user_id=? AND enabled=1) THEN 1 ELSE 0 END", Boolean.class, user.userId()));
        if (enrolled || mfaPolicy.required(policy,user.userId())) {
            if (!enrolled || !policy.enabled()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "MFA unavailable or enrollment required");
            var challenge = mfaChallenges.create(user.userId(), "EMAIL_OTP");
            return OtpLoginResponseDetails.builder().mfaChallengeId(challenge.challengeId()).mfaExpiresInSeconds(challenge.expiresInSeconds()).build();
        }
        var login = issueLegacy(user);
        login.setToken(sessions.start(login.getToken(), "EMAIL_OTP", request, response));
        return login;
    }

    // Only an ordinary rejected verification commits its failed-attempt update.
    // Any later failure must roll back challenge, recovery code and session writes.
    public static final class MfaRejectedException extends OtpAuthenticationException {
        public MfaRejectedException(int status) { super("MFA verification failed", status); }
    }

    @org.springframework.transaction.annotation.Transactional(noRollbackFor = MfaRejectedException.class)
    public OtpLoginResponseDetails finishMfa(VerifyOtpDetails details, jakarta.servlet.http.HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {
        validateOtpEnabledLocked();
        mfaPolicy.currentLocked();
        var verification = mfaChallenges.verifyFor(details.getChallengeId(), details.getOtp(), null, "EMAIL_OTP");
        if (verification.outcome() != MfaChallengeService.Outcome.VERIFIED)
            throw new MfaRejectedException(verification.outcome() == MfaChallengeService.Outcome.LOCKED ? 429 : 401);
        var users = db.query("SELECT user_id,username,name,surname,email,role_id FROM dbo.users WHERE user_id=? AND status='ACTIVE' AND admin_locked=0 AND force_password_change=0 AND otp_login_enabled=1 AND email_verified=1 AND expiry>? AND (account_locked_until IS NULL OR account_locked_until<=SYSUTCDATETIME())", (r,i)->new OtpTransactionService.VerifiedUser(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getLong(6)), verification.userId(), java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kolkata")));
        if (users.isEmpty() || !otpProperties.getAllowedRoleIds().contains(users.getFirst().roleId()))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        var result = issueLegacy(users.getFirst());
        result.setToken(sessions.startAfterEmailOtpMfa(result.getToken(), request, response));
        return result;
    }

    private OtpLoginResponseDetails issueLegacy(OtpTransactionService.VerifiedUser user) {
        Map<String, Object> claims =
                new HashMap<>();

        claims.put("typ", "JWT");

        claims.put("iss", jwtIssuer);

        claims.put("username", user.username());

        claims.put(
                ApiResponseCode.EMAILID,
                user.email());

        claims.put("userId", user.userId());

        claims.put("roleId", user.roleId());

        claims.put(
                "loginMethod",
                LoginMethod.EMAIL_OTP.name());

        String token = jwtService.generateToken(
                user.username(),
                claims);

        return OtpLoginResponseDetails.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInSeconds(
                        jwtExpirationTime / 1000L)
                .userId(user.userId())
                .username(user.username())
                .name(user.name())
                .surname(user.surname())
                .roleId(user.roleId())
                .loginMethod(LoginMethod.EMAIL_OTP)
                .build();
    }


    /**
     * Deliver OTP without holding a database lock.
     */
    /**
 * Submit OTP email for asynchronous delivery
 * without blocking the HTTP request.
 */
private void deliverOtp(
        OtpTransactionService.OtpDelivery delivery) {

    try {

        otpEmailDeliveryService.deliverOtp(delivery);

    } catch (TaskRejectedException ex) {

        otpEmailDeliveryService.handleRejectedDelivery(
                delivery.challengeId());
    }
}


    private OtpResponseDetails buildOtpResponse(
            String challengeId,
            String maskedDestination, OtpPolicyService.Policy policy) {

        return OtpResponseDetails.builder()
                .challengeId(challengeId)
                .otpChannel(OtpChannel.EMAIL)
                .maskedDestination(maskedDestination)
                .otpLength(policy.length())
                .expiresInSeconds(
                    policy.expiryMinutes() * 60L)
                .resendAfterSeconds(
                    (long) policy.resendSeconds())
                .build();
    }


    private void validateOtpEnabledLocked() {
        if (!otpProperties.isEnabled() || !loginPolicy.currentLocked().emailOtp())
            throw new OtpAuthenticationException("OTP authentication is unavailable.", 503);
    }

    private void validateOtpEnabled() {

        boolean enabled;
        try { enabled=loginPolicy.current().emailOtp(); } catch(org.springframework.web.server.ResponseStatusException e){throw new OtpAuthenticationException("OTP authentication is unavailable.",503);}
        if (!enabled || !otpProperties.isEnabled()) {

            throw new OtpAuthenticationException(
                    "OTP authentication is unavailable.",
                    503);
        }
    }
}