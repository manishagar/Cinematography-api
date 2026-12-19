package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.SessionAuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/sessions")
public class SessionPolicyController {
 private final SessionAuthenticationService sessions;
 @GetMapping("/policy") public Map<String,Object> policy(@RequestHeader("Authorization") String bearer){return sessions.policy(bearer);}
 @GetMapping("/audit") public List<Map<String,Object>> audit(@RequestHeader("Authorization") String bearer){return sessions.ownAudit(bearer);}
}
