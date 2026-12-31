package com.cinematography.adminapi.cinematography.service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.cinematography.notification.LoginNotificationService;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class LoginRiskService {
 private final JdbcTemplate db;
 private final LoginNotificationService mail;
 @org.springframework.beans.factory.annotation.Autowired private AuthenticationPolicyService policies;
 // Call inside the successful session transaction, while the user row is locked.
 public void success(long user,String username,String agent,String ip){
  if(!TransactionSynchronizationManager.isSynchronizationActive())throw new IllegalStateException("Transaction required");
  String fingerprint=hash(String.valueOf(agent)+"\n"+String.valueOf(ip));
  int updated=db.update("UPDATE dbo.user_login_devices SET last_seen_at=SYSUTCDATETIME() WHERE user_id=? AND device_hash=?",user,fingerprint);
  if(updated==0)db.update("INSERT dbo.user_login_devices(user_id,device_hash) VALUES(?,?)",user,fingerprint);
  var rows=db.query("SELECT u.email,u.email_verified,COALESCE(s.login_notifications,CAST(? AS bit)) FROM dbo.users u LEFT JOIN dbo.user_security_settings s ON s.user_id=u.user_id WHERE u.user_id=?",(r,i)->new Recipient(r.getString(1),r.getBoolean(2),r.getBoolean(3)),Boolean.TRUE.equals(policies.current().getLoginNotificationDefaultEnabled()),user);
  if(rows.isEmpty())return; var r=rows.getFirst();
  if(!r.verified||r.email==null||r.email.isBlank())return;
  boolean novel=updated==0;
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCommit(){try{if(novel)mail.sendSecurityAlert(r.email,username,"NEW_LOGIN",Instant.now());else if(r.notifications)mail.sendLoginSuccessEmail(r.email,username,Instant.now());}catch(RuntimeException ignored){/* delivery monitoring required */}}});
 }
 // Caller holds the user lock and commits failed authentication counters.
 public void failure(long user,String username,String method,String reason,boolean blocked){
  if(!TransactionSynchronizationManager.isSynchronizationActive())throw new IllegalStateException("Transaction required");
  db.update("INSERT dbo.user_session_audit(user_id,username,login_method,action,action_status,description,created_by) VALUES(?,?,?,'LOGIN_FAILED','FAILED',?,?)",user,username,method,reason,username);
  if(!blocked)return;
  String type="PASSWORD".equals(method)?"PASSWORD_LOCKED":"OTP_BLOCKED";
  var rows=db.query("SELECT email FROM dbo.users WHERE user_id=? AND email_verified=1 AND status='ACTIVE'",(r,i)->r.getString(1),user);
  if(rows.isEmpty()||rows.getFirst()==null||rows.getFirst().isBlank())return;
  Integer cooldown=policies.current().getSecurityAlertCooldownMinutes();
  if(cooldown==null || cooldown<5 || cooldown>1440) cooldown=30;
  int n=db.update("UPDATE dbo.user_security_alert_cooldown SET last_alert_at=SYSUTCDATETIME() WHERE user_id=? AND alert_type=? AND last_alert_at<=DATEADD(minute,?,SYSUTCDATETIME())",user,type,-cooldown);
  if(n==0){if(Boolean.TRUE.equals(db.queryForObject("SELECT CAST(CASE WHEN EXISTS(SELECT 1 FROM dbo.user_security_alert_cooldown WHERE user_id=? AND alert_type=?) THEN 1 ELSE 0 END AS bit)",Boolean.class,user,type)))return;
   db.update("INSERT dbo.user_security_alert_cooldown(user_id,alert_type,last_alert_at) VALUES(?,?,SYSUTCDATETIME())",user,type);}
  String email=rows.getFirst();
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCommit(){try{mail.sendSecurityAlert(email,username,type,Instant.now());}catch(RuntimeException ignored){}}});
 }
 private record Recipient(String email,boolean verified,boolean notifications){}
 static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
