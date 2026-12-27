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
@Service @RequiredArgsConstructor
public class AuthenticationPolicyImpactService {
    private final JdbcTemplate db;
    private final AuthenticationSettingsMapper mapper;
    public AuthenticationPolicyImpactDetails preview(AuthenticationSettingsValue current, AuthenticationSettingsUpdateDetails next) {
        var result=new AuthenticationPolicyImpactDetails(); result.setExpectedVersion(current.getSettingsVersion());
        var changes=mapper.changed(current,next);
        var warnings=new ArrayList<String>();
        if(changes.contains("emailOtpLoginEnabled")) warnings.add("Email OTP switch affects new OTP login and challenge completion. Password login must remain available; verify a working administrator password before disabling OTP.");
        if(changes.stream().anyMatch(Set.of("maintenanceEnabled","maintenanceBlockNewLogins","maintenanceStartAt","maintenanceEndAt","maintenanceMessage")::contains))
            warnings.add("UTC maintenance window blocks new password and email OTP logins, including MFA completion. Existing sessions are not revoked. Disable the runtime flag and restart to recover login access.");
        if(changes.stream().anyMatch(Set.of("trustedDevicesEnabled")::contains)) warnings.add("Disabling trusted devices revokes all existing device tokens. Re-enabling requires new enrollment. Device trust never bypasses MFA.");
        if(changes.stream().anyMatch(Set.of("passwordExpiryDays","passwordFirstReminderDays","passwordSecondReminderDays")::contains)) warnings.add("Expiry duration applies to subsequent password changes; existing expiry dates and sent reminder flags are not reset.");
        if(changes.stream().anyMatch(Set.of("loginNotificationDefaultEnabled","securityAlertCooldownMinutes")::contains)) warnings.add("Default applies only where no stored user preference exists; cooldown applies to blocked-login alerts, not new-device alerts.");
        warnings.add("Estimate at preview time; concurrent activity may change the result.");
        if (changes.contains("passwordHistoryCount")) warnings.add("Password history changes apply to subsequent password operations; previously deleted history cannot be recovered.");
        if (changes.stream().anyMatch(Set.of("mfaEnabled","mfaRequiredSuperAdmin","mfaRequiredAdmin")::contains)) {
            long active = db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_sessions WHERE session_status='ACTIVE'", Long.class);
            result.setAffectedSessions(active);
            warnings.add("MFA enforcement changes revoke all active sessions and associated refresh tokens, including your session.");
            if (!Boolean.TRUE.equals(next.getMfaEnabled()) && db.queryForObject("SELECT COUNT(*) FROM dbo.user_mfa WHERE enabled=1", Integer.class)>0)
                warnings.add("Blocked: enrolled authenticators exist.");
            if ((Boolean.TRUE.equals(next.getMfaRequiredAdmin()) || Boolean.TRUE.equals(next.getMfaRequiredSuperAdmin())) && db.queryForObject("SELECT COUNT(*) FROM dbo.users u WHERE u.role_id=1 AND u.status='ACTIVE' AND NOT EXISTS (SELECT 1 FROM dbo.user_mfa m WHERE m.user_id=u.user_id AND m.enabled=1)", Integer.class)>0)
                warnings.add("Blocked: active administrators must enroll first.");
            result.setWarnings(List.copyOf(warnings)); return result;
        }
        if (changes.stream().noneMatch(Set.of("sessionIdleTimeoutMinutes","sessionMaxDurationHours","maxActiveSessions","multipleSessionsAllowed")::contains)) {
            result.setAffectedSessions(0L); warnings.add("No immediate session reconciliation estimated. Policy changes apply through existing runtime services; issued credentials may retain their original expiry."); result.setWarnings(List.copyOf(warnings)); return result;
        }
        warnings.add("Session reconciliation is asynchronous when enabled; existing sessions may be shortened or revoked.");
        var rows=db.query("SELECT user_id,session_id,login_at,last_activity_at,idle_expires_at,expires_at FROM dbo.user_sessions WHERE session_status='ACTIVE' AND expires_at>SYSUTCDATETIME() AND idle_expires_at>SYSUTCDATETIME()",(r,i)->Map.entry(r.getLong(1),new SessionPolicyReconciliationService.Row(r.getString(2),r.getObject(3,LocalDateTime.class),r.getObject(4,LocalDateTime.class),r.getObject(5,LocalDateTime.class),r.getObject(6,LocalDateTime.class))));
        var grouped=new HashMap<Long,List<SessionPolicyReconciliationService.Row>>();
        for(var row:rows)grouped.computeIfAbsent(row.getKey(),k->new ArrayList<>()).add(row.getValue());
        long affected=0, revoked=0; var now=LocalDateTime.now(ZoneOffset.UTC);
        for(var group:grouped.values()) {var plan=SessionPolicyReconciliationService.plan(group,next.getSessionIdleTimeoutMinutes(),next.getSessionMaxDurationHours(),next.getMaxActiveSessions(),now); affected+=plan.size();revoked+=plan.stream().filter(SessionPolicyReconciliationService.Decision::revoke).count();}
        result.setAffectedSessions(affected);warnings.add("Estimated revocations: "+revoked);warnings.add("Changed policy fields: "+changes.size());
        result.setWarnings(List.copyOf(warnings)); return result;
    }
}

