package com.cinematography.adminapi.cinematography.service;
import java.util.*; import org.springframework.stereotype.Service; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus; import lombok.RequiredArgsConstructor; import jakarta.servlet.http.HttpServletRequest;
@Service @RequiredArgsConstructor
public class TrustedDeviceService {
 private final JdbcTemplate db; private final SessionAuthenticationService sessions;
 private final AuthenticationPolicyService policies; private final PasswordCredentialService credentials; private final com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver trustedIp;
 private final java.security.SecureRandom random=new java.security.SecureRandom();
 @Transactional public List<Map<String,Object>> list(String bearer){var s=sessions.status(bearer,false);return db.queryForList("SELECT d.trusted_device_id,d.device_name,d.trusted_at,d.trust_expires_at,d.last_used_at,d.ip_address FROM dbo.user_trusted_devices d JOIN dbo.user_sessions s ON s.user_id=d.user_id WHERE s.session_id=? AND d.revoked_at IS NULL AND d.trust_expires_at>SYSUTCDATETIME() ORDER BY d.trusted_at DESC",s.sessionId());}
 @Transactional public Map<String,Object> readiness(String bearer){
  var session=sessions.status(bearer,false); var p=policies.currentLocked();
  var passwordEnabled=db.queryForObject("SELECT u.password_login_enabled FROM dbo.users u JOIN dbo.user_sessions s ON s.user_id=u.user_id WHERE s.session_id=?",Boolean.class,session.sessionId());
  Integer days=p.getTrustedDeviceValidityDays(), limit=p.getMaxTrustedDevicesPerUser(), attempts=p.getReauthMaxAttempts(), minutes=p.getReauthLockDurationMinutes();
  boolean enabled=Boolean.TRUE.equals(p.getTrustedDevicesEnabled());
  boolean ready=enabled && Boolean.TRUE.equals(passwordEnabled) && days!=null && days>=1 && days<=90 && limit!=null && limit>=1 && limit<=10 && attempts!=null && attempts>=3 && attempts<=10 && minutes!=null && minutes>=5 && minutes<=60;
  Map<String,Object> result=new LinkedHashMap<>(); result.put("enabled",enabled); result.put("enrollmentReady",ready); result.put("validityDays",days); result.put("maxDevices",limit); return result;
 }
 @Transactional public int revoke(String bearer,long id,HttpServletRequest request){sessions.checkOrigin(request);var s=sessions.status(bearer,false);return db.update("UPDATE d SET revoked_at=SYSUTCDATETIME(),revoked_by=d.user_id,revocation_reason='USER_REQUEST' FROM dbo.user_trusted_devices d JOIN dbo.user_sessions s ON s.user_id=d.user_id WHERE s.session_id=? AND d.trusted_device_id=? AND d.revoked_at IS NULL",s.sessionId(),id);}
 @Transactional public int revokeAll(String bearer,HttpServletRequest request){sessions.checkOrigin(request);var s=sessions.status(bearer,false);return db.update("UPDATE d SET revoked_at=SYSUTCDATETIME(),revoked_by=d.user_id,revocation_reason='USER_REQUEST_ALL' FROM dbo.user_trusted_devices d JOIN dbo.user_sessions s ON s.user_id=d.user_id WHERE s.session_id=? AND d.revoked_at IS NULL",s.sessionId());}
 @Transactional public int expire(){return db.update("UPDATE TOP (500) dbo.user_trusted_devices SET revoked_at=SYSUTCDATETIME(),revocation_reason='EXPIRED' WHERE revoked_at IS NULL AND trust_expires_at<=SYSUTCDATETIME()");}

 public record Enrollment(String token, String expiresAt) { @Override public String toString(){return "Enrollment[redacted]";} }
 public static class ReauthDenied extends RuntimeException {}
 static String hash(String value){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.GeneralSecurityException e){throw new IllegalStateException(e);}}
 @Transactional(noRollbackFor=ReauthDenied.class)
 public Enrollment enroll(String bearer,String name,String password,HttpServletRequest request){
  sessions.checkOrigin(request); var session=sessions.status(bearer,false); var p=policies.currentLocked();
  if(!Boolean.TRUE.equals(p.getTrustedDevicesEnabled()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Trusted devices disabled");
  if(name==null||name.isBlank()||name.length()>150||password==null||password.isEmpty()||password.length()>1024)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  int days=p.getTrustedDeviceValidityDays(),limit=p.getMaxTrustedDevicesPerUser(),attempts=p.getReauthMaxAttempts(),minutes=p.getReauthLockDurationMinutes();
  if(days<1||days>90||limit<1||limit>10||attempts<3||attempts>10||minutes<5||minutes>60)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
  long id=db.queryForObject("SELECT user_id FROM dbo.user_sessions WHERE session_id=?",Long.class,session.sessionId());
  var now=java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
  db.update("INSERT dbo.user_security_settings(user_id,created_by) SELECT ?,'SYSTEM' WHERE NOT EXISTS(SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",id,id);
  var locked=db.queryForObject("SELECT reauth_locked_until FROM dbo.user_security_settings WHERE user_id=?",(r,i)->r.getObject(1,java.time.LocalDateTime.class),id);
  if(locked!=null&&locked.isAfter(now))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
  if(locked!=null)db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",id);
  var account=db.queryForMap("SELECT username,password,password_algorithm,password_login_enabled FROM dbo.users WHERE user_id=?",id);
  if(!Boolean.TRUE.equals(account.get("password_login_enabled")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Password reauthentication unavailable");
  if(!credentials.matches(password,(String)account.get("password"),(String)account.get("password_algorithm"))){db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=? THEN ? ELSE NULL END WHERE user_id=?",attempts,now.plusMinutes(minutes),id);throw new ReauthDenied();}
  db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",id);
  long count=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_trusted_devices WHERE user_id=? AND revoked_at IS NULL AND trust_expires_at>?",Long.class,id,now);
  if(count>=limit)throw new ResponseStatusException(HttpStatus.CONFLICT,"Trusted device limit reached");
  byte[] bytes=new byte[32];random.nextBytes(bytes);String token=java.util.HexFormat.of().formatHex(bytes);String agent=Objects.toString(request.getHeader("User-Agent"),"");agent=agent.substring(0,Math.min(1000,agent.length()));
  db.update("INSERT dbo.user_trusted_devices(user_id,device_name,device_hash,trust_token_hash,trusted_at,trust_expires_at,ip_address,user_agent,created_by) VALUES(?,?,?,?,?,?,?,?,?)",id,name.strip(),hash(agent),hash(token),now,now.plusDays(days),trustedIp.resolveClientIp(request),agent,account.get("username"));
  return new Enrollment(token,now.plusDays(days).toInstant(java.time.ZoneOffset.UTC).toString());
 }
 // Informational validation only; never grants authentication or bypasses MFA.
 @Transactional public boolean validate(String bearer,String token,HttpServletRequest request){
  sessions.checkOrigin(request);var session=sessions.status(bearer,false);
  if(!Boolean.TRUE.equals(policies.currentLocked().getTrustedDevicesEnabled())||token==null||!token.matches("[0-9a-f]{64}"))return false;
  return db.update("UPDATE d SET last_used_at=SYSUTCDATETIME() FROM dbo.user_trusted_devices d JOIN dbo.user_sessions s ON s.user_id=d.user_id WHERE s.session_id=? AND d.trust_token_hash=? AND d.revoked_at IS NULL AND d.trust_expires_at>SYSUTCDATETIME()",session.sessionId(),hash(token))==1;
 }
}
