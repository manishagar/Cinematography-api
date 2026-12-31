package com.cinematography.adminapi.cinematography.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinematography.adminapi.cinematography.dtos.AuthenticationPolicyImpactDetails;
import com.cinematography.adminapi.cinematography.dtos.AuthenticationSettingsHistoryDetails;
import com.cinematography.adminapi.cinematography.dtos.AuthenticationSettingsRestoreDetails;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/settings/history")
@Tag(name = "Authentication settings history")
public class AuthenticationSettingsHistoryController {
    private final AuthenticationSettingsService service;

    public record HistoryPage(java.util.List<AuthenticationSettingsHistoryDetails> items, int page, int size,
            long totalElements, int totalPages) {
    }

    @GetMapping
    @Operation(summary = "History, newest version first")
    public ResponseEntity<HistoryPage> history(@RequestHeader(value = "Authorization", required = false) String bearer,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        var p = service.history(bearer, page, size);
        return AuthenticationSettingsController.ok(
                new HistoryPage(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages()));
    }

    @PostMapping("/restore-preview")
    public ResponseEntity<AuthenticationPolicyImpactDetails> restorePreview(
            @RequestHeader("Authorization") String bearer, @RequestBody AuthenticationSettingsRestoreDetails body) {
        return AuthenticationSettingsController.ok(service.restorePreview(bearer, body));
    }

    @GetMapping("/{version}")
    @Operation(summary = "Retrieve a history version")
    public ResponseEntity<AuthenticationSettingsHistoryDetails> version(
            @RequestHeader(value = "Authorization", required = false) String bearer,
            @PathVariable(name = "version") long version) {
        return AuthenticationSettingsController.ok(service.historyVersion(bearer, version));
    }
}
