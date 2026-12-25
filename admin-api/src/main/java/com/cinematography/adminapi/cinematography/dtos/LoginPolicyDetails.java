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
public class LoginPolicyDetails {
    private Boolean passwordLoginEnabled;
    private Boolean emailOtpLoginEnabled;
    private Boolean mobileOtpLoginEnabled;
    private Integer maxFailedLoginAttempts;
    private Integer accountLockDurationMinutes;
}
