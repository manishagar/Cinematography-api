package com.cinematography.adminapi.cinematography.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
public class AuthenticationSettingsException extends ResponseStatusException {
    public AuthenticationSettingsException(HttpStatus status, String message) { super(status,message); }
    public static AuthenticationSettingsException unavailable() { return new AuthenticationSettingsException(HttpStatus.SERVICE_UNAVAILABLE,"Authentication configuration unavailable"); }
    public static AuthenticationSettingsException conflict() { return new AuthenticationSettingsException(HttpStatus.CONFLICT,"Configuration version changed or no policy changes supplied"); }
    public static AuthenticationSettingsException invalid() { return new AuthenticationSettingsException(HttpStatus.BAD_REQUEST,"Invalid authentication configuration"); }
    public static final class ReauthenticationFailed extends AuthenticationSettingsException {
        public ReauthenticationFailed(HttpStatus status) { super(status,"Reauthentication failed or temporarily locked"); }
    }
}

