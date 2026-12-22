package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service @RequiredArgsConstructor
public class RateLimitPolicyService {
 private final AuthenticationPolicyService policies;
 public record Limit(int requests,int seconds) { public Limit { if(requests<1||requests>1000||seconds<10||seconds>86400)throw new IllegalArgumentException("Invalid rate policy"); } }
 public record Captcha(boolean enabled,int freeAttempts,int seconds) { public Captcha { if(freeAttempts<1||freeAttempts>10||seconds<10||seconds>86400)throw new IllegalArgumentException("Invalid CAPTCHA policy"); } }
 public Limit limit(String type) { try { var s=policies.current(); return switch(type) {
 case "IP_SEND" -> new Limit(s.getOtpIpSendMaxRequests(),s.getOtpIpSendWindowSeconds());
 case "IP_VERIFY" -> new Limit(s.getOtpIpVerifyMaxRequests(),s.getOtpIpVerifyWindowSeconds());
 case "DESTINATION_SEND" -> new Limit(s.getOtpDestinationMaxRequests(),s.getOtpDestinationWindowSeconds());
 case "IP" -> new Limit(s.getPasswordLoginIpMaxRequests(),s.getPasswordLoginIpWindowSeconds());
 case "EMAIL" -> new Limit(s.getPasswordLoginIdentifierMaxRequests(),s.getPasswordLoginIdentifierWindowSeconds());
 case "RSIP" -> new Limit(s.getRecoveryIpSendMaxRequests(),s.getRecoveryIpSendWindowSeconds());
 case "RSEM" -> new Limit(s.getRecoveryEmailMaxRequests(),s.getRecoveryEmailWindowSeconds());
 case "RVIP" -> new Limit(s.getRecoveryIpVerifyMaxRequests(),s.getRecoveryIpVerifyWindowSeconds());
 case "RRIP" -> new Limit(s.getPasswordResetIpMaxRequests(),s.getPasswordResetIpWindowSeconds());
 case "RCIP" -> new Limit(s.getPasswordChangeIpMaxRequests(),s.getPasswordChangeIpWindowSeconds());
 case "RCUS" -> new Limit(s.getPasswordChangeUserMaxRequests(),s.getPasswordChangeUserWindowSeconds());
 default -> throw new IllegalArgumentException("Unknown rate policy"); }; } catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Rate policy unavailable");} }
 public Captcha captcha(){try{var s=policies.current();return new Captcha(s.getCaptchaEnabled(),s.getCaptchaFreeAttempts(),s.getCaptchaWindowSeconds());}catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"CAPTCHA policy unavailable");}}
}
