package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class LoginPolicyService {
 private final AuthenticationPolicyService policies;
 public record Policy(boolean password, boolean emailOtp, boolean recovery, int attempts, int lockMinutes) {}
 public Policy current(){ return read(false); }
 public Policy currentLocked(){ return read(true); }
 private Policy read(boolean locked){
  try {
   var p=locked ? policies.currentLocked() : policies.current();
   if(p.getPasswordLoginEnabled()==null || p.getEmailOtpLoginEnabled()==null || p.getPasswordRecoveryEnabled()==null || p.getMaxFailedLoginAttempts()==null || p.getAccountLockDurationMinutes()==null || p.getMaxFailedLoginAttempts()<3 || p.getMaxFailedLoginAttempts()>10 || p.getAccountLockDurationMinutes()<5 || p.getAccountLockDurationMinutes()>1440) throw new IllegalStateException();
   return new Policy(p.getPasswordLoginEnabled(),p.getEmailOtpLoginEnabled(),p.getPasswordRecoveryEnabled(),p.getMaxFailedLoginAttempts(),p.getAccountLockDurationMinutes());
  } catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Login policy unavailable");}
 }
}
