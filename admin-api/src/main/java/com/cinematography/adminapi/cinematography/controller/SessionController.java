package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import com.cinematography.adminapi.cinematography.service.SessionAuthenticationService;
import com.cinematography.adminapi.cinematography.dtos.SessionTokenDetails;
@RestController @RequiredArgsConstructor
public class SessionController {
 private final SessionAuthenticationService sessions;
 private void enabled(){if(!sessions.enabled())throw new ResponseStatusException(HttpStatus.NOT_FOUND);}
 @PostMapping("/admin/users/admin/session/refresh") public ResponseEntity<SessionTokenDetails> refresh(HttpServletRequest req,HttpServletResponse res){enabled();return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sessions.refresh(req,res));}
 @GetMapping("/admin/users/admin/session/status") public SessionTokenDetails status(@RequestHeader("Authorization") String bearer){enabled();return sessions.status(bearer,false);}
 @PostMapping("/admin/users/admin/session/continue") public SessionTokenDetails keep(@RequestHeader("Authorization") String bearer){enabled();return sessions.status(bearer,true);}
 @PostMapping("/internal/session/validate") public SessionTokenDetails validate(@RequestHeader("Authorization") String bearer,HttpServletRequest req){enabled();sessions.checkInternal(req);return sessions.status(bearer,false);}
 @PostMapping("/admin/users/admin/sessions/logout-all") public ResponseEntity<Void> logoutAll(@RequestHeader("Authorization") String bearer,HttpServletRequest req,HttpServletResponse res){enabled();sessions.logoutAll(bearer,req,res);return ResponseEntity.noContent().build();}

 @GetMapping("/admin/users/admin/sessions/active")
 public ResponseEntity<java.util.Map<String,Object>> active(@RequestHeader("Authorization") String bearer){enabled();return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(sessions.activeSessions(bearer));}
 @PostMapping("/admin/users/admin/sessions/{sessionId}/logout")
 public ResponseEntity<Void> logoutDevice(@RequestHeader("Authorization") String bearer,@PathVariable("sessionId") String sessionId,HttpServletRequest req){enabled();sessions.logoutDevice(bearer,sessionId,req);return ResponseEntity.noContent().build();}
}
