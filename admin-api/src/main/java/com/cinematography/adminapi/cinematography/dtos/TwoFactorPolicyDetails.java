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
public class TwoFactorPolicyDetails {
    private Boolean mfaEnabled;
    private Boolean mfaRequiredSuperAdmin;
    private Boolean mfaRequiredAdmin;
    private Integer mfaChallengeExpiryMinutes;
    private Integer mfaMaxAttempts;
    private Integer mfaRecoveryCodeCount;
}
