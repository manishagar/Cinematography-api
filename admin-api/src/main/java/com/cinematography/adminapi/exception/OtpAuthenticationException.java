package com.cinematography.adminapi.exception;

import lombok.Getter;

@Getter
public class OtpAuthenticationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public OtpAuthenticationException(
            String message,
            int statusCode) {

        super(message);

        this.statusCode = statusCode;
    }
}