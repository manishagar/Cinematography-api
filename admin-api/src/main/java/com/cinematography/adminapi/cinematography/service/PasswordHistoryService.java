package com.cinematography.adminapi.cinematography.service;
import java.util.*; import org.springframework.stereotype.Service; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.transaction.annotation.Transactional; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus; import lombok.RequiredArgsConstructor; import jakarta.servlet.http.HttpServletRequest;
@Service @RequiredArgsConstructor
public class PasswordHistoryService {
 private final JdbcTemplate db; private final PasswordCredentialService credentials; private final PasswordPolicyService policy;
 private record Entry(String hash,String algorithm){}
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
 public boolean reused(long userId,String candidate){
  int count=policy.historyCount();
  var entries=db.query("SELECT TOP (?) password_hash,password_algorithm FROM dbo.user_password_history WHERE user_id=? ORDER BY history_id DESC",(r,i)->new Entry(r.getString(1),r.getString(2)),count,userId);
  return entries.stream().anyMatch(e->credentials.matches(candidate,e.hash(),e.algorithm()));
 }
}
