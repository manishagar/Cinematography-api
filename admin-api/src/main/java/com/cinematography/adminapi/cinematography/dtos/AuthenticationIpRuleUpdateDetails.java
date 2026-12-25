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
public class AuthenticationIpRuleUpdateDetails {
    private Long ruleId;
    private Long expectedVersion;
    private String ruleName;
    private String ruleType;
    private String ipAddress;
    private Integer prefixLength;
    private Integer priority;
    private Boolean active;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String description;
    private String changeReason;
}
