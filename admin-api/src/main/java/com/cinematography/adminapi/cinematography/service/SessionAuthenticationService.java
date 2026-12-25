package com.cinematography.adminapi.cinematography.service;
import com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver;
import com.cinematography.adminapi.exception.OtpAuthenticationException;
import java.time.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.cinematography.cust.service.JwtService;
import com.cinematography.adminapi.cinematography.dtos.SessionTokenDetails;
import lombok.RequiredArgsConstructor;
import com.cinematography.adminapi.cinematography.dtos.ActiveSessionDetails;
import com.cinematography.adminapi.cinematography.util.BrowserDetailsUtil;
import io.jsonwebtoken.Claims;
@Service @RequiredArgsConstructor
public class SessionAuthenticationService {
 private final TrustedClientIpResolver clientIpResolver;
 private final JdbcTemplate db;
 private final JwtService jwt;
 private final LoginRiskService loginRisk;
 private final SessionPolicyService sessionPolicy;
 private final JwtPolicyService jwtPolicy;
 @Value("${microservice.security.session.enabled:false}") private boolean enabled;
 @Value("${microservice.security.session.issuer:localhost}") private String issuer;
 @Value("${microservice.security.session.origin:https://localhost}") private String origin;
 @Value("${microservice.security.session.internal-key:}") private String internalKey;
 @Value("${microservice.security.session.force-logout-admin-ids:}") private String forceAdminIds;
 private static final SecureRandom RANDOM=new SecureRandom();
 private static final String COOKIE_PREFIX="svRefresh_";
 private String cookieName(String sid){return COOKIE_PREFIX+canonicalSid(sid);}
 private String canonicalSid(String sid){
  try {String value=UUID.fromString(sid).toString();if(!value.equals(sid))throw denied();return value;}
  catch(IllegalArgumentException|NullPointerException e){throw denied();}
 }
 public boolean enabled(){return enabled;}
 private LocalDateTime now(){return LocalDateTime.now(ZoneOffset.UTC);}
 private ResponseStatusException denied(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid or expired session");}
 private String hash(String s){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 private void lockUser(long id){db.queryForObject("SELECT user_id FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE user_id=?",Long.class,id);}
 private void cookie(HttpServletResponse res,String sid,String value,long seconds){String header=ResponseCookie.from(cookieName(sid),value).httpOnly(true).secure(true).sameSite("Strict").path("/admin/users/admin").maxAge(seconds).build().toString();
 if(!org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) throw new IllegalStateException("Transaction required");
 org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){public void afterCommit(){res.addHeader("Set-Cookie",header);}});}
 public void checkOrigin(HttpServletRequest req){if(!origin.equals(req.getHeader("Origin")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Invalid origin");}
 public void checkInternal(HttpServletRequest req){if(internalKey.length()<32 || !MessageDigest.isEqual(internalKey.getBytes(StandardCharsets.UTF_8),Objects.toString(req.getHeader("X-Session-Key"),"").getBytes(StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session validation unavailable");}
 private record S(String id,long user,String username,long role,String method,LocalDateTime idle,LocalDateTime end){}
 private S load(String id){var rows=db.query("SELECT s.session_id,s.user_id,u.username,u.role_id,s.login_method,s.idle_expires_at,s.expires_at FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE s.session_id=? AND s.session_status='ACTIVE' AND u.status='ACTIVE' AND u.admin_locked=0 AND u.force_password_change=0",(r,i)->new S(r.getString(1),r.getLong(2),r.getString(3),r.getLong(4),r.getString(5),r.getTimestamp(6).toLocalDateTime(),r.getTimestamp(7).toLocalDateTime()),id); if(rows.isEmpty())throw denied(); S s=rows.getFirst(); if(!s.idle.isAfter(now())||!s.end.isAfter(now()))throw denied(); return s;}
 private long epoch(LocalDateTime t){return t.toInstant(ZoneOffset.UTC).toEpochMilli();}
 private SessionTokenDetails issue(S s){return new SessionTokenDetails(jwt.generateSessionToken(s.username,Map.of("iss",issuer,"username",s.username,"userId",s.user,"roleId",s.role,"loginMethod",s.method),s.id,Math.min(Duration.between(now(),s.end).toMillis(),Duration.ofMinutes(jwtPolicy.current().accessMinutes()).toMillis())),s.id,epoch(s.idle),epoch(s.end));}
 private void audit(S s,String action){db.update("INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,created_by) VALUES(?,?,?,?,?,'SUCCESS',?)",s.id,s.user,s.username,s.method,action,s.username);}
 private long rotate(S s,HttpServletResponse res){byte[] b=new byte[32];RANDOM.nextBytes(b);String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(b);LocalDateTime issued=now();LocalDateTime cap=issued.plusHours(jwtPolicy.current().refreshHours());LocalDateTime expiry=cap.isBefore(s.end)?cap:s.end; db.update("INSERT dbo.refresh_tokens(session_id,token_hash,issued_at,expires_at,created_by) VALUES(?,?,?,?,?)",s.id,hash(raw),issued,expiry,s.username);long id=db.queryForObject("SELECT refresh_token_id FROM dbo.refresh_tokens WHERE token_hash=?",Long.class,hash(raw));cookie(res,s.id,raw,Math.max(0,Duration.between(now(),expiry).toSeconds()));return id;}
 @Transactional public String start(String legacy,String method,HttpServletRequest req,HttpServletResponse res){return startInternal(legacy,method,req,res,false);}
 @Transactional public String startAfterEmailOtpMfa(String legacy,HttpServletRequest req,HttpServletResponse res){return startInternal(legacy,"EMAIL_OTP",req,res,true);}
 String startAfterPasswordMfa(String legacy,HttpServletRequest req,HttpServletResponse res){return startInternal(legacy,"PASSWORD",req,res,true);}
 private String startInternal(String legacy,String method,HttpServletRequest req,HttpServletResponse res,boolean verifiedMfa){if(!enabled)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session security required"); Claims c=jwt.validateToken(legacy).getPayload();String username=c.getSubject();long user=db.queryForObject("SELECT user_id FROM dbo.users WHERE username=? AND status='ACTIVE'",Long.class,username);lockUser(user);if(!Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.users WHERE user_id=? AND status='ACTIVE' AND admin_locked=0 AND force_password_change=0 AND username=?) THEN 1 ELSE 0 END",Boolean.class,user,username)))throw denied();if(!verifiedMfa && Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.user_mfa WHERE user_id=? AND enabled=1) THEN 1 ELSE 0 END",Boolean.class,user)))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"MFA login integration required");LocalDateTime n=now();Long count=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE' AND expires_at>? AND idle_expires_at>?",Long.class,user,n,n);var p=sessionPolicy.current();long limit=p.limit();
 if(limit<1)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Invalid session policy");
 final String ip=clientIp(req);
 if(count>=limit){
  if(!p.replace() || !"true".equals(req.getParameter("replaceOldest")) || count!=limit)
   throw new ResponseStatusException(HttpStatus.CONFLICT,"Session limit reached");
  String victim=db.queryForObject("SELECT TOP (1) session_id FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE' AND expires_at>? AND idle_expires_at>? ORDER BY login_at,session_id",String.class,user,n,n);
  S selected=load(victim);terminate(victim,"REVOKED","SESSION_REPLACED");audit(selected,"SESSION_REVOKED");cookie(res,victim,"",0);
 }String id=UUID.randomUUID().toString();db.update("INSERT dbo.user_sessions(session_id,user_id,login_method,login_at,last_activity_at,idle_expires_at,expires_at,created_by,user_agent,ip_address) VALUES(?,?,?,?,?,?,?,?,?,?)",id,user,method,n,n,(n.plusMinutes(p.idle()).isBefore(n.plusHours(p.hours()))?n.plusMinutes(p.idle()):n.plusHours(p.hours())),n.plusHours(p.hours()),username,limited(req.getHeader("User-Agent"),1000),ip);S s=load(id);rotate(s,res);audit(s,"SESSION_CREATED");if("EMAIL_OTP".equals(method))db.update("UPDATE dbo.users SET login_dt=?,last_login_method=? WHERE user_id=?",LocalDateTime.now(ZoneId.of("Asia/Kolkata")),method,user);loginRisk.success(user,username,limited(req.getHeader("User-Agent"),1000),ip);return issue(s).token();}
 private S authenticated(String bearer){if(bearer==null||!bearer.startsWith("Bearer "))throw denied();try{Claims c=jwt.validateToken(bearer.substring(7)).getPayload();if(!issuer.equals(c.getIssuer()))throw denied();S s=load(c.get("sid",String.class));if(!s.username.equals(c.getSubject()) || !(c.get("roleId") instanceof Number role) || role.longValue()!=s.role || !(c.get("userId") instanceof Number user) || user.longValue()!=s.user)throw denied();return s;}catch(io.jsonwebtoken.JwtException|IllegalArgumentException e){throw denied();}}
 @Transactional public SessionTokenDetails status(String bearer,boolean touch){S s=authenticated(bearer);lockUser(s.user);s=authenticated(bearer);if(touch){var p=sessionPolicy.current();LocalDateTime n=now();LocalDateTime idle=n.plusMinutes(p.idle()).isBefore(s.end)?n.plusMinutes(p.idle()):s.end;db.update("UPDATE dbo.user_sessions SET last_activity_at=?,idle_expires_at=? WHERE session_id=?",n,idle,s.id);s=load(s.id);}return new SessionTokenDetails(null,s.id,epoch(s.idle),epoch(s.end));}
 // Lock the user before reading the mutable token status. Never accept a cookie
 // belonging to another session, and never return a replacement for a USED token.
 @Transactional(noRollbackFor = RefreshReuseException.class)
 public SessionTokenDetails refresh(String expectedSessionId,HttpServletRequest req,HttpServletResponse res){
  checkOrigin(req);
  String sid=canonicalSid(expectedSessionId);
  String name=cookieName(sid);
  var cookies=Arrays.stream(Optional.ofNullable(req.getCookies()).orElse(new Cookie[0]))
      .filter(c->name.equals(c.getName())).toList();
  if(cookies.size()!=1)throw denied();
  String raw=cookies.getFirst().getValue();
  if(raw==null||!raw.matches("[A-Za-z0-9_-]{43}"))throw denied();
  String h=hash(raw);
  var ids=db.query("SELECT session_id FROM dbo.refresh_tokens WHERE token_hash=? AND session_id=?",(r,i)->r.getString(1),h,sid);
  if(ids.size()!=1)throw denied();
  S s=load(sid);
  lockUser(s.user);
  s=load(sid);
  String tokenStatus=db.queryForObject("SELECT token_status FROM dbo.refresh_tokens WHERE token_hash=? AND session_id=?",String.class,h,sid);
  if("USED".equals(tokenStatus)){
   terminate(sid,"REVOKED","REFRESH_TOKEN_REUSE");
   audit(s,"REFRESH_TOKEN_REUSE");
   cookie(res,sid,"",0);
   throw new RefreshReuseException();
  }
  int changed=db.update("UPDATE dbo.refresh_tokens SET token_status='USED',last_used_at=? WHERE token_hash=? AND session_id=? AND token_status='ACTIVE' AND expires_at>?",now(),h,sid,now());
  if(changed!=1)throw denied();
  long next=rotate(s,res);
  db.update("UPDATE dbo.refresh_tokens SET replaced_by_token_id=? WHERE token_hash=? AND session_id=?",next,h,sid);
  audit(s,"TOKEN_REFRESH");
  return issue(s);
 }
 @Transactional public void logout(String bearer,HttpServletResponse res){if(!enabled)return;S s=authenticated(bearer);lockUser(s.user);s=authenticated(bearer);db.update("UPDATE dbo.user_sessions SET session_status='LOGGED_OUT',logout_at=? WHERE session_id=?",now(),s.id);db.update("UPDATE dbo.refresh_tokens SET token_status='REVOKED',revoked_at=? WHERE session_id=? AND token_status='ACTIVE'",now(),s.id);audit(s,"LOGOUT");cookie(res,s.id,"",0);}
 @Transactional public void revoke(String username){if(!enabled)return;var ids=db.query("SELECT user_id FROM dbo.users WHERE username=?",(r,i)->r.getLong(1),username);if(ids.isEmpty())return;long id=ids.getFirst();lockUser(id);db.update("UPDATE t SET token_status='REVOKED',revoked_at=? FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id WHERE s.user_id=? AND t.token_status='ACTIVE'",now(),id);db.update("UPDATE dbo.user_sessions SET session_status='REVOKED',revoked_at=? WHERE user_id=? AND session_status='ACTIVE'",now(),id);}

 private static final class RefreshReuseException extends ResponseStatusException {
  RefreshReuseException(){super(HttpStatus.UNAUTHORIZED,"Refresh token reuse detected");}
 }
 // Called inside the MFA mutation transaction; never commit revocation separately.
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
 public void revokeAfterMfaChange(long userId,String reason){
  if(!Set.of("MFA_ACTIVATED","MFA_DEACTIVATED","MFA_REPLACED").contains(reason))throw new IllegalArgumentException("Invalid MFA revocation reason");
  lockUser(userId);
  var ids=db.query("SELECT session_id FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE' ORDER BY session_id",(r,i)->r.getString(1),userId);
  for(String id:ids){
   terminate(id,"REVOKED",reason);
   db.update("INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,created_by) SELECT s.session_id,s.user_id,u.username,s.login_method,'SESSION_REVOKED','SUCCESS','SYSTEM' FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE s.session_id=?",id);
  }
  db.update("UPDATE t SET token_status='REVOKED',revoked_at=?,revocation_reason=?,modified_at=?,modified_by='SYSTEM' FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id WHERE s.user_id=? AND t.token_status='ACTIVE'",now(),reason,now(),userId);
 }
 private void terminate(String id,String status,String reason){
  LocalDateTime n=now();
  db.update("UPDATE dbo.user_sessions SET session_status=?,revoked_at=CASE WHEN ?='REVOKED' THEN ? ELSE revoked_at END,revocation_reason=?,modified_at=?,modified_by='SYSTEM' WHERE session_id=? AND session_status='ACTIVE'",status,status,n,reason,n,id);
  db.update("UPDATE dbo.refresh_tokens SET token_status='REVOKED',revoked_at=?,revocation_reason=?,modified_at=?,modified_by='SYSTEM' WHERE session_id=? AND token_status='ACTIVE'",n,reason,n,id);
 }
 @Transactional public void logoutAll(String bearer,HttpServletRequest req,HttpServletResponse res){
  checkOrigin(req); S current=authenticated(bearer);lockUser(current.user);current=authenticated(bearer);
  var ids=db.query("SELECT session_id FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE' ORDER BY session_id",(r,i)->r.getString(1),current.user);
  for(String id:ids){terminate(id,"REVOKED","LOGOUT_ALL");cookie(res,id,"",0);}
  audit(current,"LOGOUT_ALL");
 }
 public List<String> cleanupCandidates(){return db.query("SELECT TOP (200) session_id FROM dbo.user_sessions WHERE session_status='ACTIVE' AND (expires_at<=SYSUTCDATETIME() OR idle_expires_at<=SYSUTCDATETIME()) ORDER BY expires_at,session_id",(r,i)->r.getString(1));}
 @Transactional public void cleanupSession(String id){
  var users=db.query("SELECT user_id FROM dbo.user_sessions WHERE session_id=?",(r,i)->r.getLong(1),id);if(users.isEmpty())return;lockUser(users.getFirst());
  var rows=db.query("SELECT s.session_id,s.user_id,u.username,u.role_id,s.login_method,s.idle_expires_at,s.expires_at FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE s.session_id=? AND s.session_status='ACTIVE'",(r,i)->new S(r.getString(1),r.getLong(2),r.getString(3),r.getLong(4),r.getString(5),r.getTimestamp(6).toLocalDateTime(),r.getTimestamp(7).toLocalDateTime()),id);
  if(rows.isEmpty())return;S s=rows.getFirst();LocalDateTime n=now();
  if(!s.end.isAfter(n)){terminate(id,"EXPIRED","SESSION_EXPIRED");audit(s,"SESSION_EXPIRED");}
  else if(!s.idle.isAfter(n)){terminate(id,"IDLE_TIMEOUT","SESSION_IDLE_TIMEOUT");audit(s,"SESSION_IDLE_TIMEOUT");}
 }
 @Transactional public int cleanupAudit(int days){return db.update("DELETE TOP (200) FROM dbo.user_session_audit WHERE created_at<?",now().minusDays(days));}

 @Transactional(readOnly=true) public Map<String,Object> policy(String bearer){authenticated(bearer);var p=sessionPolicy.current();return Map.of("idleTimeoutMinutes",p.idle(),"warningBeforeExpiryMinutes",p.warning(),"maxSessionDurationHours",p.hours(),"maxActiveSessions",p.limit(),"allowMultipleSessions",p.multiple(),"replaceOldestSessionAllowed",p.replace(),"refreshRotation",true,"accessTokenExpiryMinutes",jwtPolicy.current().accessMinutes(),"refreshTokenExpiryHours",jwtPolicy.current().refreshHours());}
 @Transactional(readOnly=true) public List<Map<String,Object>> ownAudit(String bearer){S s=authenticated(bearer);return db.queryForList("SELECT TOP (500) action,action_status,login_method,created_at FROM dbo.user_session_audit WHERE user_id=? ORDER BY created_at DESC",s.user);}
 private String limited(String value,int max){return value==null?null:value.substring(0,Math.min(value.length(),max));}
 private String clientIp(HttpServletRequest req){
  try {return clientIpResolver.resolveClientIp(req);}
  catch(OtpAuthenticationException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session client IP unavailable");}
 }
 @Transactional(readOnly=true)
 public Map<String,Object> activeSessions(String bearer){
  S current=authenticated(bearer);
  List<ActiveSessionDetails> rows=db.query("""
   SELECT session_id,user_agent,ip_address,login_method,login_at,last_activity_at,idle_expires_at,expires_at
   FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE'
   AND idle_expires_at>SYSUTCDATETIME() AND expires_at>SYSUTCDATETIME()
   ORDER BY CASE WHEN session_id=? THEN 0 ELSE 1 END,login_at DESC
   """,(r,i)->{
    String id=r.getString(1),ua=r.getString(2);
    return new ActiveSessionDetails(id,id.equals(current.id),BrowserDetailsUtil.browser(ua),BrowserDetailsUtil.os(ua),r.getString(3),r.getString(4),epoch(r.getTimestamp(5).toLocalDateTime()),epoch(r.getTimestamp(6).toLocalDateTime()),epoch(r.getTimestamp(7).toLocalDateTime()),epoch(r.getTimestamp(8).toLocalDateTime()));
   },current.user,current.id);
  return Map.of("sessions",rows,"maxActiveSessions",sessionPolicy.current().limit());
 }
 @Transactional
 public void logoutDevice(String bearer,String target,HttpServletRequest req){
  checkOrigin(req);target=canonicalSid(target);S current=authenticated(bearer);lockUser(current.user);current=authenticated(bearer);
  if(current.id.equals(target))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use normal logout for current session");
  var ids=db.query("SELECT session_id FROM dbo.user_sessions WHERE session_id=? AND user_id=? AND session_status='ACTIVE' AND idle_expires_at>SYSUTCDATETIME() AND expires_at>SYSUTCDATETIME()",(r,i)->r.getString(1),target,current.user);
  if(ids.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Session not found");
  S selected=load(target);terminate(target,"REVOKED","DEVICE_LOGOUT");audit(selected,"SESSION_REVOKED");
 }

 private boolean forceAllowed(S actor){
  return actor.role==1 && Arrays.stream(forceAdminIds.split(",")).map(String::strip).anyMatch(v->v.equals(Long.toString(actor.user)));
 }
 @Transactional(readOnly=true) public boolean canForceLogout(String bearer){return forceAllowed(authenticated(bearer));}
 @Transactional public int forceLogout(String bearer,long targetUser,String targetSession,HttpServletRequest req){
  checkOrigin(req);S actor=authenticated(bearer);
  if(!forceAllowed(actor)||targetUser==actor.user)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Operation not permitted");
  if(targetUser<=0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid user ID");
  if(targetSession!=null&&!targetSession.isBlank())targetSession=canonicalSid(targetSession);else targetSession=null;
  if(!Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.users WHERE user_id=?) THEN 1 ELSE 0 END",Boolean.class,targetUser)))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found");
  // Stable lock ordering for concurrent administrator actions.
  lockUser(Math.min(actor.user,targetUser));lockUser(Math.max(actor.user,targetUser));
  actor=authenticated(bearer);if(!forceAllowed(actor))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Operation not permitted");
  var ids=db.query("SELECT session_id FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE' AND idle_expires_at>SYSUTCDATETIME() AND expires_at>SYSUTCDATETIME() AND (? IS NULL OR session_id=?) ORDER BY session_id",(r,i)->r.getString(1),targetUser,targetSession,targetSession);
  for(String id:ids){S selected=load(id);terminate(id,"REVOKED","ADMIN_FORCE_LOGOUT");db.update("INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,created_by) VALUES(?,?,?,?,?,'SUCCESS',?)",id,selected.user,selected.username,selected.method,"SESSION_REVOKED",actor.username);}
  return ids.size();
 }
}
