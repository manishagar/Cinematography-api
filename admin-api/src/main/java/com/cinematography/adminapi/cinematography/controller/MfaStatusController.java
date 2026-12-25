package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.MfaStatusService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/security/mfa")
public class MfaStatusController {
 private final MfaStatusService service;
 @GetMapping("/status") public ResponseEntity<MfaStatusService.Status> status(@RequestHeader("Authorization") String bearer){
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.status(bearer));
 }
}
