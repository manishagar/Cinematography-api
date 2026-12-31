package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import com.cinematography.adminapi.cinematography.service.EmergencySessionRevocationService;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/emergency-sessions")
public class EmergencySessionRevocationController {
 private final EmergencySessionRevocationService service;
 public record Request(long userId,String currentPassword,String reason){@Override public String toString(){return "EmergencyRequest[redacted]";}}
 public record Count(long affectedSessions){}
 @GetMapping("/preview") public ResponseEntity<Count> preview(@RequestHeader("Authorization") String bearer,@RequestParam(name = "userId") long userId){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Count(service.preview(bearer,userId)));}
 @PostMapping public ResponseEntity<Count> revoke(@RequestHeader("Authorization") String bearer,@RequestBody Request body,HttpServletRequest request){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Count(service.revoke(bearer,body.userId(),body.currentPassword(),body.reason(),request)));}
}
