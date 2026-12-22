package com.cinematography.adminapi.cinematography.dtos;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AuthenticationSettingsHistoryDetails {
    private Long historyId;
    private Long settingsId;
    private Long previousVersion;
    private Long newVersion;
    private Integer snapshotSchemaVersion;
    private String actionType;
    private String policyCategory;
    private String previousSettings;
    private String newSettings;
    private String changedFields;
    private Long restoredFromVersion;
    private Long changedByUserId;
    private String changedBy;
    private LocalDateTime changedAt;
    private String changeReason;
    private String ipAddress;
    private String userAgent;
    private String correlationId;
}
