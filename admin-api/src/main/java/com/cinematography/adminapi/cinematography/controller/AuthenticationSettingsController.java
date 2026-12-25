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
@RequestMapping("/admin/users/admin/authentication/settings")
@Tag(name="Authentication settings")
public class AuthenticationSettingsController {
 private final AuthenticationSettingsService service;
 @GetMapping @Operation(summary="Current configuration")
 public ResponseEntity<AuthenticationSettingsDetails> current(@RequestHeader(value="Authorization",required=false) String bearer){return ok(service.current(bearer));}
 @GetMapping("/editability") public ResponseEntity<java.util.Map<String,Boolean>> editability(@RequestHeader(value="Authorization",required=false) String bearer){return ok(service.editability(bearer));}
 @GetMapping("/defaults") @Operation(summary="Initial configuration snapshot")
 public ResponseEntity<AuthenticationSettingsHistoryDetails> defaults(@RequestHeader(value="Authorization",required=false) String bearer){return ok(service.defaults(bearer));}
 @PutMapping @Operation(summary="Update configuration with password reauthentication")
 public ResponseEntity<AuthenticationSettingsDetails> update(@RequestHeader(value="Authorization",required=false) String bearer,@RequestBody AuthenticationSettingsWriteRequest body,HttpServletRequest request){return ok(service.update(bearer,body.getCurrentPassword(),request,body.getSettings()));}
 @PostMapping("/preview") @Operation(summary="Preview configuration impact without saving")
 public ResponseEntity<AuthenticationPolicyImpactDetails> preview(@RequestHeader(value="Authorization",required=false) String bearer,@RequestBody AuthenticationSettingsUpdateDetails body){return ok(service.preview(bearer,body));}
 @PostMapping("/restore") @Operation(summary="Restore an earlier configuration as a new version")
 public ResponseEntity<AuthenticationSettingsDetails> restore(@RequestHeader(value="Authorization",required=false) String bearer,@RequestBody AuthenticationSettingsRestoreRequest body,HttpServletRequest request){return ok(service.restore(bearer,body.getCurrentPassword(),request,body.getRestore()));}
 static <T> ResponseEntity<T> ok(T body){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);}
}
