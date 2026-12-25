package com.cinematography.adminapi.cinematography.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class CaptchaAttemptGate {
 private final JdbcTemplate db;
 private final RateLimitPolicyService policies;
 @Transactional(propagation=Propagation.REQUIRES_NEW)
 public boolean required(String ip,String flow) {
  var policy=policies.captcha(); if(!policy.enabled())return false; int freeAttempts=policy.freeAttempts();
  String key=LoginRiskService.hash(flow+":"+ip);
  var now=LocalDateTime.now(ZoneOffset.UTC);
  var rows=db.query("SELECT window_start,attempts FROM dbo.captcha_attempt_window WITH (UPDLOCK,HOLDLOCK) WHERE bucket=?",(r,i)->java.util.Map.entry(r.getObject(1,LocalDateTime.class),r.getInt(2)),key);
  if(rows.isEmpty()){db.update("INSERT dbo.captcha_attempt_window(bucket,window_start,attempts) VALUES(?,?,1)",key,now);return freeAttempts<=0;}
  var row=rows.getFirst();
  if(!row.getKey().plusSeconds(policy.seconds()).isAfter(now)){db.update("UPDATE dbo.captcha_attempt_window SET window_start=?,attempts=1 WHERE bucket=?",now,key);return freeAttempts<=0;}
  if(row.getValue()>=Math.max(0,freeAttempts))return true;
  db.update("UPDATE dbo.captcha_attempt_window SET attempts=attempts+1 WHERE bucket=?",key);return false;
 }
}
