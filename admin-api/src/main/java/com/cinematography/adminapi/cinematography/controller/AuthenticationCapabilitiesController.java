package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.cinematography.adminapi.cinematography.service.*;
import com.cinematography.adminapi.cinematography.dtos.*;
import jakarta.servlet.http.HttpServletRequest;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/capabilities")
@Tag(name="Authentication capabilities")
public class AuthenticationCapabilitiesController {
 private final AuthenticationCapabilitiesService policy;
 @GetMapping @Operation(summary="Public supported login capabilities, not account eligibility")
 public ResponseEntity<AuthenticationCapabilitiesDetails> capabilities(){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(policy.capabilities());}
}
