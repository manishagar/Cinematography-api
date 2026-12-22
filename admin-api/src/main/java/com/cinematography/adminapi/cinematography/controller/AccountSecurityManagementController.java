package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import lombok.RequiredArgsConstructor; import jakarta.servlet.http.HttpServletRequest; import com.cinematography.adminapi.cinematography.service.AccountLockService;
@RestController @RequiredArgsConstructor @RequestMapping("/admin/users/admin/authentication/accounts")
public class AccountSecurityManagementController {
 private final AccountLockService service;
 public record Change(String action,String reason,String currentPassword){@Override public String toString(){return "Change[redacted]";}}
 @GetMapping public ResponseEntity<?> list(@RequestHeader("Authorization") String bearer){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(bearer));}
 @PostMapping("/{id}") public ResponseEntity<Void> change(@RequestHeader("Authorization") String bearer,@PathVariable long id,@RequestBody Change body,HttpServletRequest request){service.change(bearer,id,body.action(),body.reason(),body.currentPassword(),request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();}
}
