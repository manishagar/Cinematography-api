package com.cinematography.notificationapi.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
public class NotificationQueueRetention {
 private final JdbcTemplate db;
 @Value("${app.notification.retention-enabled:false}") private boolean enabled;
 @Value("${app.notification.retention-days:30}") private int days;
 public NotificationQueueRetention(JdbcTemplate db){this.db=db;}
 @Scheduled(fixedDelay=3600000,initialDelay=60000)
 public void cleanup(){if(!enabled)return;if(days<30||days>365)throw new IllegalStateException("Retention must be 30–365 days");
 db.update("DELETE TOP (500) FROM dbo.phase7_queue WHERE status IN ('SMTP_ACCEPTED','SKIPPED','EXPIRED') AND updated_at<DATEADD(day,?,SYSUTCDATETIME()) AND recipient IS NULL AND subject IS NULL AND body IS NULL AND reply_to IS NULL",-days);}
}
