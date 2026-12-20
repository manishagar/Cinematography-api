package com.cinematography.adminapi.cinematography.controller;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/sessions")
public class SessionPolicyController {
    private final AdminServiceBundle adminServiceBundle;

 @GetMapping("/policy") public Map<String,Object> policy(@RequestHeader("Authorization") String bearer){return adminServiceBundle.sessions.policy(bearer);}
 @GetMapping("/audit") public List<Map<String,Object>> audit(@RequestHeader("Authorization") String bearer){return adminServiceBundle.sessions.ownAudit(bearer);}
}
