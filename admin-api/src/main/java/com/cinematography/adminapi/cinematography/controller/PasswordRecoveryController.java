package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.PasswordRecoveryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin")
public class PasswordRecoveryController {
 private final PasswordRecoveryService service;
 public record Send(String email){}
 public record Verify(String challengeId,String otp){@Override public String toString(){return "Verify[redacted]";}}
 public record Reset(String challengeId,String resetToken,String password,String confirmPassword){@Override public String toString(){return "Reset[redacted]";}}
 public record Change(String username,String currentPassword,String password,String confirmPassword){@Override public String toString(){return "Change[redacted]";}}
 private ResponseEntity<?> response(PasswordRecoveryService.Result r){Map<String,Object> body=new LinkedHashMap<>();body.put("status",r.status()==200?"SUCCESS":"ERROR");body.put("messages",List.of(r.message()));if(r.challengeId()!=null)body.put("challengeId",r.challengeId());if(r.resetToken()!=null)body.put("resetToken",r.resetToken());if(r.otpLength()!=null)body.put("otpLength",r.otpLength());if(r.expiresInSeconds()!=null)body.put("expiresInSeconds",r.expiresInSeconds());if(r.resendAfterSeconds()!=null)body.put("resendAfterSeconds",r.resendAfterSeconds());return ResponseEntity.status(r.status()).header("Cache-Control","no-store").body(body);}
 @PostMapping({"/password/forgot/send","/password/forgot/resend"}) public ResponseEntity<?> send(@RequestBody Send b,HttpServletRequest req){return response(service.send(b.email(),req));}
 @PostMapping("/password/forgot/verify") public ResponseEntity<?> verify(@RequestBody Verify b,HttpServletRequest req){return response(service.verify(b.challengeId(),b.otp(),req));}
 @PostMapping("/password/forgot/reset") public ResponseEntity<?> reset(@RequestBody Reset b,HttpServletRequest req){return response(service.reset(b.challengeId(),b.resetToken(),b.password(),b.confirmPassword(),req));}
 @PutMapping("/user/changePassword") public ResponseEntity<?> change(@RequestHeader("Authorization") String bearer,@RequestBody Change b,HttpServletRequest req){return response(service.change(bearer,null,b.currentPassword(),b.password(),b.confirmPassword(),false,req));}
 @PutMapping("/user/changeExpiredPassword") public ResponseEntity<?> expired(@RequestBody Change b,HttpServletRequest req){return response(service.change(null,b.username(),b.currentPassword(),b.password(),b.confirmPassword(),true,req));}
}
