package com.cinematography.adminapi.cinematography.dtos;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyOtpDetails {

    private String challengeId;

    @ToString.Exclude
    private String otp;

    @ToString.Exclude
    private String captchaToken;

}