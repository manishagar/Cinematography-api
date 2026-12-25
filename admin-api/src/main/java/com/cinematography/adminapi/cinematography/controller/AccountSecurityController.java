package com.cinematography.adminapi.cinematography.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import com.cinematography.adminapi.cinematography.service.AccountSecurityService;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/users/admin/security")
public class AccountSecurityController {
private final AdminServiceBundle adminServiceBundle;
 public record Update(Boolean otpLoginEnabled, Boolean loginNotifications,
 @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword) {
  @Override public String toString(){return "SecurityUpdate[redacted]";}
 }
 @GetMapping("/settings") public Object settings(@RequestHeader("Authorization") String token){return adminServiceBundle.accountSecurityService.settings(token);}
 @PutMapping("/settings") public ResponseEntity<?> update(@RequestHeader("Authorization") String token,@RequestBody Update body,HttpServletRequest request){
  adminServiceBundle.accountSecurityService.checkOrigin(request);
  var result=adminServiceBundle.accountSecurityService.update(token,body.otpLoginEnabled(),body.loginNotifications(),body.currentPassword());
  return ResponseEntity.status(result.status()).body(java.util.Map.of("message",result.message()));
 }
 @GetMapping("/history") public Object history(@RequestHeader("Authorization") String token){return adminServiceBundle.accountSecurityService.history(token);}
}
