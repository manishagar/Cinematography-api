package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class LoginPolicyService {
 private final AuthenticationPolicyService policies;
 @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.maintenance:false}") private boolean maintenanceEnabled;
 private boolean maintenanceBlocks(com.cinematography.adminapi.cinematography.dtos.AuthenticationSettingsDetails p){
  var now=java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
  return maintenanceEnabled && Boolean.TRUE.equals(p.getMaintenanceEnabled()) &&
    Boolean.TRUE.equals(p.getMaintenanceBlockNewLogins()) &&
    p.getMaintenanceStartAt()!=null && p.getMaintenanceEndAt()!=null &&
    !now.isBefore(p.getMaintenanceStartAt()) && now.isBefore(p.getMaintenanceEndAt());
 }
 public record Policy(boolean password, boolean emailOtp, boolean recovery, int attempts, int lockMinutes, boolean maintenanceActive, String maintenanceMessage, java.time.LocalDateTime maintenanceEndAt) {}
 public Policy current(){ return read(false); }
 public Policy currentLocked(){ return read(true); }
 private Policy read(boolean locked){
  try {
   var p=locked ? policies.currentLocked() : policies.current();
   if(p.getPasswordLoginEnabled()==null || p.getEmailOtpLoginEnabled()==null || p.getPasswordRecoveryEnabled()==null || p.getMaxFailedLoginAttempts()==null || p.getAccountLockDurationMinutes()==null || p.getMaxFailedLoginAttempts()<3 || p.getMaxFailedLoginAttempts()>10 || p.getAccountLockDurationMinutes()<5 || p.getAccountLockDurationMinutes()>1440) throw new IllegalStateException();
   boolean blocked=maintenanceBlocks(p);
   return new Policy(!blocked && p.getPasswordLoginEnabled(),!blocked && p.getEmailOtpLoginEnabled(),p.getPasswordRecoveryEnabled(),p.getMaxFailedLoginAttempts(),p.getAccountLockDurationMinutes(), blocked, blocked ? p.getMaintenanceMessage() : null, blocked ? p.getMaintenanceEndAt() : null);
  } catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Login policy unavailable");}
 }
}
