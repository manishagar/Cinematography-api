package com.cinematography.adminapi.cinematography.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MfaReauthenticationService {
 private final JdbcTemplate db;
 private final int maxAttempts;
 private final int windowMinutes;
 public MfaReauthenticationService(JdbcTemplate db,
   @Value("${app.mfa.reauthentication.max-attempts:5}") int maxAttempts,
   @Value("${app.mfa.reauthentication.lock-duration-minutes:15}") int windowMinutes) {
  if(maxAttempts<1 || maxAttempts>20 || windowMinutes<1 || windowMinutes>1440)
   throw new IllegalArgumentException("Invalid MFA reauthentication limits");
  this.db=db;this.maxAttempts=maxAttempts;this.windowMinutes=windowMinutes;
 }
 // Separate table and transaction: no dependency on locks held by enrollment.
 @Transactional(propagation=Propagation.REQUIRES_NEW)
 public boolean reserve(long userId) {
  db.update("INSERT dbo.user_mfa_reauth_limits(user_id,attempts,window_start) SELECT ?,0,SYSUTCDATETIME() WHERE NOT EXISTS (SELECT 1 FROM dbo.user_mfa_reauth_limits WITH (UPDLOCK,HOLDLOCK) WHERE user_id=?)",userId,userId);
  return db.update("UPDATE dbo.user_mfa_reauth_limits SET attempts=CASE WHEN window_start<=DATEADD(minute,-?,SYSUTCDATETIME()) THEN 1 ELSE attempts+1 END, window_start=CASE WHEN window_start<=DATEADD(minute,-?,SYSUTCDATETIME()) THEN SYSUTCDATETIME() ELSE window_start END WHERE user_id=? AND (attempts<? OR window_start<=DATEADD(minute,-?,SYSUTCDATETIME()))",windowMinutes,windowMinutes,userId,maxAttempts,windowMinutes)==1;
 }
}
