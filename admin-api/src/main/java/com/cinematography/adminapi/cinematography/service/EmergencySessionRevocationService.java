package com.cinematography.adminapi.cinematography.service;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
@Service @RequiredArgsConstructor
public class EmergencySessionRevocationService {
 @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.emergency-sessions:false}") private boolean emergencyEnabled;
 private final JdbcTemplate db;
 private final AuthenticationSettingsAccessService access;
 @Transactional public long preview(String bearer,long userId){
  var actor=access.read(bearer); if(userId<=0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  if(actor.id()==userId)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  var roles=db.queryForList("SELECT role_id FROM dbo.users WHERE user_id=?",Long.class,userId);
  if(roles.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  if(roles.getFirst()==1L)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  return db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE'",Long.class,userId);
 }
 @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
 public int revoke(String bearer,long userId,String password,String reason,HttpServletRequest request){
  if(!emergencyEnabled)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  if(userId<=0||reason==null||reason.strip().length()<5||reason.length()>250)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  var actor=access.write(bearer,password,request);
  if(actor.id()==userId)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  var users=db.queryForList("SELECT username,role_id FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE user_id=?",userId);
  if(users.size()!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  // Preserve all role-1 accounts until distinct Super Admin roles are available.
  if(((Number)users.getFirst().get("role_id")).longValue()==1)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  db.update("INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,description,created_by) SELECT session_id,user_id,?,login_method,'SESSION_REVOKED','SUCCESS',?,? FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE'",users.getFirst().get("username"),reason,actor.username(),userId);
  db.update("UPDATE t SET token_status='REVOKED',revoked_at=SYSUTCDATETIME(),revocation_reason=? FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id WHERE s.user_id=? AND t.token_status='ACTIVE'",reason,userId);
  return db.update("UPDATE dbo.user_sessions SET session_status='REVOKED',revoked_at=SYSUTCDATETIME(),revocation_reason=?,modified_at=SYSUTCDATETIME(),modified_by=? WHERE user_id=? AND session_status='ACTIVE'",reason,actor.username(),userId);
 }
}
