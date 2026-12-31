package com.cinematography.adminapi.cinematography.service;
import com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver;
import com.cinematography.adminapi.exception.OtpAuthenticationException;
import java.time.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.cinematography.cust.service.JwtService;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class PasswordLoginService {
 private final LoginPolicyService loginPolicy;
 private final RateLimitPolicyService ratePolicy;
 private final PasswordPolicyService passwordPolicy;
 private final TrustedClientIpResolver clientIpResolver;
 private final JdbcTemplate db;
 private final LoginRiskService loginRisk;
 private final CaptchaAttemptGate captchaGate;
 private final CaptchaVerifier captcha;
 private final PasswordCredentialService credentials;
 private final JwtService jwt;
 private final SessionAuthenticationService sessions;
 private final MfaPolicyService mfaPolicy;
 private final MfaChallengeService mfaChallenges;
 @Value("${microservice.security.session.issuer:localhost}") private String issuer;
 @Value("${app.password.migrate-on-login:false}") private boolean migrate;
 public record Result(int status,String message,String token,String username,String challengeId,Integer expiresInSeconds){
 public Result(int status,String message,String token,String username){this(status,message,token,username,null,null);}@Override public String toString(){return "LoginResult[status="+status+"]";}}
 private record User(long id,String username,String password,String algorithm,boolean enabled,int failures,LocalDateTime locked,LocalDateTime expiry,long role,boolean forced,String status,boolean adminLocked){}
 private String hash(String s){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 private boolean allow(String key,RateLimitPolicyService.Limit limit,LocalDateTime now){
  var rows=db.query("SELECT window_start,attempts FROM dbo.password_login_rate WITH (UPDLOCK,HOLDLOCK) WHERE bucket=?",(r,i)->Map.entry(r.getTimestamp(1).toLocalDateTime(),r.getInt(2)),key);
  if(rows.isEmpty()){db.update("INSERT dbo.password_login_rate VALUES(?,?,1)",key,now);return true;}
  var row=rows.getFirst(); if(!row.getKey().plusSeconds(limit.seconds()).isAfter(now)){db.update("UPDATE dbo.password_login_rate SET window_start=?,attempts=1 WHERE bucket=?",now,key);return true;}
  if(row.getValue()>=limit.requests())return false;
  db.update("UPDATE dbo.password_login_rate SET attempts=attempts+1 WHERE bucket=?",key);return true;
 }
 private void audit(User u,String action,String status){db.update("INSERT dbo.user_session_audit(user_id,username,login_method,action,action_status,created_by) VALUES(?,?,'PASSWORD',?,?,?)",u.id,u.username,action,status,u.username);}
 @Transactional
 public Result login(String email,String password,String captchaToken,HttpServletRequest req,HttpServletResponse res){
  return login(email,password,captchaToken,null,null,req,res);
 }
 @Transactional public Result login(String email,String password,String captchaToken,String challengeId,String code,HttpServletRequest req,HttpServletResponse res){
  if(!sessions.enabled())return new Result(503,"Session security unavailable",null,null);
  sessions.checkOrigin(req);
  var lockedMfaPolicy = mfaPolicy.currentLocked();
  LoginPolicyService.Policy policy;
  try { policy=loginPolicy.currentLocked(); } catch(org.springframework.web.server.ResponseStatusException e){return new Result(503,"Login service unavailable. Please try again later.",null,null);}
  if(!policy.password())return new Result(403,"Password login unavailable",null,null);
  if(email==null||email.isBlank()||email.length()>254||password==null||password.isEmpty()||password.length()>1024)return new Result(400,"Invalid login request",null,null);
  email=email.strip().toLowerCase(Locale.ROOT);
  LocalDateTime now=LocalDateTime.now(ZoneOffset.UTC);
  final String ip;
  try { ip=clientIpResolver.resolveClientIp(req); }
  catch(OtpAuthenticationException ex){return new Result(503,"Login service unavailable. Please try again later.",null,null);}
  if(!allow("IP:"+hash(ip),ratePolicy.limit("IP"),now)||!allow("EMAIL:"+hash(email),ratePolicy.limit("EMAIL"),now))return new Result(429,"Too many requests. Try again later.",null,null);
  if(captchaGate.required(ip,"PASSWORD")&&!captcha.verify(captchaToken))return new Result(428,"CAPTCHA_REQUIRED",null,null);
  var users=db.query("SELECT user_id,username,password,password_algorithm,password_login_enabled,failed_login_attempts,account_locked_until,expiry,role_id,force_password_change,status,admin_locked FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE LOWER(TRIM(email))=?",(r,i)->new User(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getBoolean(5),r.getInt(6),r.getObject(7,LocalDateTime.class),r.getObject(8,LocalDateTime.class),r.getLong(9),r.getBoolean(10),r.getString(11),r.getBoolean(12)),email);
  Result invalid=new Result(401,"Invalid email or password.",null,null);
  if(users.size()!=1)return invalid;
  User u=users.getFirst();
  if(u.role!=1)return invalid;
  // Reveal account restrictions only after verifying the password.
  if(!"ACTIVE".equalsIgnoreCase(u.status)||u.adminLocked){
   if(!credentials.matches(password,u.password,u.algorithm))return invalid;
   return new Result(403,u.adminLocked
    ? "Your account has been locked by the administrator."
    : "Your account is inactive. Please contact your administrator.",null,null);
  }
  if(!u.enabled)return invalid;
  if(u.locked!=null&&u.locked.isAfter(now))return invalid;
  int failures=u.locked!=null?0:u.failures;
  if(!credentials.matches(password,u.password,u.algorithm)){
   int next=failures+1; db.update("UPDATE dbo.users SET failed_login_attempts=?,last_failed_login_at=?,account_locked_until=? WHERE user_id=?",next,now,next>=policy.attempts()?now.plusMinutes(policy.lockMinutes()):null,u.id);loginRisk.failure(u.id,u.username,"PASSWORD",next>=policy.attempts()?"PASSWORD_LOCKED":"INCORRECT_PASSWORD",next>=policy.attempts());return invalid;
  }
  db.update("UPDATE dbo.users SET failed_login_attempts=0,account_locked_until=NULL WHERE user_id=?",u.id);
  if(u.forced||(passwordPolicy.expiryPolicy().enabled()&&(u.expiry==null||!u.expiry.isAfter(LocalDateTime.now(ZoneId.of("Asia/Kolkata"))))))return new Result(403,"Your password has expired. Please change your password.",null,u.username);
  if(migrate&&"LEGACY_PBKDF2".equals(u.algorithm))db.update("UPDATE dbo.users SET password=?,password_algorithm='ARGON2ID',password_migrated_at=? WHERE user_id=?",credentials.encode(password),now,u.id);
  var mp=lockedMfaPolicy;
  boolean enrolled=Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.user_mfa WHERE user_id=? AND enabled=1) THEN 1 ELSE 0 END",Boolean.class,u.id));
  boolean verified=false;
  if(enrolled || mfaPolicy.required(mp,u.id)){
   if(!enrolled || !mp.enabled())return new Result(403,"MFA unavailable or enrollment required. Contact your administrator.",null,null);
   if(challengeId==null){var challenge=mfaChallenges.create(u.id,"PASSWORD");return new Result(202,"Authenticator code required",null,null,challenge.challengeId(),challenge.expiresInSeconds());}
   var verification=mfaChallenges.verifyFor(challengeId,code,u.id,"PASSWORD");
   if(verification.outcome()!=MfaChallengeService.Outcome.VERIFIED)return new Result(verification.outcome()==MfaChallengeService.Outcome.LOCKED?429:400,"MFA verification failed or expired.",null,null);
   verified=true;
  }else if(challengeId!=null)return new Result(400,"Restart login.",null,null);
  String legacy=jwt.generateToken(u.username,Map.of("iss",issuer,"username",u.username,"roleId",u.role));
  String token=verified?sessions.startAfterPasswordMfa(legacy,req,res):sessions.start(legacy,"PASSWORD",req,res);
  db.update("UPDATE dbo.users SET login_dt=?,last_login_method='PASSWORD' WHERE user_id=?",LocalDateTime.now(ZoneId.of("Asia/Kolkata")),u.id);
  audit(u,"LOGIN_SUCCESS","SUCCESS");return new Result(200,"",token,u.username);
 }
}
