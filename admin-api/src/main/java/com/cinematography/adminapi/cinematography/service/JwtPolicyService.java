package com.cinematography.adminapi.cinematography.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service @RequiredArgsConstructor
public class JwtPolicyService {
 private final AuthenticationPolicyService policies;
 public record Policy(int accessMinutes,int refreshHours,int retentionDays) {}
 public Policy current() {try {var d=policies.current();int a=d.getJwtAccessTokenExpiryMinutes(),r=d.getRefreshTokenExpiryHours(),t=d.getRefreshTokenRetentionDays();if(a<5||a>60||r<1||r>24||t<30||t>365||r>d.getSessionMaxDurationHours())throw new IllegalArgumentException();return new Policy(a,r,t);}catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Token policy unavailable");}}
}
