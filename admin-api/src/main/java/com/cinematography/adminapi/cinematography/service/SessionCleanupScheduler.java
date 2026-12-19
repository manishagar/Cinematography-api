package com.cinematography.adminapi.cinematography.service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
@Component @RequiredArgsConstructor @Slf4j
public class SessionCleanupScheduler {
 private final SessionAuthenticationService sessions;
 @Value("${microservice.security.session.cleanup.enabled:true}") private boolean enabled;
 @Value("${microservice.security.session.audit-retention-days:90}") private int retention;
 @Scheduled(fixedDelayString="${microservice.security.session.cleanup.interval-ms:300000}")
 public void cleanup(){if(!enabled||!sessions.enabled())return;
  for(String id:sessions.cleanupCandidates()){try{sessions.cleanupSession(id);}catch(RuntimeException e){log.warn("Session cleanup failed for {}",id,e);}}
  if(retention>0)sessions.cleanupAudit(retention);
 }
 @Configuration @EnableScheduling static class SchedulingConfiguration {}
}
