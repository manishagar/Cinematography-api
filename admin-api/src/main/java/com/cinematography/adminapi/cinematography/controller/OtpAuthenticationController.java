
package com.cinematography.adminapi.cinematography.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.http.CacheControl;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cinematography.adminapi.cinematography.dtos.OtpLoginResponseDetails;
import com.cinematography.adminapi.cinematography.dtos.OtpResponseDetails;
import com.cinematography.adminapi.cinematography.dtos.ResendOtpDetails;
import com.cinematography.adminapi.cinematography.dtos.SendOtpDetails;
import com.cinematography.adminapi.cinematography.dtos.VerifyOtpDetails;
import com.cinematography.adminapi.cinematography.service.SessionAuthenticationService;
import com.cinematography.adminapi.exception.OtpAuthenticationException;
import com.cinematography.core.dto.ApiResponse;

import io.micrometer.observation.annotation.Observed;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.servlet.http.HttpServletRequest;

import com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver;
import com.cinematography.adminapi.cinematography.config.OtpProperties;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/admin/users/admin")
public class OtpAuthenticationController {

    private final AdminServiceBundle adminServiceBundle;


    private final AdminValidatorBundle adminValidatorBundle;

    private final TrustedClientIpResolver trustedClientIpResolver;

    private final OtpProperties otpProperties;

    /**
     * Generate and send OTP.
     */
    @Observed
    @Tag(name = "OTP Authentication", description = "Operations for OTP-based authentication")
    @PostMapping(value = "/otp/send", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<OtpResponseDetails>> sendOtp(
            @RequestBody SendOtpDetails sendOtpDetails, HttpServletRequest request) {

        log.info("OTP send request received");

        Errors errors = new BeanPropertyBindingResult(
                sendOtpDetails,
                "sendOtpDetails");

        adminValidatorBundle.sendOtpValidator.validate(
                sendOtpDetails,
                errors);

        if (errors.hasErrors()) {

            return buildValidationErrorResponse(errors);
        }
        try {

            validateIpRateLimit(request, false);

            OtpResponseDetails response = adminServiceBundle.otpAuthenticationService
                    .sendOtp(sendOtpDetails);

            List<String> messages = List.of(
                    "If your account is eligible, "
                            + "an OTP will be sent.");

            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.success(
                            response,
                            messages,
                            HttpStatus.OK));

        } catch (OtpAuthenticationException ex) {

            return buildOtpErrorResponse(ex);

        } catch (Exception ex) {

            log.error("Unable to process OTP send request");

            return buildInternalErrorResponse();
        }
    }

