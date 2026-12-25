package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.EmailAccountService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/admin/users/admin/email")
public class EmailAccountController {
 private final EmailAccountService service;
 public record Send(String email,String currentPassword){public String toString(){return "Send[redacted]";}}
 public record Confirm(String challengeId,String otp,String currentPassword){public String toString(){return "Confirm[redacted]";}}
 private ResponseEntity<?> response(EmailAccountService.Result r){return ResponseEntity.status(r.status()).header("Cache-Control","no-store").body(r);}
 @GetMapping("/status") public ResponseEntity<?> status(@RequestHeader("Authorization") String b){return ResponseEntity.ok().header("Cache-Control","no-store").body(service.status(b));}
 @PostMapping({"/verify/send","/verify/resend"}) public ResponseEntity<?> send(@RequestHeader("Authorization") String b,@RequestBody Send s,HttpServletRequest r){return response(service.send(b,null,s.currentPassword(),false,r));}
 @PostMapping({"/change/request","/change/resend"}) public ResponseEntity<?> change(@RequestHeader("Authorization") String b,@RequestBody Send s,HttpServletRequest r){return response(service.send(b,s.email(),s.currentPassword(),true,r));}
 @PostMapping("/verify/confirm") public ResponseEntity<?> verify(@RequestHeader("Authorization") String b,@RequestBody Confirm s,HttpServletRequest r){return response(service.confirm(b,s.challengeId(),s.otp(),s.currentPassword(),false,r));}
 @PostMapping("/change/confirm") public ResponseEntity<?> confirm(@RequestHeader("Authorization") String b,@RequestBody Confirm s,HttpServletRequest r){return response(service.confirm(b,s.challengeId(),s.otp(),s.currentPassword(),true,r));}
 @PostMapping("/change/cancel") public ResponseEntity<?> cancel(@RequestHeader("Authorization") String b,HttpServletRequest r){return response(service.cancel(b,r));}
}
