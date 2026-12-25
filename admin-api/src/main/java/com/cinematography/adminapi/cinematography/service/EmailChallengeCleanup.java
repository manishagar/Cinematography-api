package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class EmailChallengeCleanup {
 private final JdbcTemplate db;
 @Scheduled(cron="${app.email-verification.cleanup-cron:0 */5 * * * *}",zone="IST")
 public void expire(){db.update("UPDATE TOP (500) dbo.user_email_change_requests SET request_status='EXPIRED' WHERE request_status IN ('PENDING','SENT') AND expires_at<=SYSUTCDATETIME()");}
}
