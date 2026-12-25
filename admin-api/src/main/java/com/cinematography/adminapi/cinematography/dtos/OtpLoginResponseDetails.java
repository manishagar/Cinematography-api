package com.cinematography.adminapi.cinematography.dtos;

import com.cinematography.adminapi.cinematography.enums.LoginMethod;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpLoginResponseDetails {

    @ToString.Exclude
    private String token;

    @ToString.Exclude
    private String mfaChallengeId;
    private Integer mfaExpiresInSeconds;

    private String tokenType;

    private Long expiresInSeconds;

    private Long userId;

    private String username;

    private String name;

    private String surname;

    private Long roleId;

    private LoginMethod loginMethod;
    
    private String sessionId;

    private Long sessionExpiresInSeconds;

    private Long idleTimeoutInSeconds;

    private Long warningBeforeExpiryInSeconds;

}