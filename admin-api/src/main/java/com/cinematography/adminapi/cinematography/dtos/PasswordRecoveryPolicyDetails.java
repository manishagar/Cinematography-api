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
public class PasswordRecoveryPolicyDetails {
    private Boolean passwordRecoveryEnabled;
    private Integer recoveryOtpLength;
    private Integer recoveryOtpExpiryMinutes;
    private Integer recoveryOtpMaxAttempts;
    private Integer recoveryOtpResendSeconds;
    private Integer passwordResetTokenExpiryMinutes;
}
