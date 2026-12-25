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
public class AdvancedSecurityPolicyDetails {
    private Boolean loginNotificationDefaultEnabled;
    private Integer securityAlertCooldownMinutes;
    private Boolean trustedDevicesEnabled;
    private Integer trustedDeviceValidityDays;
    private Integer maxTrustedDevicesPerUser;
    private Boolean ipAccessEnabled;
    private String ipAccessMode;
    private Integer reauthValidityMinutes;
    private Integer reauthMaxAttempts;
    private Integer reauthLockDurationMinutes;
    private Integer otpRetentionDays;
    private Integer sessionAuditRetentionDays;
    private Integer mfaChallengeRetentionDays;
}
