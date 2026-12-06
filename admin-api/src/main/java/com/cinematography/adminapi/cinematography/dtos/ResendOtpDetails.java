package com.cinematography.adminapi.cinematography.dtos;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResendOtpDetails {

    private String challengeId;

}