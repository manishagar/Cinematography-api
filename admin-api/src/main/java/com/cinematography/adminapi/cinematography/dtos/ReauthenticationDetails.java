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
public class ReauthenticationDetails {
    private String method;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String credential;
    private String challengeId;
    private String action;
}
