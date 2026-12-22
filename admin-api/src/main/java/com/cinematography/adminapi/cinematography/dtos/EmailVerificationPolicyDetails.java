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
public class EmailVerificationPolicyDetails {
    private Boolean emailVerificationEnabled;
    private Boolean emailChangeEnabled;
    private Integer emailVerificationOtpLength;
    private Integer emailVerificationOtpExpiryMinutes;
    private Integer emailVerificationOtpMaxAttempts;
    private Integer emailVerificationResendSeconds;
    private Integer emailVerificationMaxRequestsHour;
}
