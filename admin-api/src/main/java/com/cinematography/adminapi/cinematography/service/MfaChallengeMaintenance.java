package com.cinematography.adminapi.cinematography.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class MfaChallengeMaintenance {
 private final JdbcTemplate db;
 private final MfaPolicyService policies;
 @Value("${app.mfa.cleanup-enabled:false}") private boolean enabled;
 @Scheduled(cron="${app.mfa.cleanup-cron:0 45 2 * * *}",zone="IST")
 public void cleanup(){
  if(!enabled)return;
  int days=policies.current().retentionDays();
  for(int i=0;i<50;i++)if(db.update("DELETE TOP (200) FROM dbo.user_mfa_login_attempts WHERE attempted_at<DATEADD(day,-1,SYSUTCDATETIME())")<200)break;
  for(int i=0;i<50;i++)if(db.update("DELETE TOP (200) FROM dbo.user_mfa_challenges WHERE expires_at<DATEADD(day,-?,SYSUTCDATETIME()) AND (consumed_at IS NULL OR consumed_at<DATEADD(day,-?,SYSUTCDATETIME()))",days,days)<200)break;
 }
}
