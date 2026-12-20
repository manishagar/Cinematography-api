package com.cinematography.adminapi.cinematography.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.LoggerFactory;
@Component @RequiredArgsConstructor
public class SessionMaintenance {
 private final SessionAuthenticationService sessions;
 @Value("${microservice.security.session.cleanup.enabled:true}") private boolean cleanupEnabled;
 @Value("${microservice.security.session.audit-retention-days:90}") private int retention;
 @Scheduled(cron="${microservice.security.session.cleanup-cron:0 */5 * * * *}",zone="UTC")
 public void cleanup(){if(!cleanupEnabled||!sessions.enabled())return; for(String id:sessions.cleanupCandidates()){try{sessions.cleanupSession(id);}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Session cleanup failed",e);}}}
 @Scheduled(cron="${microservice.security.session.audit-cleanup-cron:0 0 2 * * *}",zone="UTC")
 public void audit(){if(cleanupEnabled&&sessions.enabled()&&retention>=90)for(int i=0;i<50;i++)if(sessions.cleanupAudit(retention)<200)break;}
}
