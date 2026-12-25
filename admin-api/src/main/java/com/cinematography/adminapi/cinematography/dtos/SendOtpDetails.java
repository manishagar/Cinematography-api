package com.cinematography.adminapi.cinematography.dtos;

import com.cinematography.adminapi.cinematography.enums.OtpChannel;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendOtpDetails {

    @ToString.Exclude
    private String identifier;

    private OtpChannel otpChannel;

}