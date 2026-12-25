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
public class MaintenancePolicyDetails {
    private Boolean maintenanceEnabled;
    private Boolean maintenanceBlockNewLogins;
    private Boolean maintenancePreserveSessions;
    private LocalDateTime maintenanceStartAt;
    private LocalDateTime maintenanceEndAt;
    private String maintenanceMessage;
}
