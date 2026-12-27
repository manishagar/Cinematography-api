package com.cinematography.adminapi.cinematography.service;

import java.time.*;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.cinematography.cust.service.JwtService;
import com.cinematography.cust.service.EncryptionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Service @RequiredArgsConstructor
public class AccountSecurityService {
 private final JdbcTemplate db;
 @org.springframework.beans.factory.annotation.Autowired private AuthenticationPolicyService policies;
 private final PasswordCredentialService credentials;
 private final JwtService jwt;
 private final SessionAuthenticationService sessions;
 @Value("${microservice.security.salt}") private String salt;
 public record Settings(boolean emailVerified,boolean passwordLoginEnabled,boolean otpLoginEnabled,boolean loginNotifications,boolean mfaAvailable){}
 public record Result(int status,String message){}
 public record Event(String action,String status,String method,String time){}
 public void checkOrigin(HttpServletRequest request){sessions.checkOrigin(request);}
 private long user(String bearer){
  if(!sessions.enabled())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session security required");
  sessions.status(bearer,false);
  String name=jwt.validateToken(bearer.substring(7)).getPayload().getSubject();
  return db.queryForObject("SELECT user_id FROM dbo.users WHERE username=? AND status='ACTIVE'",Long.class,name);
 }
 private Settings read(long id){return db.queryForObject("SELECT u.email_verified,u.password_login_enabled,u.otp_login_enabled,COALESCE(s.login_notifications,CAST(? AS bit)) FROM dbo.users u LEFT JOIN dbo.user_security_settings s ON s.user_id=u.user_id WHERE u.user_id=?",(r,i)->new Settings(r.getBoolean(1),r.getBoolean(2),r.getBoolean(3),r.getBoolean(4),false),Boolean.TRUE.equals(policies.current().getLoginNotificationDefaultEnabled()),id);}
 @Transactional public Settings settings(String bearer){return read(user(bearer));}
 @Transactional public Result update(String bearer,Boolean otp,Boolean notifications,String password){
  long id=user(bearer); // status locks the user until this transaction completes
  if(otp==null||notifications==null||password==null||password.isEmpty()||password.length()>1024)return new Result(400,"Required security settings and current password are missing");
  if(Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN COL_LENGTH('dbo.user_security_settings','created_by') IS NULL THEN 0 ELSE 1 END",Boolean.class)))
   db.update("INSERT dbo.user_security_settings(user_id,created_by) SELECT ?,'SYSTEM' WHERE NOT EXISTS (SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",id,id);
  else db.update("INSERT dbo.user_security_settings(user_id) SELECT ? WHERE NOT EXISTS (SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",id,id);
  var policy=policies.current();
  var now=LocalDateTime.now(ZoneOffset.UTC);
  var locked=db.queryForObject("SELECT reauth_locked_until FROM dbo.user_security_settings WHERE user_id=?",(r,i)->r.getTimestamp(1)==null?null:r.getTimestamp(1).toLocalDateTime(),id);
  if(locked!=null&&locked.isAfter(now))return new Result(429,"Too many attempts. Try again later.");
  if(locked!=null)db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",id);
  String stored=db.queryForObject("SELECT password FROM dbo.users WHERE user_id=?",String.class,id);
  String algorithm=db.queryForObject("SELECT password_algorithm FROM dbo.users WHERE user_id=?",String.class,id);
  if(!credentials.matches(password,stored,algorithm)){
   db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=? THEN ? ELSE NULL END WHERE user_id=?",policy.getReauthMaxAttempts(),now.plusMinutes(policy.getReauthLockDurationMinutes()),id);
   return new Result(403,"Current password is incorrect");
  }
  db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",id);
  Settings old=read(id);
  if(otp&&!old.emailVerified())return new Result(400,"Verify your email before enabling OTP login");
  if(!otp&&!old.passwordLoginEnabled())return new Result(400,"At least one login method must remain enabled");
  db.update("UPDATE dbo.users SET otp_login_enabled=? WHERE user_id=?",otp,id);
  db.update("UPDATE dbo.user_security_settings SET login_notifications=?,modified_at=SYSUTCDATETIME() WHERE user_id=?",notifications,id);
  return new Result(200,"Security settings saved");
 }
 @Transactional public List<Event> history(String bearer){long id=user(bearer);return db.query("SELECT TOP (100) action,action_status,login_method,created_at FROM dbo.user_session_audit WHERE user_id=? ORDER BY created_at DESC",(r,i)->new Event(r.getString(1),r.getString(2),r.getString(3),r.getTimestamp(4).toLocalDateTime().toInstant(ZoneOffset.UTC).toString()),id);}
}
