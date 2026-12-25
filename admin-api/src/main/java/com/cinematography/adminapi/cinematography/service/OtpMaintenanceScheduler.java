package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import com.cinematography.core.constants.CommonResponseCodes;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class OtpMaintenanceScheduler {
 private final JdbcTemplate db;
 private final OtpRateLimitService rateLimits;
 @Scheduled(fixedDelayString="${app.otp.rate-cleanup-delay-ms:300000}")
 public void cleanupRateLimits(){rateLimits.cleanupExpiredRateLimits();}
 @Scheduled(fixedDelayString="${app.otp.cleanup-delay-ms:300000}")
 @Transactional
 public void expireChallenges() {
  var now=LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID);
  db.update("UPDATE TOP (500) dbo.password_reset_tokens SET reset_status='CANCELLED' WHERE reset_status IN ('PENDING','VERIFIED') AND expires_at<=SYSUTCDATETIME()");
  db.update("UPDATE TOP (500) dbo.user_email_change_requests SET request_status='EXPIRED' WHERE request_status IN ('PENDING','SENT','VERIFIED') AND expires_at<=SYSUTCDATETIME()");
  db.update("UPDATE TOP (500) dbo.user_login_otp SET otp_status='EXPIRED', modified_at=?, modified_by='SYSTEM' WHERE otp_status IN ('PENDING','SENT') AND expires_at<=?",now,now);
 }
}
