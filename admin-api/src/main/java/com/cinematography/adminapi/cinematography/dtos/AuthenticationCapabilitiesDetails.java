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
public class AuthenticationCapabilitiesDetails {
    private Boolean passwordLoginEnabled;
    private Boolean emailOtpLoginEnabled;
    private Boolean passwordRecoveryEnabled;
    private Boolean captchaEnabled;
    private Boolean maintenanceActive;
    private String maintenanceMessage;
    private String maintenanceEndAt;
}
