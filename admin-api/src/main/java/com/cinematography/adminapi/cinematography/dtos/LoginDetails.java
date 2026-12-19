package com.cinematography.adminapi.cinematography.dtos;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoginDetails {

    private String username;

    private String password;

    private String captchaToken;

    public LoginDetails(String username,String password){this.username=username;this.password=password;}
}