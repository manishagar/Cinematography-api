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
@RequestMapping("/admin/users/admin/authentication/settings/history")
@Tag(name="Authentication settings history")
public class AuthenticationSettingsHistoryController {
 private final AuthenticationSettingsService service;
 public record HistoryPage(java.util.List<AuthenticationSettingsHistoryDetails> items,int page,int size,long totalElements,int totalPages){}
 @GetMapping @Operation(summary="History, newest version first")
 public ResponseEntity<HistoryPage> history(@RequestHeader(value="Authorization",required=false) String bearer,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){var p=service.history(bearer,page,size);return AuthenticationSettingsController.ok(new HistoryPage(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages()));}
 @PostMapping("/restore-preview") public ResponseEntity<AuthenticationPolicyImpactDetails> restorePreview(@RequestHeader("Authorization") String bearer,@RequestBody AuthenticationSettingsRestoreDetails body){return AuthenticationSettingsController.ok(service.restorePreview(bearer,body));}
 @GetMapping("/{version}") @Operation(summary="Retrieve a history version")
 public ResponseEntity<AuthenticationSettingsHistoryDetails> version(@RequestHeader(value="Authorization",required=false) String bearer,@PathVariable long version){return AuthenticationSettingsController.ok(service.historyVersion(bearer,version));}
}
