package com.cinematography.adminapi.cinematography.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.LoggerFactory;
@Component @RequiredArgsConstructor
public class SessionMaintenance {
 private final SessionAuthenticationService sessions;
 private final SessionPolicyService sessionPolicy;
 private final SessionPolicyReconciliationService reconciliation;
 private long cursor=0;
 @Value("${app.session.reconciliation-enabled:false}") private boolean reconcileEnabled;
 @Scheduled(fixedDelayString="${app.session.reconciliation-delay-ms:60000}")
 public void reconcile(){if(!reconcileEnabled||!sessions.enabled())return; var ids=reconciliation.usersAfter(cursor); if(ids.isEmpty()){cursor=0;return;} for(long id:ids){try{reconciliation.reconcile(id);}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Session reconciliation failed for user {}",id,e);}cursor=id;}}
 private final JwtPolicyService jwtPolicy;
 private final org.springframework.jdbc.core.JdbcTemplate db;
 @Value("${microservice.security.session.cleanup.enabled:true}") private boolean cleanupEnabled;
 @Scheduled(cron="${microservice.security.session.cleanup-cron:0 */5 * * * *}",zone="UTC")
 public void cleanup(){if(!cleanupEnabled||!sessions.enabled())return; for(String id:sessions.cleanupCandidates()){try{sessions.cleanupSession(id);}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Session cleanup failed",e);}}}
 @Scheduled(cron="${microservice.security.session.audit-cleanup-cron:0 0 2 * * *}",zone="UTC")
 public void audit(){if(!cleanupEnabled||!sessions.enabled())return; int retention=sessionPolicy.current().retention(); for(int i=0;i<50;i++)if(sessions.cleanupAudit(retention)<200)break;}
 @Scheduled(cron="${app.refresh.cleanup-cron:0 30 2 * * *}",zone="UTC")
 public void cleanupRefresh(){if(!cleanupEnabled||!sessions.enabled())return; int days=jwtPolicy.current().retentionDays(); for(int i=0;i<50;i++){int count=db.update("DELETE TOP (200) t FROM dbo.refresh_tokens t JOIN dbo.user_sessions s ON s.session_id=t.session_id WHERE s.session_status<>'ACTIVE' AND t.token_status<>'ACTIVE' AND t.expires_at<DATEADD(day,-?,SYSUTCDATETIME()) AND COALESCE(t.modified_at,t.created_at)<DATEADD(day,-?,SYSUTCDATETIME()) AND NOT EXISTS (SELECT 1 FROM dbo.refresh_tokens prior WHERE prior.replaced_by_token_id=t.refresh_token_id)",days,days);if(count<200)break;}}
}
