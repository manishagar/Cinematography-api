package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import lombok.RequiredArgsConstructor; import jakarta.servlet.http.HttpServletRequest; import com.cinematography.adminapi.cinematography.service.TrustedDeviceService;
@RestController @RequiredArgsConstructor @RequestMapping("/admin/users/admin/authentication/trusted-devices")
public class TrustedDeviceController {private final TrustedDeviceService service;
@GetMapping("/readiness") public ResponseEntity<?> readiness(@RequestHeader("Authorization") String bearer){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.readiness(bearer));}
@GetMapping public ResponseEntity<?> list(@RequestHeader("Authorization") String bearer){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(bearer));}
@PostMapping("/{id}/revoke") public ResponseEntity<Void> revoke(@RequestHeader("Authorization") String bearer,@PathVariable long id,HttpServletRequest request){service.revoke(bearer,id,request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();} @PostMapping("/revoke-all") public ResponseEntity<Void> revokeAll(@RequestHeader("Authorization") String bearer,HttpServletRequest request){service.revokeAll(bearer,request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();}
 public record Enroll(String name,String currentPassword){@Override public String toString(){return "Enroll[redacted]";}}
 public record Validate(String token){@Override public String toString(){return "Validate[redacted]";}}
 @PostMapping("/enroll") public ResponseEntity<?> enroll(@RequestHeader("Authorization") String bearer,@RequestBody Enroll body,HttpServletRequest request){try{return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.enroll(bearer,body.name(),body.currentPassword(),request));}catch(TrustedDeviceService.ReauthDenied e){return ResponseEntity.status(403).cacheControl(CacheControl.noStore()).build();}}
 @PostMapping("/validate") public ResponseEntity<?> validate(@RequestHeader("Authorization") String bearer,@RequestBody Validate body,HttpServletRequest request){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(java.util.Map.of("trusted",service.validate(bearer,body.token(),request)));}
}
