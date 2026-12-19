package com.cinematography.adminapi.cinematography.service;

import java.time.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.cinematography.cust.service.JwtService;
import java.util.concurrent.Executor;

@Service
public class PasswordRecoveryService {
 private final JdbcTemplate db;
 private final PasswordCredentialService credentials;
 private final SessionAuthenticationService sessions;
 private final JwtService jwt;
 private final JavaMailSender mail;
 private final Executor executor;
 private final byte[] key;
 private final String from;
 private final int expiryDays;
 private final SecureRandom random=new SecureRandom();
 public PasswordRecoveryService(JdbcTemplate db,PasswordCredentialService credentials,SessionAuthenticationService sessions,JwtService jwt,JavaMailSender mail,@Qualifier("otpEmailExecutor") Executor executor,@Value("${app.password.reset-secret}") String secret,@Value("${app.mail.from}") String from,@Value("${app.password.expiration-days:90}") int expiryDays){
  this.db=db;this.credentials=credentials;this.sessions=sessions;this.jwt=jwt;this.mail=mail;this.executor=executor;this.from=from;this.expiryDays=expiryDays;this.key=Base64.getDecoder().decode(secret);if(key.length<32)throw new IllegalArgumentException("Reset secret must contain at least 32 random bytes");
 }
 public record Result(int status,String message,String challengeId,String resetToken){@Override public String toString(){return "RecoveryResult[status="+status+"]";}}
 private record User(long id,String username,String email,String hash,String algorithm,boolean verified,boolean enabled,LocalDateTime expiry){}
 private record Challenge(long user,String email,String otp,String token,int attempts,String status,LocalDateTime expires){}
 private LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
 private String mac(String value){try{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(key,"HmacSHA256"));return HexFormat.of().formatHex(m.doFinal(value.getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 private boolean equal(String a,String b){return a!=null&&b!=null&&MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII),b.getBytes(StandardCharsets.US_ASCII));}
 private Result result(int status,String message){return new Result(status,message,null,null);}
 private Result invalid(){return result(400,"Invalid or expired recovery credentials.");}
 private boolean uuid(String s){return s!=null&&s.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");}
 private boolean allow(String bucket,int limit,int minutes){
  var n=now();var rows=db.query("SELECT window_start,attempts FROM dbo.password_login_rate WITH (UPDLOCK,HOLDLOCK) WHERE bucket=?",(r,i)->Map.entry(r.getObject(1,LocalDateTime.class),r.getInt(2)),bucket);
  if(rows.isEmpty()){db.update("INSERT dbo.password_login_rate(bucket,window_start,attempts) VALUES(?,?,1)",bucket,n);return true;}
  var row=rows.getFirst();if(!row.getKey().plusMinutes(minutes).isAfter(n)){db.update("UPDATE dbo.password_login_rate SET window_start=?,attempts=1 WHERE bucket=?",n,bucket);return true;}
  if(row.getValue()>=limit)return false;db.update("UPDATE dbo.password_login_rate SET attempts=attempts+1 WHERE bucket=?",bucket);return true;
 }
 private String ip(HttpServletRequest req){String remote=req.getRemoteAddr(),forwarded=req.getHeader("X-Client-IP");return Set.of("127.0.0.1","::1","0:0:0:0:0:0:0:1").contains(remote)&&forwarded!=null&&forwarded.matches("[0-9a-fA-F:.]{1,45}")?forwarded:remote;}
 private List<User> users(String where,Object value){return db.query("SELECT user_id,username,email,password,password_algorithm,email_verified,password_login_enabled,expiry FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE status='ACTIVE' AND role_id=1 AND "+where,(r,i)->new User(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getBoolean(6),r.getBoolean(7),r.getObject(8,LocalDateTime.class)),value);}
 private User lock(long id){var rows=users("user_id=?",id);return rows.size()==1?rows.getFirst():null;}
 private String normalize(String s){return s==null?"":s.strip().toLowerCase(Locale.ROOT);}
 private void afterMail(String email,String subject,String text){TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){try{executor.execute(()->{try{SimpleMailMessage m=new SimpleMailMessage();m.setFrom(from);m.setTo(email);m.setSubject(subject);m.setText(text);mail.send(m);}catch(Exception e){org.slf4j.LoggerFactory.getLogger(PasswordRecoveryService.class).warn("Recovery email delivery failed");}});}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(PasswordRecoveryService.class).warn("Recovery email queue unavailable");}}});}
 @Transactional public Result send(String email,HttpServletRequest req){
  sessions.checkOrigin(req);String normalized=normalize(email);if(normalized.isBlank()||normalized.length()>254||!normalized.contains("@"))return result(400,"Enter a valid email address.");
  String id=UUID.randomUUID().toString();Result accepted=new Result(200,"If eligible, a verification code will be sent.",id,null);
  if(!allow("RSIP:"+mac(ip(req)),20,60))return accepted;
  if(!allow("RSEM:"+mac(normalized),5,60))return accepted;
  var rows=users("LOWER(LTRIM(RTRIM(email)))=?",normalized);if(rows.size()!=1)return accepted;User u=rows.getFirst();if(!u.verified||!u.enabled)return accepted;
  Integer recent=db.queryForObject("SELECT COUNT(*) FROM dbo.password_reset_tokens WHERE user_id=? AND created_at>?",Integer.class,u.id,now().minusSeconds(60));if(recent!=null&&recent>0)return accepted;
  db.update("UPDATE dbo.password_reset_tokens SET reset_status='CANCELLED' WHERE user_id=? AND reset_status IN ('PENDING','VERIFIED')",u.id);
  String otp=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));db.update("INSERT dbo.password_reset_tokens(challenge_id,user_id,email,otp_hash,reset_status,expires_at) VALUES(?,?,?,?,'PENDING',?)",id,u.id,normalized,mac("OTP:"+id+":"+otp),now().plusMinutes(5));
  afterMail(u.email,"Shree Vani - Password recovery","Your password reset code is "+otp+". It expires in 5 minutes. Do not share it.");return accepted;
 }
 private Challenge challenge(String id){var rows=db.query("SELECT user_id,email,otp_hash,token_hash,attempts,reset_status,expires_at FROM dbo.password_reset_tokens WITH (UPDLOCK,HOLDLOCK) WHERE challenge_id=?",(r,i)->new Challenge(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getInt(5),r.getString(6),r.getObject(7,LocalDateTime.class)),id);return rows.isEmpty()?null:rows.getFirst();}
 private User owner(String id){var ids=db.query("SELECT user_id FROM dbo.password_reset_tokens WHERE challenge_id=?",(r,i)->r.getLong(1),id);return ids.isEmpty()?null:lock(ids.getFirst());}
 private boolean eligible(User u,Challenge c,String status){return u!=null&&c!=null&&u.id==c.user&&u.verified&&u.enabled&&normalize(u.email).equals(c.email)&&status.equals(c.status)&&c.expires.isAfter(now());}
 @Transactional public Result verify(String id,String otp,HttpServletRequest req){
  sessions.checkOrigin(req);if(!allow("RVIP:"+mac(ip(req)),30,15)||!uuid(id)||otp==null||!otp.matches("[0-9]{6}"))return invalid();
  User u=owner(id);if(u==null)return invalid();Challenge c=challenge(id);if(!eligible(u,c,"PENDING")||c.attempts>=5)return invalid();
  if(!equal(c.otp,mac("OTP:"+id+":"+otp))){db.update("UPDATE dbo.password_reset_tokens SET attempts=attempts+1,reset_status=CASE WHEN attempts+1>=5 THEN 'CANCELLED' ELSE reset_status END WHERE challenge_id=?",id);return invalid();}
  byte[] bytes=new byte[32];random.nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  db.update("UPDATE dbo.password_reset_tokens SET reset_status='VERIFIED',token_hash=?,expires_at=? WHERE challenge_id=?",mac("TOKEN:"+id+":"+token),now().plusMinutes(5),id);return new Result(200,"Code verified.",id,token);
 }
 private Result policy(User u,String password,String confirm){
  if(password==null||password.length()<15||password.length()>128||!password.equals(confirm))return result(400,"password: Use 15 to 128 characters and matching confirmation.");
  if(credentials.matches(password,u.hash,u.algorithm))return result(400,"password: Choose a different password.");
  var history=db.query("SELECT TOP (5) password_hash,password_algorithm FROM dbo.user_password_history WHERE user_id=? ORDER BY history_id DESC",(r,i)->Map.entry(r.getString(1),r.getString(2)),u.id);
  for(var h:history)if(credentials.matches(password,h.getKey(),h.getValue()))return result(400,"password: Do not reuse your previous five passwords.");return null;
 }
 private Result replace(User u,String password){
  String hash=credentials.encode(password);var ist=LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
  db.update("INSERT dbo.user_password_history(user_id,password_hash,password_algorithm) VALUES(?,?,?)",u.id,u.hash,u.algorithm);
  db.update("UPDATE dbo.users SET password=?,password_algorithm='ARGON2ID',password_migrated_at=?,hash=?,salt=NULL,password_changed_dt=?,expiry=?,expiry_15_days_email_sent=0,expiry_7_days_email_sent=0,expiry_email_sent=0,updated_dt=?,failed_login_attempts=0,account_locked_until=NULL WHERE user_id=?",hash,now(),hash,ist,ist.plusDays(expiryDays),ist,u.id);
  db.update("DELETE FROM dbo.user_password_history WHERE user_id=? AND history_id NOT IN (SELECT TOP (5) history_id FROM dbo.user_password_history WHERE user_id=? ORDER BY history_id DESC)",u.id,u.id);
  db.update("UPDATE dbo.password_reset_tokens SET reset_status='CANCELLED' WHERE user_id=? AND reset_status IN ('PENDING','VERIFIED')",u.id);
  db.update("UPDATE dbo.user_login_otp SET otp_status='CANCELLED' WHERE user_id=? AND otp_status IN ('PENDING','SENT')",u.id);
  sessions.revoke(u.username);
  db.update("INSERT dbo.user_session_audit(user_id,username,action,action_status,created_by) VALUES(?,?,'PASSWORD_CHANGED','SUCCESS',?)",u.id,u.username,u.username);
  if(u.email!=null&&!u.email.isBlank())afterMail(u.email,"Shree Vani - Password changed","Your password was changed. Existing sessions were revoked. Contact support if you did not request this.");return result(200,"Password changed successfully. Please sign in again.");
 }
 @Transactional public Result reset(String id,String token,String password,String confirm,HttpServletRequest req){
  sessions.checkOrigin(req);if(!sessions.enabled())return result(503,"Session security unavailable.");if(!allow("RRIP:"+mac(ip(req)),20,15)||!uuid(id)||token==null||!token.matches("[A-Za-z0-9_-]{43}"))return invalid();
  User u=owner(id);if(u==null)return invalid();Challenge c=challenge(id);if(!eligible(u,c,"VERIFIED")||!equal(c.token,mac("TOKEN:"+id+":"+token)))return invalid();Result error=policy(u,password,confirm);if(error!=null)return error;
  db.update("UPDATE dbo.password_reset_tokens SET reset_status='CONSUMED',token_hash=NULL WHERE challenge_id=?",id);return replace(u,password);
 }
 @Transactional public Result change(String bearer,String username,String current,String password,String confirm,boolean expired,HttpServletRequest req){
  sessions.checkOrigin(req);if(!sessions.enabled())return result(503,"Session security unavailable.");if(!allow("RCIP:"+mac(ip(req)),30,15))return result(429,"Try again later.");
  if(!expired){if(bearer==null||!bearer.startsWith("Bearer "))return invalid();try{username=jwt.validateToken(bearer.substring(7)).getPayload().getSubject();}catch(RuntimeException e){return invalid();}}
  if(username==null||username.length()>50||current==null||current.length()>1024)return invalid();
  if(!allow("RCUS:"+mac(normalize(username)),5,15))return result(429,"Try again later.");
  if(!expired)sessions.status(bearer,false);
  var rows=users("username=?",username);if(rows.size()!=1)return invalid();User u=rows.getFirst();if(!u.enabled||!credentials.matches(current,u.hash,u.algorithm))return invalid();
  if(expired&&(u.expiry==null||u.expiry.isAfter(LocalDateTime.now(ZoneId.of("Asia/Kolkata")))))return invalid();Result error=policy(u,password,confirm);return error==null?replace(u,password):error;
 }
}
