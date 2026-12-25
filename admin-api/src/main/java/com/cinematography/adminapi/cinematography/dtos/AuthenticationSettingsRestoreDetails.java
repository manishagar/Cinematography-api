package com.cinematography.adminapi.cinematography.dtos;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AuthenticationSettingsRestoreDetails {
    private Long expectedVersion;
    private Long restoreVersion;
    private String changeReason;
}
