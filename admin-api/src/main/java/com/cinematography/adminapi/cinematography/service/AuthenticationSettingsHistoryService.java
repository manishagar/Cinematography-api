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
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.transaction.annotation.Propagation;
@Service @RequiredArgsConstructor
public class AuthenticationSettingsHistoryService {
    private final AuthenticationSettingsHistoryRepository repository;
    private final JdbcTemplate db;
    public String snapshot() {
        // Scalar subquery prevents SQL Server from returning long JSON in multiple rows.
        String json = db.queryForObject("SELECT (SELECT * FROM dbo.authentication_settings WHERE settings_id=1 FOR JSON PATH, INCLUDE_NULL_VALUES, WITHOUT_ARRAY_WRAPPER)", String.class);
        if (json == null || json.isBlank()) throw AuthenticationSettingsException.unavailable();
        return json;
    }
    public AuthenticationSettingsHistoryValue version(long version) {
        return repository.findBySettingsIdAndNewVersion(1L,version).orElseThrow(() -> new AuthenticationSettingsException(HttpStatus.NOT_FOUND,"Configuration version not found"));
    }
    public AuthenticationSettingsUpdateDetails restoreRequest(long version,long expected,String reason) {
        var history=version(version);
        if (!Integer.valueOf(1).equals(history.getSnapshotSchemaVersion())) throw AuthenticationSettingsException.invalid();
        var rows=db.query("SELECT * FROM OPENJSON(?) WITH ([password_login_enabled] bit, [email_otp_login_enabled] bit, [mobile_otp_login_enabled] bit, [max_failed_login_attempts] int, [account_lock_duration_minutes] int, [password_min_length] int, [password_max_length] int, [password_uppercase_required] bit, [password_lowercase_required] bit, [password_numeric_required] bit, [password_special_char_required] bit, [password_spaces_allowed] bit, [password_expiry_enabled] bit, [password_expiry_days] int, [password_first_reminder_days] int, [password_second_reminder_days] int, [password_history_count] int, [compromised_password_check_enabled] bit, [otp_length] int, [otp_expiry_minutes] int, [otp_max_attempts] int, [otp_resend_interval_seconds] int, [otp_max_requests_per_user_hour] int, [password_recovery_enabled] bit, [recovery_otp_length] int, [recovery_otp_expiry_minutes] int, [recovery_otp_max_attempts] int, [recovery_otp_resend_seconds] int, [password_reset_token_expiry_minutes] int, [email_verification_enabled] bit, [email_change_enabled] bit, [email_verification_otp_length] int, [email_verification_otp_expiry_minutes] int, [email_verification_otp_max_attempts] int, [email_verification_resend_seconds] int, [email_verification_max_requests_hour] int, [password_login_ip_max_requests] int, [password_login_ip_window_seconds] int, [password_login_identifier_max_requests] int, [password_login_identifier_window_seconds] int, [otp_ip_send_max_requests] int, [otp_ip_send_window_seconds] int, [otp_ip_verify_max_requests] int, [otp_ip_verify_window_seconds] int, [otp_destination_max_requests] int, [otp_destination_window_seconds] int, [recovery_ip_send_max_requests] int, [recovery_ip_send_window_seconds] int, [recovery_email_max_requests] int, [recovery_email_window_seconds] int, [recovery_ip_verify_max_requests] int, [recovery_ip_verify_window_seconds] int, [password_reset_ip_max_requests] int, [password_reset_ip_window_seconds] int, [password_change_ip_max_requests] int, [password_change_ip_window_seconds] int, [password_change_user_max_requests] int, [password_change_user_window_seconds] int, [captcha_enabled] bit, [captcha_free_attempts] int, [captcha_window_seconds] int, [session_idle_timeout_minutes] int, [session_warning_minutes] int, [session_max_duration_hours] int, [multiple_sessions_allowed] bit, [max_active_sessions] int, [replace_oldest_session_allowed] bit, [jwt_access_token_expiry_minutes] int, [refresh_token_expiry_hours] int, [refresh_token_retention_days] int, [login_notification_default_enabled] bit, [security_alert_cooldown_minutes] int, [trusted_devices_enabled] bit, [trusted_device_validity_days] int, [max_trusted_devices_per_user] int, [mfa_enabled] bit, [mfa_required_super_admin] bit, [mfa_required_admin] bit, [mfa_challenge_expiry_minutes] int, [mfa_max_attempts] int, [mfa_recovery_code_count] int, [ip_access_enabled] bit, [ip_access_mode] nvarchar(max), [reauth_validity_minutes] int, [reauth_max_attempts] int, [reauth_lock_duration_minutes] int, [maintenance_enabled] bit, [maintenance_block_new_logins] bit, [maintenance_preserve_sessions] bit, [maintenance_start_at] datetime2(6), [maintenance_end_at] datetime2(6), [maintenance_message] nvarchar(max), [otp_retention_days] int, [session_audit_retention_days] int, [mfa_challenge_retention_days] int)",new BeanPropertyRowMapper<>(AuthenticationSettingsUpdateDetails.class),history.getNewSettings());
        if(rows.size()!=1) throw AuthenticationSettingsException.invalid();
        var result=rows.getFirst(); result.setExpectedVersion(expected); result.setChangeReason(reason); return result;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void append(long previous,long next,String before,String after,List<String> changed,Long restored,AuthenticationSettingsAccessService.Actor actor,String reason) {
        if(next!=previous+1 || changed.isEmpty()) throw AuthenticationSettingsException.conflict();
        var row=new AuthenticationSettingsHistoryValue();
        row.setSettingsId(1L); row.setPreviousVersion(previous); row.setNewVersion(next); row.setSnapshotSchemaVersion(1);
        row.setActionType(restored==null?"UPDATE":"RESTORE"); row.setPolicyCategory("ALL"); row.setPreviousSettings(before); row.setNewSettings(after);
        // Names originate exclusively from the mapper's fixed field list.
        row.setChangedFields(changed.stream().map(n -> "\""+n+"\"").collect(java.util.stream.Collectors.joining(",","[","]")));
        row.setRestoredFromVersion(restored); row.setChangedByUserId(actor.id()); row.setChangedBy(actor.username()); row.setChangedAt(LocalDateTime.now(ZoneOffset.UTC)); row.setChangeReason(reason);
        row.setIpAddress(actor.ipAddress()); row.setUserAgent(actor.userAgent()); row.setCorrelationId(actor.correlationId());
        repository.saveAndFlush(row);
    }
    public Page<AuthenticationSettingsHistoryDetails> page(int page,int size) {
        if(page<0 || page>100000 || size<1 || size>100) throw AuthenticationSettingsException.invalid();
        return repository.findBySettingsIdOrderByNewVersionDesc(1L,PageRequest.of(page,size)).map(row -> {
            var dto=new AuthenticationSettingsHistoryDetails(); org.springframework.beans.BeanUtils.copyProperties(row,dto); return dto;
        });
    }
}

