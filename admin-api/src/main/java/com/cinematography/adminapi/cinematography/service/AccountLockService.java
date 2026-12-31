package com.cinematography.adminapi.cinematography.service;
import java.util.*; import org.springframework.stereotype.Service; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus; import lombok.RequiredArgsConstructor; import jakarta.servlet.http.HttpServletRequest;
@Service @RequiredArgsConstructor
public class AccountLockService {
 private final JdbcTemplate db; private final AuthenticationSettingsAccessService access; private final com.cinematography.notification.LoginNotificationService notifications;
 @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.account-actions:false}") private boolean accountActions;
 @Transactional public List<Map<String,Object>> list(String bearer){access.read(bearer);return db.queryForList("SELECT TOP (100) user_id,username,role_id,status,admin_locked,force_password_change,failed_login_attempts FROM dbo.users ORDER BY user_id");}
 @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
 public void change(String bearer,long id,String action,String reason,String password,HttpServletRequest request){
  if(!accountActions)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Account actions disabled");
  if(action==null||reason==null||reason.strip().length()<5||reason.length()>500||!Set.of("LOCK","UNLOCK","FORCE_PASSWORD_CHANGE").contains(action))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  var actor=access.write(bearer,password,request);
  if(actor.id()==id)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  // Conservatively protect every role-1 account until role management is implemented.
  var rows=db.queryForList("SELECT role_id FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE user_id=? AND status='ACTIVE'",id);
  if(rows.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  if(((Number)rows.getFirst().get("role_id")).longValue()==1)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  switch(action){case "LOCK" -> db.update("UPDATE dbo.users SET admin_locked=1,admin_locked_at=SYSUTCDATETIME(),admin_locked_by=?,admin_lock_reason=? WHERE user_id=?",actor.id(),reason,id);
  case "UNLOCK" -> db.update("UPDATE dbo.users SET admin_locked=0,admin_locked_at=NULL,admin_locked_by=NULL,admin_lock_reason=NULL,failed_login_attempts=0,account_locked_until=NULL WHERE user_id=?",id);
  case "FORCE_PASSWORD_CHANGE" -> db.update("UPDATE dbo.users SET force_password_change=1,force_password_change_at=SYSUTCDATETIME(),force_password_change_by=? WHERE user_id=?",actor.id(),id);}
  if(!action.equals("UNLOCK")){
   db.update("UPDATE t SET token_status='REVOKED',revoked_at=SYSUTCDATETIME() FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id WHERE s.user_id=? AND t.token_status='ACTIVE'",id);
   db.update("UPDATE dbo.user_sessions SET session_status='REVOKED',revoked_at=SYSUTCDATETIME(),revocation_reason=? WHERE user_id=? AND session_status='ACTIVE'",action,id);
   db.update("UPDATE dbo.user_login_otp SET otp_status='CANCELLED' WHERE user_id=? AND otp_status IN ('PENDING','SENT')",id);
   db.update("UPDATE dbo.password_reset_tokens SET reset_status='CANCELLED' WHERE user_id=? AND reset_status IN ('PENDING','VERIFIED')",id);
   db.update("UPDATE dbo.user_email_change_requests SET request_status='CANCELLED',cancelled_at=SYSUTCDATETIME() WHERE user_id=? AND request_status IN ('PENDING','SENT','VERIFIED')",id);
   db.update("UPDATE dbo.user_mfa_challenges SET consumed=1,consumed_at=SYSUTCDATETIME() WHERE user_id=? AND consumed=0",id);
   db.update("UPDATE dbo.user_trusted_devices SET revoked_at=SYSUTCDATETIME(),revoked_by=?,revocation_reason=? WHERE user_id=? AND revoked_at IS NULL",actor.id(),action,id);
  }
  db.update("INSERT dbo.account_security_actions(target_user_id,actor_user_id,action,reason) VALUES(?,?,?,?)",id,actor.id(),action,reason);
  var recipient=db.queryForMap("SELECT username,email,email_verified FROM dbo.users WHERE user_id=?",id);
  if(Boolean.TRUE.equals(recipient.get("email_verified")) && recipient.get("email")!=null) org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void afterCommit(){try{notifications.sendSecurityAlert((String)recipient.get("email"),(String)recipient.get("username"),action,java.time.Instant.now());}catch(RuntimeException ignored){/* Phase 7 durable delivery pending */}}});
 }
}
