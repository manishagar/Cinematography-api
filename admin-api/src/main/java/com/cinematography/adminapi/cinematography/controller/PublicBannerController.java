package com.cinematography.adminapi.cinematography.controller;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinematography.adminapi.cinematography.dtos.BannerDetails;
import com.cinematography.core.dto.ApiResponse;

import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/public/banners")
@RequiredArgsConstructor
public class PublicBannerController {

    private final AdminServiceBundle adminServiceBundle;

    @Observed
    @GetMapping(value = "/latest-news", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<List<BannerDetails>>> getLatestNews() {
        try {
            List<BannerDetails> details = adminServiceBundle.bannerDetailsService.getLatestNews();
            return ResponseEntity.ok(ApiResponse.success(details,
                    List.of(details.isEmpty() ? "No data found." : "Latest news retrieved successfully."), HttpStatus.OK));
        } catch (Exception ex) {
            log.error("Latest news retrieval failed", ex);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(List.of("Unable to load latest news"), HttpStatus.INTERNAL_SERVER_ERROR));
        }
    }

    @Observed
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> viewImage(@PathVariable("id") Long id) {
        try {
            return adminServiceBundle.bannerDetailsService.viewImage(id, true);
        } catch (NoSuchElementException ex) {
            return ResponseEntity.notFound().build();
        }
    }

}
