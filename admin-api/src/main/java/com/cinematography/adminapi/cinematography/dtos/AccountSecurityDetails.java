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
public class AccountSecurityDetails {
    private Long userId;
    private String username;
    private String status;
    private Boolean adminLocked;
    private Boolean forcePasswordChange;
    private LocalDateTime adminLockedAt;
}
