package com.cinematography.adminapi.cinematography.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.cinematography.adminapi.cinematography.dtos.BannerDetails;
import com.cinematography.adminapi.cinematography.entities.BannerValue;
import com.cinematography.core.constants.CommonResponseCodes;
import com.cinematography.core.dto.ApiResponse;

import io.micrometer.observation.annotation.Observed;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/admin/users/admin")
@RequiredArgsConstructor
public class BannerDetailsContoller {

    private final AdminServiceBundle adminServiceBundle;
    private final AdminValidatorBundle adminValidatorBundle;

    @Observed
    @Tag(name = "banner", description = "Operations about banner")
    @PostMapping(value = "/banner/add", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<BannerDetails>> addBannerDetails(@RequestBody BannerDetails details) {
        return saveBannerDetails(null, details, null);
    }

    @Observed
    @Tag(name = "banner", description = "Operations about banner")
    @PostMapping(value = "/banner/add", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<BannerDetails>> uploadBannerDetails(
            @RequestPart("bannerDetails") BannerDetails details,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return saveBannerDetails(null, details, file);
    }

    @Observed
    @Tag(name = "banner", description = "Operations about banner")
    @PutMapping(value = "/banners/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<BannerDetails>> updateBanner(@PathVariable("id") Long id,
            @RequestBody BannerDetails details) {
        return saveBannerDetails(id, details, null);
    }

    @Observed
    @Tag(name = "banner", description = "Operations about banner")
    @PutMapping(value = "/banners/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<BannerDetails>> updateBannerImage(@PathVariable("id") Long id,
            @RequestPart("bannerDetails") BannerDetails details,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return saveBannerDetails(id, details, file);
    }

    private ResponseEntity<ApiResponse<BannerDetails>> saveBannerDetails(Long id, BannerDetails details,
            MultipartFile file) {
        ApiResponse<BannerDetails> apiRes = new ApiResponse<>();
        List<String> messages = new ArrayList<>();
        details.setBannerId(id == null ? null : String.valueOf(id));
        Errors errors = new BeanPropertyBindingResult(details, "bannerDetails");
        try {
        adminValidatorBundle.bannerDetailsValidator.validate(details, file, id != null, errors);
        String auditField = id == null ? "createdBy" : "modifiedBy";
        if (!StringUtils.hasText(id == null ? details.getCreatedBy() : details.getModifiedBy())) {
            errors.rejectValue(auditField, "username.required", "Username is required");
        }
        if (errors.hasErrors()) {
            messages.addAll(errors.getAllErrors().stream().map(error -> error instanceof FieldError fieldError
                    ? fieldError.getField() + ": " + fieldError.getDefaultMessage()
                    : error.getDefaultMessage()).distinct().toList());
            apiRes.setMessages(messages);
            apiRes.setStatus(CommonResponseCodes.ERROR);
            apiRes.setStatusCode(CommonResponseCodes.ERROR_CODE);
            return new ResponseEntity<>(ApiResponse.error(messages, HttpStatus.BAD_REQUEST), HttpStatus.BAD_REQUEST);
        }
            BannerValue value = BannerValue.builder().bannerType(details.getBannerType()).title(details.getTitle())
                    .subtitle(details.getSubtitle()).altText(details.getAltText())
                    .backgroundColor(details.getBackgroundColor()).textColor(details.getTextColor())
                    .active(details.getActive()).startsAt(parseBannerDate(details.getStartsAt()))
                    .endsAt(parseBannerDate(details.getEndsAt())).build();
            if (id == null) {
                value.setBannerId(null);
                value.setCreatedBy(details.getCreatedBy());
                BannerValue saved = adminServiceBundle.bannerDetailsService.registerBanner(value, file);
                apiRes.setData(adminServiceBundle.bannerDetailsService.convertToBannerDetails(saved));
                messages.add("Banner saved successfully.");
            } else {
                value.setModifiedBy(details.getModifiedBy());
                apiRes.setData(adminServiceBundle.bannerDetailsService.updateBanner(id, value, file));
                messages.add("Banner updated successfully.");
            }
            apiRes.setStatus(CommonResponseCodes.SUCCESS);
            HttpStatus status = id == null ? HttpStatus.CREATED : HttpStatus.OK;
            return new ResponseEntity<>(ApiResponse.success(apiRes.getData(), messages, status), status);
        } catch (NoSuchElementException ex) {
            return new ResponseEntity<>(ApiResponse.error(List.of(ex.getMessage()), HttpStatus.NOT_FOUND),
                    HttpStatus.NOT_FOUND);
        } catch (java.time.format.DateTimeParseException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(List.of("Invalid banner date format"), HttpStatus.BAD_REQUEST));
        } catch (IllegalArgumentException ex) {
            return new ResponseEntity<>(ApiResponse.error(List.of(ex.getMessage()), HttpStatus.BAD_REQUEST),
                    HttpStatus.BAD_REQUEST);
        } catch (Exception ex) {
            log.error("AdminController saveBannerDetails error", ex);
            return new ResponseEntity<>(
                    ApiResponse.error(List.of(CommonResponseCodes.ERROR_MSG), HttpStatus.INTERNAL_SERVER_ERROR),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Observed
    @GetMapping("/banners/{id}/image")
    public ResponseEntity<Resource> viewBannerImage(@PathVariable("id") Long id) {
        try {
            return adminServiceBundle.bannerDetailsService.viewImage(id, false);
        } catch (NoSuchElementException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private java.time.LocalDateTime parseBannerDate(String value) {
        return StringUtils.hasText(value)
                ? java.time.OffsetDateTime.parse(value).withOffsetSameInstant(CommonResponseCodes.INDIA_ZONE_ID.getRules().getOffset(java.time.Instant.now()))
                        .toLocalDateTime()
                : null;
    }

    @Observed
    @GetMapping(value = "/banners", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<List<BannerDetails>>> getBannerDetails(
            @RequestParam(name = "bannerType", defaultValue = "TEXT") String bannerType) {
        try {
            return ResponseEntity
                    .ok(ApiResponse.success(adminServiceBundle.bannerDetailsService.getBannerDetails(bannerType),
                            List.of("Banner details retrieved successfully."), HttpStatus.OK));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(List.of(ex.getMessage()), HttpStatus.BAD_REQUEST));
        } catch (Exception ex) {
            log.error("Banner listing failed", ex);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(List.of(CommonResponseCodes.ERROR_MSG), HttpStatus.INTERNAL_SERVER_ERROR));
        }
    }

    @Observed
    @DeleteMapping(value = "/banners/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<BannerDetails>> deactivateBanner(
            @PathVariable("id") Long id, @RequestParam("modifiedBy") String modifiedBy) {
        try {
            return ResponseEntity.ok(ApiResponse.success(
                    adminServiceBundle.bannerDetailsService.deactivateBanner(id, modifiedBy),
                    List.of("Banner deactivated successfully."), HttpStatus.OK));
        } catch (NoSuchElementException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(List.of(ex.getMessage()), HttpStatus.NOT_FOUND));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(List.of(ex.getMessage()), HttpStatus.BAD_REQUEST));
        } catch (Exception ex) {
            log.error("Banner deactivation failed", ex);
            return ResponseEntity.internalServerError().body(ApiResponse.error(List.of(CommonResponseCodes.ERROR_MSG), HttpStatus.INTERNAL_SERVER_ERROR));
        }
    }
}
