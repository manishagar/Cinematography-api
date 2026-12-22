package com.cinematography.adminapi.cinematography.dtos;
import lombok.Getter;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;
@Getter @Setter
public class AuthenticationSettingsWriteRequest {
 @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) private String currentPassword;
 private AuthenticationSettingsUpdateDetails settings;
}