    /**
     * Verify OTP and generate JWT token.
     */
    @Observed
    @Tag(name = "OTP Authentication", description = "Operations for OTP-based authentication")
    @PostMapping(value = "/otp/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<OtpLoginResponseDetails>> verifyOtp(
            @RequestBody VerifyOtpDetails verifyOtpDetails, HttpServletRequest request, jakarta.servlet.http.HttpServletResponse servletResponse) {

        log.info("OTP verification request received");

        Errors errors = new BeanPropertyBindingResult(
                verifyOtpDetails,
                "verifyOtpDetails");

        adminValidatorBundle.verifyOtpValidator.validate(
                verifyOtpDetails,
                errors);

        if (errors.hasErrors()) {

            return buildValidationErrorResponse(errors);
        }

        try {

            adminServiceBundle.sessions.checkOrigin(request);
            validateIpRateLimit(request, true);

            boolean mfaStep = verifyOtpDetails.getChallengeId().matches("[A-Za-z0-9_-]{43}");
            OtpLoginResponseDetails response = mfaStep
                    ? adminServiceBundle.otpAuthenticationService.finishMfa(verifyOtpDetails, request, servletResponse)
                    : adminServiceBundle.otpAuthenticationService.verifyOtp(
                            verifyOtpDetails,
                            trustedClientIpResolver.resolveClientIp(request));

            if (response.getMfaChallengeId() != null) {
                return ResponseEntity.status(HttpStatus.ACCEPTED).cacheControl(CacheControl.noStore())
                    .body(ApiResponse.success(response, List.of("Authenticator code required"), HttpStatus.ACCEPTED));
            }
            if (!mfaStep) response.setToken(adminServiceBundle.sessions.start(response.getToken(),"EMAIL_OTP",request,servletResponse));
            List<String> messages = List.of(
                    "Login successful.");

            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.success(
                            response,
                            messages,
                            HttpStatus.OK));

        } catch (OtpAuthenticationException ex) {

            return buildOtpErrorResponse(ex);

        } catch (ResponseStatusException ex) {

            HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
            if (status == null) return buildInternalErrorResponse();
            String message = switch (status) {
                case CONFLICT -> "Session limit reached. Request a new OTP after signing out of another device.";
                case FORBIDDEN -> "Login is not permitted.";
                case UNAUTHORIZED -> "Authentication failed.";
                case SERVICE_UNAVAILABLE -> "Authentication is unavailable.";
                default -> "Unable to complete login.";
            };
            return ResponseEntity.status(status)
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.error(List.of(message), status));

        } catch (Exception ex) {

            log.error("Unable to process OTP verification request");

            return buildInternalErrorResponse();
        }
    }

    /**
     * Resend OTP using the previous challenge ID.
     */
    @Observed
    @Tag(name = "OTP Authentication", description = "Operations for OTP-based authentication")
    @PostMapping(value = "/otp/resend", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<OtpResponseDetails>> resendOtp(
            @RequestBody ResendOtpDetails resendOtpDetails, HttpServletRequest request) {

        log.info("OTP resend request received");

        Errors errors = new BeanPropertyBindingResult(
                resendOtpDetails,
                "resendOtpDetails");

        adminValidatorBundle.resendOtpValidator.validate(
                resendOtpDetails,
                errors);

        if (errors.hasErrors()) {

            return buildValidationErrorResponse(errors);
        }
        try {

            validateIpRateLimit(request, false);

            OtpResponseDetails response = adminServiceBundle.otpAuthenticationService
                    .resendOtp(resendOtpDetails);

            List<String> messages = List.of(
                    "If your request is eligible, "
                            + "a new OTP will be sent.");

            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(ApiResponse.success(
                            response,
                            messages,
                            HttpStatus.OK));

        } catch (OtpAuthenticationException ex) {

            return buildOtpErrorResponse(ex);

        } catch (Exception ex) {

            log.error("Unable to process OTP resend request");

            return buildInternalErrorResponse();
        }
    }

    /**
     * Prepare field-level validation errors.
     */
    private <T> ResponseEntity<ApiResponse<T>> buildValidationErrorResponse(Errors errors) {

        List<String> messages = errors.getAllErrors()
                .stream()
                .map(error -> {

                    String message = Objects.requireNonNullElse(
                            error.getDefaultMessage(),
                            "Invalid value.");

                    if (error instanceof FieldError fieldError) {

                        return fieldError.getField()
                                + ": "
                                + message;
                    }

                    return message;
                })
                .distinct()
                .toList();

        return ResponseEntity.badRequest()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(
                        messages,
                        HttpStatus.BAD_REQUEST));
    }

    /**
     * Handle known OTP authentication exceptions.
     */
    private <T> ResponseEntity<ApiResponse<T>> buildOtpErrorResponse(
            OtpAuthenticationException exception) {

        HttpStatus status;
        String message;

        switch (exception.getStatusCode()) {

            case 400 -> {

                status = HttpStatus.BAD_REQUEST;

                message = "Invalid OTP request.";
            }

            case 401 -> {

                status = HttpStatus.UNAUTHORIZED;

                message = "Invalid or expired OTP. Please try again.";
            }

            case 428 -> {
                status = HttpStatus.PRECONDITION_REQUIRED;
                message = "CAPTCHA_REQUIRED";
            }

            case 429 -> {

                status = HttpStatus.TOO_MANY_REQUESTS;

                message = "Too many requests. "
                        + "Please try again later.";
            }

            case 503 -> {

                status = HttpStatus.SERVICE_UNAVAILABLE;

                message = "OTP authentication is unavailable.";
            }

            default -> {

                status = HttpStatus.INTERNAL_SERVER_ERROR;

                message = "Unable to process OTP request. "
                        + "Please try again later.";
            }
        }

        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(
                        List.of(message),
                        status));
    }

    /**
     * Handle unexpected service exceptions.
     */
    private <T> ResponseEntity<ApiResponse<T>> buildInternalErrorResponse() {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(
                        List.of(
                                "Unable to process OTP request. "
                                        + "Please try again later."),
                        HttpStatus.INTERNAL_SERVER_ERROR));
    }

    /**
     * Handle malformed JSON, invalid enum values
     * and missing request bodies.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidRequest(
            HttpMessageNotReadableException exception) {

        log.warn("Invalid OTP request body received");

        return ResponseEntity.badRequest()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(
                        List.of("Invalid request body."),
                        HttpStatus.BAD_REQUEST));
    }

    private void validateIpRateLimit(
        HttpServletRequest request,
        boolean verificationRequest) {

    if (!otpProperties.isEnabled()) {

        throw new OtpAuthenticationException(
                "OTP authentication is unavailable.",
                503);
    }

    String clientIp =
            trustedClientIpResolver.resolveClientIp(request);

    boolean allowed;

    if (verificationRequest) {

        allowed = adminServiceBundle
                .otpRateLimitService
                .allowIpVerify(clientIp);

    } else {

        allowed = adminServiceBundle
                .otpRateLimitService
                .allowIpSend(clientIp);
    }

    if (!allowed) {

        throw new OtpAuthenticationException(
                "Too many requests. Please try again later.",
                429);
    }
}
}
