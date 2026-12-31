package com.cinematography.adminapi.cinematography.service;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import com.cinematography.adminapi.cinematography.dtos.*;
import com.cinematography.adminapi.cinematography.entities.*;
import com.cinematography.adminapi.cinematography.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;
import org.springframework.transaction.support.*;
import org.springframework.data.domain.Page;
import org.springframework.dao.OptimisticLockingFailureException;
import com.cinematography.adminapi.cinematography.validator.*;
@Service @RequiredArgsConstructor
public class AuthenticationSettingsService {
    private final AuthenticationSettingsRepository repository;
    private final AuthenticationSettingsMapper mapper;
    private final AuthenticationSettingsHistoryService history;
    private final AuthenticationSettingsCacheService cache;
    private final AuthenticationPolicyImpactService impact;
    private final AuthenticationSettingsAccessService access;
    private final AuthenticationSettingsValidator validator;
    private final AuthenticationSettingsRestoreValidator restoreValidator;
    @org.springframework.beans.factory.annotation.Autowired private MfaGlobalPolicyRevocationService mfaRevocation;
    @org.springframework.beans.factory.annotation.Value("${app.mfa.enforcement-editing-enabled:false}") private boolean enforcementEditingEnabled;
    @org.springframework.beans.factory.annotation.Autowired private JdbcTemplate db;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.login-password:false}") private boolean policyEditing1;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.otp-rate:false}") private boolean policyEditing2;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.session-jwt:false}") private boolean policyEditing3;
    @org.springframework.beans.factory.annotation.Value("${app.session.reconciliation-enabled:false}") private boolean reconciliationEnabled;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.recovery-email:false}") private boolean policyEditing4;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.reauthentication:false}") private boolean policyEditing5;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.trusted-device:false}") private boolean policyEditing6;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.account-actions:false}") private boolean accountActions;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.retention:false}") private boolean retentionEditing;
    @org.springframework.beans.factory.annotation.Value("${microservice.security.session.cleanup.enabled:true}") private boolean cleanupEnabled;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.emergency-sessions:false}") private boolean emergencyEnabled;
    private static final Set<String> ENFORCEMENT = Set.of("mfaEnabled","mfaRequiredSuperAdmin","mfaRequiredAdmin");
    private AuthenticationSettingsValue load() { return repository.findById(1L).orElseThrow(AuthenticationSettingsException::unavailable); }
    private void validate(Object body,Validator v) {
        if(body==null) throw AuthenticationSettingsException.invalid();
        var errors=new BeanPropertyBindingResult(body,"authenticationSettings"); v.validate(body,errors);
        if(errors.hasErrors()) throw new AuthenticationSettingsException(HttpStatus.BAD_REQUEST,"Invalid fields: "+errors.getFieldErrors().stream().map(e->e.getField()).distinct().collect(java.util.stream.Collectors.joining(", ")));
    }
    private void version(AuthenticationSettingsValue current,Long expected) {
        if(!Objects.equals(current.getSettingsVersion(),expected)) throw AuthenticationSettingsException.conflict();
    }
    @Transactional public Map<String,Object> editability(String bearer){
        access.read(bearer);
        var fields = new TreeSet<String>();
        if (access.writesEnabled()) fields.addAll(writableFields());
        return Map.of("writesEnabled",access.writesEnabled(),"enforcementEditingEnabled",access.writesEnabled() && enforcementEditingEnabled,"editableFields",fields,"accountActionsEnabled",access.writesEnabled() && accountActions,"emergencySessionsEnabled",access.writesEnabled() && emergencyEnabled);
    }
    @Transactional public AuthenticationSettingsDetails current(String bearer) { access.read(bearer); return mapper.details(load()); }
    @Transactional public AuthenticationSettingsHistoryDetails defaults(String bearer) {
        access.read(bearer); var dto=new AuthenticationSettingsHistoryDetails(); org.springframework.beans.BeanUtils.copyProperties(history.version(0),dto); return dto;
    }
    @Transactional public Page<AuthenticationSettingsHistoryDetails> history(String bearer,int page,int size) { access.read(bearer); return history.page(page,size); }
    @Transactional public AuthenticationSettingsHistoryDetails historyVersion(String bearer,long version) {
        access.read(bearer); if(version<0) throw AuthenticationSettingsException.invalid();
        var dto=new AuthenticationSettingsHistoryDetails(); org.springframework.beans.BeanUtils.copyProperties(history.version(version),dto); return dto;
    }
    @Transactional public AuthenticationPolicyImpactDetails preview(String bearer,AuthenticationSettingsUpdateDetails body) {
        access.read(bearer); validate(body,validator); var current=load(); version(current,body.getExpectedVersion()); requireWritableChanges(mapper.changed(current,body)); return impact.preview(current,body);
    }
    @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
    public AuthenticationSettingsDetails update(String bearer,String password,HttpServletRequest request,AuthenticationSettingsUpdateDetails body) {
        var actor=access.write(bearer,password,request); validate(body,validator); return persist(load(),body,actor,null);
    }
    @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
    public AuthenticationSettingsDetails restore(String bearer,String password,HttpServletRequest request,AuthenticationSettingsRestoreDetails body) {
        var actor=access.write(bearer,password,request); validate(body,restoreValidator); var current=load(); version(current,body.getExpectedVersion());
        var next=history.restoreRequest(body.getRestoreVersion(),body.getExpectedVersion(),body.getChangeReason()); validate(next,validator); return persist(current,next,actor,body.getRestoreVersion());
    }
    @Transactional public AuthenticationPolicyImpactDetails restorePreview(String bearer,AuthenticationSettingsRestoreDetails body) {
        access.read(bearer); validate(body,restoreValidator); var current=load(); version(current,body.getExpectedVersion());
        var next=history.restoreRequest(body.getRestoreVersion(),body.getExpectedVersion(),body.getChangeReason()); validate(next,validator); requireWritableChanges(mapper.changed(current,next)); return impact.preview(current,next);
    }
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.password-history:false}") private boolean passwordHistoryEditing;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.alerts:false}") private boolean alertsEditing;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.password-expiry:false}") private boolean passwordExpiryEditing;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.trusted-device-activation:false}") private boolean trustedActivationEditing;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.maintenance:false}") private boolean maintenanceEditing;
    @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.authentication-switches:false}") private boolean authenticationSwitchesEditing;
    private Set<String> writableFields() {
        var allowed = new HashSet<>(Set.of("mfaChallengeExpiryMinutes","mfaMaxAttempts","mfaChallengeRetentionDays","mfaRecoveryCodeCount"));
        if(enforcementEditingEnabled) allowed.addAll(ENFORCEMENT);
        if(policyEditing1) allowed.addAll(Set.of("maxFailedLoginAttempts","accountLockDurationMinutes","passwordMinLength","passwordMaxLength","passwordUppercaseRequired","passwordLowercaseRequired","passwordNumericRequired","passwordSpecialCharRequired","passwordSpacesAllowed"));
        if(policyEditing2) allowed.addAll(Set.of("otpLength","otpExpiryMinutes","otpMaxAttempts","otpResendIntervalSeconds","otpMaxRequestsPerUserHour","passwordLoginIpMaxRequests","passwordLoginIpWindowSeconds","passwordLoginIdentifierMaxRequests","passwordLoginIdentifierWindowSeconds","otpIpSendMaxRequests","otpIpSendWindowSeconds","otpIpVerifyMaxRequests","otpIpVerifyWindowSeconds","otpDestinationMaxRequests","otpDestinationWindowSeconds"));
        if(policyEditing3 && reconciliationEnabled) allowed.addAll(Set.of("sessionIdleTimeoutMinutes","sessionWarningMinutes","sessionMaxDurationHours","multipleSessionsAllowed","maxActiveSessions","replaceOldestSessionAllowed","jwtAccessTokenExpiryMinutes","refreshTokenExpiryHours"));
        if(policyEditing4) allowed.addAll(Set.of("recoveryOtpLength","recoveryOtpExpiryMinutes","recoveryOtpMaxAttempts","recoveryOtpResendSeconds","passwordResetTokenExpiryMinutes","emailVerificationOtpLength","emailVerificationOtpExpiryMinutes","emailVerificationOtpMaxAttempts","emailVerificationResendSeconds","emailVerificationMaxRequestsHour","recoveryIpSendMaxRequests","recoveryIpSendWindowSeconds","recoveryEmailMaxRequests","recoveryEmailWindowSeconds","recoveryIpVerifyMaxRequests","recoveryIpVerifyWindowSeconds","passwordResetIpMaxRequests","passwordResetIpWindowSeconds","passwordChangeIpMaxRequests","passwordChangeIpWindowSeconds","passwordChangeUserMaxRequests","passwordChangeUserWindowSeconds"));
        if(policyEditing5) allowed.addAll(Set.of("reauthMaxAttempts","reauthLockDurationMinutes"));
        if(policyEditing6) allowed.addAll(Set.of("trustedDeviceValidityDays","maxTrustedDevicesPerUser"));
        if(retentionEditing && cleanupEnabled) allowed.addAll(Set.of("sessionAuditRetentionDays","refreshTokenRetentionDays"));
        if(passwordHistoryEditing) allowed.add("passwordHistoryCount");
        if(alertsEditing) allowed.addAll(Set.of("loginNotificationDefaultEnabled","securityAlertCooldownMinutes"));
        if(passwordExpiryEditing) allowed.addAll(Set.of("passwordExpiryDays","passwordFirstReminderDays","passwordSecondReminderDays"));
        if(trustedActivationEditing) allowed.addAll(Set.of("trustedDevicesEnabled"));
        if(maintenanceEditing) allowed.addAll(Set.of("maintenanceEnabled","maintenanceBlockNewLogins","maintenanceStartAt","maintenanceEndAt","maintenanceMessage"));
        if(authenticationSwitchesEditing) allowed.add("emailOtpLoginEnabled");
        return allowed;
    }
    private void requireWritableChanges(java.util.Collection<String> changed) {
        if(changed.contains("ipAccessEnabled") || changed.contains("ipAccessMode"))
            throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"IP activation requires dedicated verified recovery and enforcement workflow");
        if(!access.writesEnabled()) throw new AuthenticationSettingsException(HttpStatus.SERVICE_UNAVAILABLE,"Configuration writes disabled");
        if(!writableFields().containsAll(changed)) throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"Requested policy changes are not enabled");
    }
    private AuthenticationSettingsDetails persist(AuthenticationSettingsValue current,AuthenticationSettingsUpdateDetails body,AuthenticationSettingsAccessService.Actor actor,Long restored) {
        version(current,body.getExpectedVersion()); var changed=mapper.changed(current,body); if(changed.isEmpty()) throw AuthenticationSettingsException.conflict();
        requireWritableChanges(changed);
        long previous=current.getSettingsVersion(); String before=history.snapshot();
        mapper.apply(body,current); current.setModifiedAt(LocalDateTime.now(ZoneOffset.UTC)); current.setModifiedBy(actor.username()); current.setChangeReason(body.getChangeReason().strip());
        try { repository.saveAndFlush(current); } catch(OptimisticLockingFailureException ex) { throw AuthenticationSettingsException.conflict(); }
        long next=current.getSettingsVersion(); if(next!=previous+1) throw AuthenticationSettingsException.conflict();
        // The flushed policy row is locked until commit; enrollment and login use the same policy lock.
        if(changed.stream().anyMatch(ENFORCEMENT::contains)) {
            if(!Boolean.TRUE.equals(body.getMfaEnabled()) && db.queryForObject(
                "SELECT COUNT(*) FROM dbo.user_mfa WHERE enabled=1",Integer.class)>0)
                throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"Global MFA cannot be disabled while authenticators are enrolled");
            // Conservative initial rollout: require every active role-1 account to be enrolled
            // before either mandatory policy is enabled, regardless of its classification.
            if(Boolean.TRUE.equals(body.getMfaRequiredAdmin()) || Boolean.TRUE.equals(body.getMfaRequiredSuperAdmin())) {
                if(!Boolean.TRUE.equals(body.getMfaEnabled()))
                    throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"Mandatory MFA requires global MFA");
                if(db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.users WHERE role_id=1 AND status='ACTIVE' AND admin_locked=0",Long.class)==0)
                    throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"At least one active unlocked administrator is required");
                if(db.queryForObject("SELECT COUNT(*) FROM dbo.users u WHERE u.role_id=1 AND u.status='ACTIVE' AND NOT EXISTS (SELECT 1 FROM dbo.user_mfa m WHERE m.user_id=u.user_id AND m.enabled=1)",Integer.class)>0)
                    throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"All active administrators must enroll before mandatory MFA is enabled");
            }
        }
        if(changed.contains("trustedDevicesEnabled") && !Boolean.TRUE.equals(body.getTrustedDevicesEnabled()))
            db.update("UPDATE dbo.user_trusted_devices SET revoked_at=SYSUTCDATETIME(),revocation_reason='POLICY_DISABLED' WHERE revoked_at IS NULL");
        mfaRevocation.afterPolicyChange(changed);
        history.append(previous,next,before,history.snapshot(),changed,restored,actor,current.getChangeReason());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){ @Override public void afterCommit(){cache.invalidate();} });
        return mapper.details(current);
    }
}

