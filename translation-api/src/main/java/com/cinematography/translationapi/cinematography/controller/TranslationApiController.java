package com.cinematography.translationapi.cinematography.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.cinematography.core.dto.ApiResponse;
import com.cinematography.translationapi.cinematography.dtos.BatchTranslationRequest;
import com.cinematography.translationapi.cinematography.dtos.TranslationRequest;
import com.cinematography.translationapi.cinematography.dtos.TranslationResponse;
import com.cinematography.translationapi.cinematography.service.TranslationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/translation")
@RequiredArgsConstructor
public class TranslationApiController{

       private final TranslationService
            translationService;

    /*
     * API 1:
     * Single translation without user role.
     */
    @PostMapping(
        value = "/public/translate",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiResponse<TranslationResponse>>
            translatePublic(

        @Valid
        @RequestBody TranslationRequest request

    ) {

        log.info(
            "TranslationController translatePublic invoked"
        );

        TranslationResponse response =
            translationService.translate(request);

        return ResponseEntity.ok(

            ApiResponse.success(
                response,
                List.of(getTranslationMessage(response)),
                HttpStatus.OK
            )
        );
    }

    /*
     * API 2:
     * Single translation with user role.
     */
    @PostMapping(
        value = "/secure/translate",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize(
        "hasAnyRole('ADMIN','CUSTOMER','SUPER_ADMIN')"
    )
    public ResponseEntity<ApiResponse<TranslationResponse>>
            translateSecure(

        @Valid
        @RequestBody TranslationRequest request

    ) {

        log.info(
            "TranslationController translateSecure invoked"
        );

        TranslationResponse response =
            translationService.translate(request);

        return ResponseEntity.ok(

            ApiResponse.success(
                response,
                List.of(getTranslationMessage(response)),
                HttpStatus.OK
            )
        );
    }

    /*
     * API 3:
     * Multiple translations without user role.
     */
    @PostMapping(
        value = "/public/batch",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<
        ApiResponse<List<TranslationResponse>>>
            translatePublicBatch(

        @Valid
        @RequestBody BatchTranslationRequest request

    ) {

        log.info(
            "TranslationController translatePublicBatch invoked"
        );

        List<TranslationResponse> response =
            translationService.translateBatch(request);

        return ResponseEntity.ok(

            ApiResponse.success(
                response,
                List.of(getBatchMessage(response)),
                HttpStatus.OK
            )
        );
    }

    /*
     * API 4:
     * Multiple translations with user role.
     */
    @PostMapping(
        value = "/secure/batch",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize(
        "hasAnyRole('ADMIN','CUSTOMER','SUPER_ADMIN')"
    )
    public ResponseEntity<
        ApiResponse<List<TranslationResponse>>>
            translateSecureBatch(

        @Valid
        @RequestBody BatchTranslationRequest request

    ) {

        log.info(
            "TranslationController translateSecureBatch invoked"
        );

        List<TranslationResponse> response =
            translationService.translateBatch(request);

        return ResponseEntity.ok(

            ApiResponse.success(
                response,
                List.of(getBatchMessage(response)),
                HttpStatus.OK
            )
        );
    }

    /*
     * API 5:
     * Get supported languages.
     */
    @GetMapping(
        value = "/languages",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<
        ApiResponse<List<Map<String, String>>>>
            getLanguages() {

        return ResponseEntity.ok(

            ApiResponse.success(
                translationService.getLanguages(),
                List.of("Languages retrieved successfully"),
                HttpStatus.OK
            )
        );
    }

    private String getTranslationMessage(
            TranslationResponse response) {

        return "FALLBACK".equals(
                    response.getTranslationSource()
               )

            ? "Translation unavailable. Original text returned."

            : "Translation retrieved successfully";
    }

    private String getBatchMessage(
            List<TranslationResponse> responses) {

        boolean fallback = responses.stream()

            .anyMatch(response ->
                "FALLBACK".equals(
                    response.getTranslationSource()
                )
            );

        return fallback

            ? "Some translations are unavailable. Original text returned."

            : "Translations retrieved successfully";
    }

}
