package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.MfaEnrollmentService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/security/mfa/enrollment")
public class MfaEnrollmentController {
 private final MfaEnrollmentService service;
 public record Input(String currentPassword,String code){@Override public String toString(){return "Input[redacted]";}}
 private ResponseEntity<MfaEnrollmentService.Result> response(MfaEnrollmentService.Result r){return ResponseEntity.status(r.status()).cacheControl(CacheControl.noStore()).body(r);}
 @PostMapping("/start") public ResponseEntity<MfaEnrollmentService.Result> start(@RequestHeader("Authorization") String bearer,@RequestBody Input body,HttpServletRequest req){return response(service.start(bearer,body.currentPassword(),req));}
 @PostMapping("/verify") public ResponseEntity<MfaEnrollmentService.Result> verify(@RequestHeader("Authorization") String bearer,@RequestBody Input body,HttpServletRequest req){return response(service.verify(bearer,body.code(),req));}
 @PostMapping("/replacement/start") public ResponseEntity<MfaEnrollmentService.Result> startReplacement(@RequestHeader("Authorization") String bearer,@RequestBody Input body,HttpServletRequest req){return response(service.startReplacement(bearer,body.currentPassword(),body.code(),req));}
 @PostMapping("/replacement/verify") public ResponseEntity<MfaEnrollmentService.Result> verifyReplacement(@RequestHeader("Authorization") String bearer,@RequestBody Input body,HttpServletRequest req){return response(service.verifyReplacement(bearer,body.code(),req));}
 @PostMapping("/cancel") public ResponseEntity<MfaEnrollmentService.Result> cancel(@RequestHeader("Authorization") String bearer,HttpServletRequest req){return response(service.cancel(bearer,req));}
 @PostMapping("/disable") public ResponseEntity<MfaEnrollmentService.Result> disable(@RequestHeader("Authorization") String bearer,@RequestBody Input body,HttpServletRequest req){return response(service.disable(bearer,body.currentPassword(),body.code(),req));}
}
