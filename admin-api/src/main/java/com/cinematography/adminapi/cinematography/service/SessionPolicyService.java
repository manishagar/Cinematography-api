package com.cinematography.adminapi.cinematography.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service @RequiredArgsConstructor
public class SessionPolicyService {
 private final AuthenticationPolicyService policies;
 public record Policy(int idle,int warning,int hours,int limit,boolean multiple,boolean replace,int retention) {}
 public Policy current() {
  try { var d=policies.current();
   int i=d.getSessionIdleTimeoutMinutes(), w=d.getSessionWarningMinutes(), h=d.getSessionMaxDurationHours(), l=d.getMaxActiveSessions(), r=d.getSessionAuditRetentionDays();
   boolean m=d.getMultipleSessionsAllowed(), b=d.getReplaceOldestSessionAllowed();
   if(i<5||i>120||w<1||w>10||w>=i||h<1||h>24||i>h*60||l<1||l>10||(!m&&l!=1)||r<30||r>365) throw new IllegalArgumentException();
   return new Policy(i,w,h,l,m,b,r);
  } catch(RuntimeException e) {throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session policy unavailable");}
 }
}
