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
public class SessionPolicyDetails {
    private Integer sessionIdleTimeoutMinutes;
    private Integer sessionWarningMinutes;
    private Integer sessionMaxDurationHours;
    private Boolean multipleSessionsAllowed;
    private Integer maxActiveSessions;
    private Boolean replaceOldestSessionAllowed;
}
