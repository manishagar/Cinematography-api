package com.cinematography.adminapi.cinematography.dtos;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@Setter
@NoArgsConstructor
public class OtpRateLimitPolicyDetails {
    private Integer passwordLoginIpMaxRequests;
    private Integer passwordLoginIpWindowSeconds;
    private Integer passwordLoginIdentifierMaxRequests;
    private Integer passwordLoginIdentifierWindowSeconds;
    private Integer otpIpSendMaxRequests;
    private Integer otpIpSendWindowSeconds;
    private Integer otpIpVerifyMaxRequests;
    private Integer otpIpVerifyWindowSeconds;
    private Integer otpDestinationMaxRequests;
    private Integer otpDestinationWindowSeconds;
    private Integer recoveryIpSendMaxRequests;
    private Integer recoveryIpSendWindowSeconds;
    private Integer recoveryEmailMaxRequests;
    private Integer recoveryEmailWindowSeconds;
    private Integer recoveryIpVerifyMaxRequests;
    private Integer recoveryIpVerifyWindowSeconds;
    private Integer passwordResetIpMaxRequests;
    private Integer passwordResetIpWindowSeconds;
    private Integer passwordChangeIpMaxRequests;
    private Integer passwordChangeIpWindowSeconds;
    private Integer passwordChangeUserMaxRequests;
    private Integer passwordChangeUserWindowSeconds;
    private Boolean captchaEnabled;
    private Integer captchaFreeAttempts;
    private Integer captchaWindowSeconds;
}
