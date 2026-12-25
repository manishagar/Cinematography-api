package com.cinematography.adminapi.cinematography.service;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class SessionPolicyReconciliationService {
 private final JdbcTemplate db;
 private final SessionPolicyService policies;
 public record Row(String id, LocalDateTime login, LocalDateTime activity, LocalDateTime idle, LocalDateTime end) {}
 public record Decision(String id, LocalDateTime idle, LocalDateTime end, boolean revoke) {}
 static LocalDateTime min(LocalDateTime a,LocalDateTime b){return a.isBefore(b)?a:b;}
 public static List<Decision> plan(List<Row> rows, int idleMinutes,int hours,int limit,LocalDateTime now){
  var result=new ArrayList<Decision>(); int kept=0;
  for(var r:rows.stream().sorted(Comparator.comparing(Row::login).thenComparing(Row::id).reversed()).toList()){
   var end=min(r.end(),r.login().plusHours(hours)); var idle=min(min(r.idle(),r.activity().plusMinutes(idleMinutes)),end);
   boolean revoke=!end.isAfter(now)||!idle.isAfter(now)||idle.isBefore(r.activity())||kept>=limit;
   if(!revoke)kept++;
   if(revoke||!end.equals(r.end())||!idle.equals(r.idle()))result.add(new Decision(r.id(),idle,end,revoke));
  } return List.copyOf(result);
 }
 private List<Row> rows(long user){return db.query("SELECT session_id,login_at,last_activity_at,idle_expires_at,expires_at FROM dbo.user_sessions WHERE user_id=? AND session_status='ACTIVE'",(r,i)->new Row(r.getString(1),r.getObject(2,LocalDateTime.class),r.getObject(3,LocalDateTime.class),r.getObject(4,LocalDateTime.class),r.getObject(5,LocalDateTime.class)),user);}
 public List<Long> usersAfter(long after){return db.query("SELECT DISTINCT TOP (200) user_id FROM dbo.user_sessions WHERE session_status='ACTIVE' AND user_id>? ORDER BY user_id",(r,i)->r.getLong(1),after);}
 @Transactional public int reconcile(long user){
  db.queryForObject("SELECT user_id FROM dbo.users WITH (UPDLOCK,HOLDLOCK) WHERE user_id=?",Long.class,user);
  var p=policies.current(); var now=LocalDateTime.now(ZoneOffset.UTC); int count=0;
  for(var d:plan(rows(user),p.idle(),p.hours(),p.limit(),now)){
   if(d.revoke()){
    int n=db.update("UPDATE dbo.user_sessions SET session_status='REVOKED',revoked_at=?,revocation_reason='POLICY_RECONCILIATION',modified_at=?,modified_by='SYSTEM' WHERE session_id=? AND session_status='ACTIVE'",now,now,d.id());
    if(n==0)continue;
    db.update("UPDATE dbo.refresh_tokens SET token_status='REVOKED',revoked_at=?,revocation_reason='POLICY_RECONCILIATION',modified_at=?,modified_by='SYSTEM' WHERE session_id=? AND token_status='ACTIVE'",now,now,d.id());
    db.update("INSERT dbo.user_session_audit(session_id,user_id,username,login_method,action,action_status,created_by) SELECT s.session_id,s.user_id,u.username,s.login_method,'SESSION_REVOKED','SUCCESS','SYSTEM' FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE s.session_id=?",d.id());
   }else{
    db.update("UPDATE dbo.user_sessions SET idle_expires_at=?,expires_at=?,modified_at=?,modified_by='SYSTEM' WHERE session_id=? AND session_status='ACTIVE'",d.idle(),d.end(),now,d.id());
   } count++;
  }return count;
 }
}
