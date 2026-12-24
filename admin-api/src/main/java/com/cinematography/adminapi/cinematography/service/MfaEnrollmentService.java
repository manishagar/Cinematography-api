package com.cinematography.adminapi.cinematography.service;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class MfaEnrollmentService {
 private final JdbcTemplate db;
 private final SessionAuthenticationService sessions;
 private final PasswordCredentialService credentials;
 private final MfaPolicyService policies;
 private final MfaSecretCipher cipher;
 private final TotpService totp;
 private final TotpCrypto encoding;
 private final RecoveryCodeGenerator recovery;
 @Value("${app.mfa.enrollment-enabled:false}") private boolean available;
 public boolean available(){return available;}
 public record Result(int status,String message,String manualKey,List<String> recoveryCodes){
  @Override public String toString(){return "MfaEnrollmentResult[redacted]";}
 }
 private Result result(int status,String message){return new Result(status,message,null,List.of());}
 private record Account(long id,String sid,String password,String algorithm,boolean passwordEnabled){}
 private Account account(String bearer,HttpServletRequest request){
  sessions.checkOrigin(request);
  if(!available||!sessions.enabled())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
  var s=sessions.status(bearer,false);
  return db.queryForObject("SELECT u.user_id,u.password,u.password_algorithm,u.password_login_enabled FROM dbo.users u WITH (UPDLOCK,HOLDLOCK) JOIN dbo.user_sessions s ON s.user_id=u.user_id WHERE s.session_id=? AND u.status='ACTIVE' AND u.admin_locked=0",(r,i)->new Account(r.getLong(1),s.sessionId(),r.getString(2),r.getString(3),r.getBoolean(4)),s.sessionId());
 }
 private boolean enrolled(long id){return db.queryForObject("SELECT COUNT(*) FROM dbo.user_mfa WHERE user_id=? AND enabled=1",Integer.class,id)>0;}
 private Result reauth(Account a,String password){ return reauth(a,password,true); }
 private Result reauth(Account a,String password,boolean resetOnSuccess){
  if(!a.passwordEnabled||password==null||password.isBlank()||password.length()>1024)return result(403,"Password reauthentication required");
  db.update("INSERT dbo.user_security_settings(user_id,created_by) SELECT ?,'SYSTEM' WHERE NOT EXISTS(SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",a.id,a.id);
  var now=LocalDateTime.now(ZoneOffset.UTC);
  var locked=db.queryForObject("SELECT reauth_locked_until FROM dbo.user_security_settings WHERE user_id=?",(r,i)->r.getObject(1,LocalDateTime.class),a.id);
  if(locked!=null&&locked.isAfter(now))return result(429,"Too many attempts");
  if(locked!=null)db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",a.id);
  if(!credentials.matches(password,a.password,a.algorithm)){
   db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=5 THEN ? ELSE NULL END WHERE user_id=?",now.plusMinutes(15),a.id);return result(403,"Current password incorrect");}
  if(resetOnSuccess)db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",a.id);return null;
 }
 @Transactional public Result start(String bearer,String password,HttpServletRequest request){
  var a=account(bearer,request);if(enrolled(a.id))return result(409,"Already enrolled");
  var denied=reauth(a,password);if(denied!=null)return denied;
  var p=policies.current();byte[] secret=cipher.generateSecret();
  try{db.update("DELETE FROM dbo.user_mfa_enrollment WHERE user_id=?",a.id);
   db.update("INSERT dbo.user_mfa_enrollment(user_id,session_id,secret_cipher,expires_at,attempts,max_attempts) VALUES(?,?,?,DATEADD(minute,?,SYSUTCDATETIME()),0,?)",a.id,a.sid,cipher.encrypt(a.id,secret),p.expiryMinutes(),p.maxAttempts());
   return new Result(200,"Enter authenticator code",encoding.base32(secret),List.of());
  }finally{Arrays.fill(secret,(byte)0);}
 }
 private record Pending(String secret,int attempts,int max){}
 @Transactional public Result verify(String bearer,String code,HttpServletRequest request){
  var a=account(bearer,request);if(enrolled(a.id))return result(409,"Already enrolled");
  var rows=db.query("SELECT secret_cipher,attempts,max_attempts FROM dbo.user_mfa_enrollment WITH(UPDLOCK,HOLDLOCK) WHERE user_id=? AND session_id=? AND expires_at>SYSUTCDATETIME()",(r,i)->new Pending(r.getString(1),r.getInt(2),r.getInt(3)),a.id,a.sid);
  if(rows.isEmpty())return result(400,"Enrollment expired or missing");var p=rows.getFirst();if(p.attempts>=p.max)return result(429,"Enrollment attempts exhausted");
  byte[] secret=cipher.decrypt(a.id,p.secret);long step;try{step=totp.verify(secret,code,Instant.now().getEpochSecond(),-1);}finally{Arrays.fill(secret,(byte)0);}
  if(step<0){db.update("UPDATE dbo.user_mfa_enrollment SET attempts=attempts+1 WHERE user_id=?",a.id);return result(400,"Invalid authenticator code");}
  if(db.update("DELETE FROM dbo.user_mfa_enrollment WHERE user_id=? AND session_id=? AND expires_at>SYSUTCDATETIME()",a.id,a.sid)!=1)return result(400,"Enrollment expired");
  if(db.update("UPDATE dbo.user_mfa SET secret_cipher=?,enabled=1,last_step=? WHERE user_id=? AND enabled=0",p.secret,step,a.id)==0)db.update("INSERT dbo.user_mfa(user_id,secret_cipher,enabled,last_step) VALUES(?,?,1,?)",a.id,p.secret,step);
  db.update("UPDATE dbo.user_mfa_recovery_codes SET revoked_at=SYSUTCDATETIME() WHERE user_id=? AND revoked_at IS NULL AND used_at IS NULL",a.id);
  var codes=recovery.generate(policies.current().recoveryCount());for(String c:codes)db.update("INSERT dbo.user_mfa_recovery_codes(user_id,code_hash) VALUES(?,?)",a.id,recovery.hash(c));
  return new Result(200,"Authenticator enrolled.",null,codes);
 }
 @Transactional public Result cancel(String bearer,HttpServletRequest request){var a=account(bearer,request);db.update("DELETE FROM dbo.user_mfa_enrollment WHERE user_id=? AND session_id=?",a.id,a.sid);return result(200,"Enrollment cancelled");}
 private record Credential(String secret,long lastStep){}
 @Transactional public Result disable(String bearer,String password,String code,HttpServletRequest request){
  var a=account(bearer,request);
  var policy=policies.current();
  if(policy.superAdminRequired() || policy.adminRequired()) return result(403,"Deactivation unavailable while mandatory MFA policy is configured");
  var denied=reauth(a,password,false);if(denied!=null)return denied;
  var rows=db.query("SELECT secret_cipher,last_step FROM dbo.user_mfa WITH (UPDLOCK,HOLDLOCK) WHERE user_id=? AND enabled=1",(r,i)->new Credential(r.getString(1),r.getLong(2)),a.id);
  if(rows.isEmpty())return result(409,"Authenticator not enrolled");
  var credential=rows.getFirst();byte[] secret=cipher.decrypt(a.id,credential.secret());long step;
  try{step=totp.verify(secret,code,Instant.now().getEpochSecond(),credential.lastStep());}finally{Arrays.fill(secret,(byte)0);}
  if(step<0){db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=5 THEN DATEADD(minute,15,SYSUTCDATETIME()) ELSE NULL END WHERE user_id=?",a.id);return result(403,"Invalid authenticator code");}
  if(db.update("UPDATE dbo.user_mfa SET enabled=0,last_step=? WHERE user_id=? AND enabled=1 AND last_step<?",step,a.id,step)!=1)throw new IllegalStateException("MFA credential changed");
  db.update("UPDATE dbo.user_mfa_recovery_codes SET revoked_at=SYSUTCDATETIME() WHERE user_id=? AND revoked_at IS NULL AND used_at IS NULL",a.id);
  db.update("UPDATE dbo.user_mfa_challenges SET consumed=1,consumed_at=SYSUTCDATETIME() WHERE user_id=? AND consumed=0",a.id);
  db.update("DELETE FROM dbo.user_mfa_enrollment WHERE user_id=?",a.id);
  db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",a.id);
  return result(200,"Authenticator disabled");
 }
}
