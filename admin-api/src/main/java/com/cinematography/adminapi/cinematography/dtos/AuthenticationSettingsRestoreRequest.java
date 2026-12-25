package com.cinematography.adminapi.cinematography.dtos;
import lombok.Getter;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;
@Getter @Setter
public class AuthenticationSettingsRestoreRequest {
 @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) private String currentPassword;
 private AuthenticationSettingsRestoreDetails restore;
}
