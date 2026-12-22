package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class OtpPolicyService {
 private final AuthenticationPolicyService policies;
 public record Policy(int length,int expiryMinutes,int maxAttempts,int resendSeconds,int hourlyLimit,long version) {
  public Policy { if(length<6||length>8||expiryMinutes<1||expiryMinutes>10||maxAttempts<3||maxAttempts>10||resendSeconds<30||resendSeconds>300||resendSeconds>=expiryMinutes*60||hourlyLimit<1||hourlyLimit>20||version<0) throw new IllegalArgumentException("Invalid OTP policy"); }
 }
 public Policy current() { try { var s=policies.current(); return new Policy(s.getOtpLength(),s.getOtpExpiryMinutes(),s.getOtpMaxAttempts(),s.getOtpResendIntervalSeconds(),s.getOtpMaxRequestsPerUserHour(),s.getSettingsVersion()); } catch(RuntimeException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"OTP policy unavailable"); } }
}
