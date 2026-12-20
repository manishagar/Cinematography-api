package com.cinematography.adminapi.cinematography.controller;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.cinematography.adminapi.cinematography.dtos.SessionTokenDetails;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
public class SessionController {
    private final AdminServiceBundle adminServiceBundle;
 
 private void enabled(){if(!adminServiceBundle.sessions.enabled())throw new ResponseStatusException(HttpStatus.NOT_FOUND);}
 public record RefreshRequest(String sessionId) {}
 @PostMapping("/admin/users/admin/session/refresh")
 public ResponseEntity<SessionTokenDetails> refresh(@RequestBody RefreshRequest body,HttpServletRequest req,HttpServletResponse res){
  enabled();
  if(body==null||body.sessionId()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Session ID required");
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(adminServiceBundle.sessions.refresh(body.sessionId(),req,res));
 }
 @org.springframework.beans.factory.annotation.Value("${microservice.security.session.warning-before-expiry-minutes:2}")
 private long warningMinutes;
 public record SessionStatusResponse(String sessionId,long idleExpiresAt,long expiresAt,long serverTime,long warningBeforeExpirySeconds) {}
 private ResponseEntity<SessionStatusResponse> statusResponse(SessionTokenDetails d){
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new SessionStatusResponse(d.sessionId(),d.idleExpiresAt(),d.expiresAt(),System.currentTimeMillis(),Math.max(1,warningMinutes)*60));
 }
 @GetMapping("/admin/users/admin/session/status") public ResponseEntity<SessionStatusResponse> status(@RequestHeader("Authorization") String bearer){enabled();return statusResponse(adminServiceBundle.sessions.status(bearer,false));}
 @PostMapping("/admin/users/admin/session/continue") public ResponseEntity<SessionStatusResponse> keep(@RequestHeader("Authorization") String bearer,HttpServletRequest req){enabled();adminServiceBundle.sessions.checkOrigin(req);return statusResponse(adminServiceBundle.sessions.status(bearer,true));}
 @PostMapping("/internal/session/validate") public SessionTokenDetails validate(@RequestHeader("Authorization") String bearer,HttpServletRequest req){enabled();adminServiceBundle.sessions.checkInternal(req);return adminServiceBundle.sessions.status(bearer,false);}
 @PostMapping("/admin/users/admin/sessions/logout-all") public ResponseEntity<Void> logoutAll(@RequestHeader("Authorization") String bearer,HttpServletRequest req,HttpServletResponse res){enabled();adminServiceBundle.sessions.logoutAll(bearer,req,res);return ResponseEntity.noContent().build();}

 @GetMapping("/admin/users/admin/sessions/active")
 public ResponseEntity<java.util.Map<String,Object>> active(@RequestHeader("Authorization") String bearer){enabled();return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(adminServiceBundle.sessions.activeSessions(bearer));}
 @PostMapping("/admin/users/admin/sessions/{sessionId}/logout")
 public ResponseEntity<Void> logoutDevice(@RequestHeader("Authorization") String bearer,@PathVariable("sessionId") String sessionId,HttpServletRequest req){enabled();adminServiceBundle.sessions.logoutDevice(bearer,sessionId,req);return ResponseEntity.noContent().build();}

 @GetMapping("/admin/users/admin/sessions/force-logout/permission")
 public ResponseEntity<java.util.Map<String,Boolean>> forcePermission(@RequestHeader("Authorization") String bearer){enabled();return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(java.util.Map.of("allowed",adminServiceBundle.sessions.canForceLogout(bearer)));}
 public record ForceLogoutRequest(long userId,String sessionId){}
 @PostMapping("/admin/users/admin/sessions/force-logout")
 public ResponseEntity<java.util.Map<String,Integer>> forceLogout(@RequestHeader("Authorization") String bearer,@RequestBody ForceLogoutRequest body,HttpServletRequest req){enabled();return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(java.util.Map.of("revoked",adminServiceBundle.sessions.forceLogout(bearer,body.userId(),body.sessionId(),req)));}
}
