package com.cinematography.adminapi.cinematography.service;
import com.cinematography.adminapi.cinematography.config.OtpProperties;
import com.cinematography.adminapi.cinematography.dtos.AuthenticationCapabilitiesDetails;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class AuthenticationCapabilitiesService {
 private final LoginPolicyService loginPolicy;
 private final OtpProperties otp;
 @Value("${app.captcha.enabled:false}") private boolean captcha;
 public AuthenticationCapabilitiesDetails capabilities(){
  var result=new AuthenticationCapabilitiesDetails();
  var policy=loginPolicy.current();
  result.setPasswordLoginEnabled(policy.password()); result.setPasswordRecoveryEnabled(policy.recovery());
  result.setEmailOtpLoginEnabled(policy.emailOtp() && otp.isEnabled() && otp.isEmailEnabled() && otp.getAllowedRoleIds()!=null && otp.getAllowedRoleIds().contains(1L));
  result.setMaintenanceActive(policy.maintenanceActive());
  result.setMaintenanceMessage(policy.maintenanceMessage());
  result.setMaintenanceEndAt(policy.maintenanceEndAt()==null ? null : policy.maintenanceEndAt().atOffset(java.time.ZoneOffset.UTC).toString());
  result.setCaptchaEnabled(captcha); return result;
 }
}
