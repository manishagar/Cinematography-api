package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsAccessService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import java.util.*;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/mfa-enforcement-readiness")
public class MfaEnforcementReadinessController {
 private final JdbcTemplate db;
 @org.springframework.beans.factory.annotation.Value("${app.mfa.enforcement-editing-enabled:false}") private boolean enforcementEditingEnabled;
 private final AuthenticationSettingsAccessService access;
 @GetMapping @Transactional(readOnly=true)
 public ResponseEntity<Map<String,Object>> readiness(@RequestHeader("Authorization") String bearer) {
  access.read(bearer);
  var total=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.users WHERE role_id=1 AND status='ACTIVE'",Long.class);
  var missing=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.users u WHERE u.role_id=1 AND u.status='ACTIVE' AND NOT EXISTS (SELECT 1 FROM dbo.user_mfa m WHERE m.user_id=u.user_id AND m.enabled=1)",Long.class);
  var unlocked=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.users WHERE role_id=1 AND status='ACTIVE' AND admin_locked=0",Long.class);
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("readyForEnforcement",false,"blocker", "MFA login and emergency recovery verification required", "unlockedAdministrators",unlocked,"administratorPresent",total>0,"activeAdministrators",total,"missingEnrollment",missing,"enrollmentPrerequisiteMet",unlocked>0 && missing==0,"enrolledAdministrators",total-missing,"enforcementEditingEnabled",enforcementEditingEnabled));
 }
}
