package com.cinematography.adminapi.cinematography.service;

import com.cinematography.cust.service.JwtService;
import java.time.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import java.util.concurrent.Executor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;

@Service
public class EmailAccountService {
 private final JdbcTemplate db; private final JwtService jwt; private final SessionAuthenticationService sessions;
 private final PasswordCredentialService credentials; private final JavaMailSender mail; private final byte[] key; private final String from; private final Executor executor;
 private final SecureRandom random=new SecureRandom();
 public EmailAccountService(JdbcTemplate db,JwtService jwt,SessionAuthenticationService sessions,PasswordCredentialService credentials,JavaMailSender mail,@Qualifier("otpEmailExecutor") Executor executor,@Value("${app.email-verification.secret}") String secret,@Value("${app.mail.from}") String from){this.db=db;this.jwt=jwt;this.sessions=sessions;this.credentials=credentials;this.mail=mail;this.executor=executor;this.from=from;key=Base64.getDecoder().decode(secret);if(key.length<32)throw new IllegalArgumentException("Email verification secret too short");}
 private record User(long id,String name,String email,boolean verified,String hash,String algorithm){}
 private record Challenge(String id,String oldEmail,String newEmail,String hash,int attempts,String status,LocalDateTime expires){}
 public record Status(String email,boolean emailVerified){}
 public record Result(int status,String message,String challengeId,boolean signInAgain){}
 private Result result(int s,String m){return new Result(s,m,null,false);}
 private User user(String bearer){if(!sessions.enabled())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);sessions.status(bearer,false);String name=jwt.validateToken(bearer.substring(7)).getPayload().getSubject();return db.queryForObject("SELECT user_id,username,email,email_verified,password,password_algorithm FROM dbo.users WHERE username=? AND status='ACTIVE' AND role_id=1",(r,i)->new User(r.getLong(1),r.getString(2),r.getString(3),r.getBoolean(4),r.getString(5),r.getString(6)),name);}
 private LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
 private String normalize(String s){return s==null?"":s.trim().toLowerCase(Locale.ROOT);}
 private String hash(String id,String otp){try{Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(key,"HmacSHA256"));return HexFormat.of().formatHex(m.doFinal(("EMAIL:"+id+":"+otp).getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 private void notifyAfterCommit(String address,String subject,String text){if(address==null||address.isBlank())return;TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCommit(){try{executor.execute(()->{try{SimpleMailMessage m=new SimpleMailMessage();m.setFrom(from);m.setTo(address);m.setSubject(subject);m.setText(text);mail.send(m);}catch(Exception e){org.slf4j.LoggerFactory.getLogger(EmailAccountService.class).warn("Email security notification delivery failed");}});}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(EmailAccountService.class).warn("Email queue unavailable");}}});}
 @Transactional public Status status(String bearer){User u=user(bearer);return new Status(u.email,u.verified);}
 private boolean reauth(User u,String password){db.update("INSERT dbo.user_security_settings(user_id"+(Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN COL_LENGTH('dbo.user_security_settings','created_by') IS NULL THEN 0 ELSE 1 END",Boolean.class))?",created_by) SELECT ?,'SYSTEM'":") SELECT ?")+" WHERE NOT EXISTS(SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",u.id,u.id);var locked=db.queryForObject("SELECT reauth_locked_until FROM dbo.user_security_settings WHERE user_id=?",(r,i)->r.getObject(1,LocalDateTime.class),u.id);if(locked!=null&&locked.isAfter(now()))return false;if(locked!=null)db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",u.id);if(!credentials.matches(password,u.hash,u.algorithm)){db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=5 THEN ? ELSE NULL END WHERE user_id=?",now().plusMinutes(15),u.id);return false;}db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",u.id);return true;}
 @Transactional public Result send(String bearer,String email,String password,boolean change,HttpServletRequest req){sessions.checkOrigin(req);User u=user(bearer);if(!reauth(u,password))return result(403,"Reauthentication failed or temporarily locked");String old=normalize(u.email),target=change?normalize(email):old;if(target.length()>50||!target.matches("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"))return result(400,"Enter a valid email (maximum 50 characters)");if(change&&old.equals(target))return result(400,"Enter a different email");if(!change&&u.verified)return result(400,"Email already verified");if(db.queryForObject("SELECT COUNT(*) FROM dbo.user_email_change_requests WHERE user_id=? AND created_at>?",Integer.class,u.id,now().minusHours(1))>=5||db.queryForObject("SELECT COUNT(*) FROM dbo.user_email_change_requests WHERE user_id=? AND created_at>?",Integer.class,u.id,now().minusSeconds(60))>0)return result(429,"Please wait before requesting another code");db.update("UPDATE dbo.user_email_change_requests SET request_status='CANCELLED',cancelled_at=? WHERE user_id=? AND request_status IN ('PENDING','SENT')",now(),u.id);String id=UUID.randomUUID().toString(),otp=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));db.update("INSERT dbo.user_email_change_requests(challenge_id,user_id,old_email,new_email,otp_hash,expires_at,created_by) VALUES(?,?,?,?,?,?,?)",id,u.id,old,target,hash(id,otp),now().plusMinutes(5),u.name);notifyAfterCommit(target,"Shree Vani - Verify email","Your verification code is "+otp+". Valid for five minutes. Do not share it.");return new Result(200,"Verification code requested",id,false);}
 @Transactional public Result confirm(String bearer,String id,String otp,String password,boolean change,HttpServletRequest req){sessions.checkOrigin(req);User u=user(bearer);if(!reauth(u,password))return result(403,"Reauthentication failed or temporarily locked");if(id==null||id.length()!=36||otp==null||!otp.matches("[0-9]{6}"))return result(400,"Invalid code");var rows=db.query("SELECT challenge_id,old_email,new_email,otp_hash,attempt_count,request_status,expires_at FROM dbo.user_email_change_requests WITH(UPDLOCK,HOLDLOCK) WHERE challenge_id=? AND user_id=?",(r,i)->new Challenge(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getInt(5),r.getString(6),r.getObject(7,LocalDateTime.class)),id,u.id);if(rows.isEmpty())return result(400,"Invalid or expired code");Challenge c=rows.getFirst();if(!c.status.equals("PENDING")||!c.expires.isAfter(now())||c.attempts>=5||!normalize(u.email).equals(c.oldEmail)||change==c.oldEmail.equals(c.newEmail))return result(400,"Invalid or expired code");if(!MessageDigest.isEqual(hash(id,otp).getBytes(StandardCharsets.US_ASCII),c.hash.getBytes(StandardCharsets.US_ASCII))){db.update("UPDATE dbo.user_email_change_requests SET attempt_count=attempt_count+1,request_status=CASE WHEN attempt_count+1>=5 THEN 'BLOCKED' ELSE request_status END WHERE challenge_id=?",id);return result(400,"Invalid or expired code");}if(change){ // Serialize email assignment; all other email writers must follow the same rule.
  if(db.queryForObject("SELECT COUNT(*) FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE status='ACTIVE' AND LOWER(LTRIM(RTRIM(email)))=? AND user_id<>?",Integer.class,c.newEmail,u.id)>0)return result(409,"Email unavailable");
  db.update("UPDATE dbo.users SET email=?,email_verified=1,email_verified_at=? WHERE user_id=?",c.newEmail,now(),u.id);
  db.update("UPDATE dbo.user_login_otp SET otp_status='CANCELLED' WHERE user_id=? AND otp_status IN ('PENDING','SENT')",u.id);
  db.update("UPDATE dbo.password_reset_tokens SET reset_status='CANCELLED' WHERE user_id=? AND reset_status IN ('PENDING','VERIFIED')",u.id);
  sessions.revoke(u.name);notifyAfterCommit(u.email,"Shree Vani - Email changed","Your registered email was changed. Contact support if you did not request this.");
 }else db.update("UPDATE dbo.users SET email_verified=1,email_verified_at=? WHERE user_id=?",now(),u.id);
 db.update("UPDATE dbo.user_email_change_requests SET request_status='COMPLETED',verified_at=?,completed_at=? WHERE challenge_id=?",now(),now(),id);return new Result(200,change?"Email changed. Sign in again.":"Email verified",null,change);}
 @Transactional public Result cancel(String bearer,HttpServletRequest req){sessions.checkOrigin(req);User u=user(bearer);db.update("UPDATE dbo.user_email_change_requests SET request_status='CANCELLED',cancelled_at=? WHERE user_id=? AND request_status IN ('PENDING','SENT')",now(),u.id);return result(200,"Request cancelled");}
}
