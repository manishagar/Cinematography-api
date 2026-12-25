package com.cinematography.adminapi.cinematography.service;

import java.util.Collection;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MfaGlobalPolicyRevocationService {
    private final JdbcTemplate db;
    private static final Set<String> ENFORCEMENT = Set.of(
        "mfaEnabled", "mfaRequiredSuperAdmin", "mfaRequiredAdmin");

    // Caller must have flushed the policy update in the same transaction.
    @Transactional(propagation = Propagation.MANDATORY)
    public void afterPolicyChange(Collection<String> changed) {
        if (changed.stream().noneMatch(ENFORCEMENT::contains)) return;
        // Retire pending login challenges on enforcement changes.
        db.update("UPDATE dbo.user_mfa_challenges SET consumed=1, consumed_at=SYSUTCDATETIME() WHERE consumed=0");
        // Pending enrollments retain their version and are rejected by the existing activation check.
        // Enforcement editing remains forbidden in AuthenticationSettingsService.
        // This branch is infrastructure for a later, separately reviewed unlock.
        db.update("""
            INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,description,created_by)
            SELECT s.session_id,s.user_id,u.username,s.login_method,'SESSION_REVOKED','SUCCESS','MFA_POLICY_CHANGED','SYSTEM'
            FROM dbo.user_sessions s WITH (UPDLOCK,HOLDLOCK)
            JOIN dbo.users u ON u.user_id=s.user_id
            WHERE s.session_status='ACTIVE'
            """);
        db.update("""
            UPDATE dbo.user_sessions SET session_status='REVOKED',revoked_at=SYSUTCDATETIME(),
              revocation_reason='MFA_POLICY_CHANGED',modified_at=SYSUTCDATETIME(),modified_by='SYSTEM'
            WHERE session_status='ACTIVE'
            """);
        db.update("""
            UPDATE t SET token_status='REVOKED',revoked_at=SYSUTCDATETIME(),
              revocation_reason='MFA_POLICY_CHANGED',modified_at=SYSUTCDATETIME(),modified_by='SYSTEM'
            FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id
            WHERE t.token_status='ACTIVE' AND s.session_status='REVOKED' AND s.revocation_reason='MFA_POLICY_CHANGED'
            """);
    }
}
