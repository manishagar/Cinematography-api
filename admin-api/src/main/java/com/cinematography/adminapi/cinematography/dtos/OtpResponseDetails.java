package com.cinematography.adminapi.cinematography.dtos;

import com.cinematography.adminapi.cinematography.enums.OtpChannel;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpResponseDetails {

    private String challengeId;

    private OtpChannel otpChannel;

    private String maskedDestination;

    private Integer otpLength;
    private Long expiresInSeconds;

    private Long resendAfterSeconds;

}