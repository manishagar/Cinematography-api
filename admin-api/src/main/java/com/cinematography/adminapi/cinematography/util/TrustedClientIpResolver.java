package com.cinematography.adminapi.cinematography.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.cinematography.adminapi.exception.OtpAuthenticationException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class TrustedClientIpResolver {

    private static final String CLIENT_IP_HEADER =
            "X-Client-IP";

    @Value("${microservice.security.otp.trusted-gateway-addresses:127.0.0.1,::1}")
    private String trustedGatewayAddresses;

    /**
     * Resolves the trusted client IP address forwarded
     * by the API Gateway.
     */
    public String resolveClientIp(
            HttpServletRequest request) {

        if (request == null) {
            throw unavailableException();
        }

        String remoteAddress = request.getRemoteAddr();

        Set<String> allowedAddresses =
                Arrays.stream(trustedGatewayAddresses.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .collect(Collectors.toSet());

        // Verify that the request comes from a trusted gateway.
        if (!allowedAddresses.contains(remoteAddress)) {

            log.warn("OTP request received from an untrusted gateway");

            throw unavailableException();
        }

        List<String> clientIps = Collections.list(
                request.getHeaders(CLIENT_IP_HEADER));

        // Reject missing or duplicate client IP headers.
        if (clientIps.size() != 1) {

            log.warn("Missing or duplicate trusted client IP header: count={}, method={}, path={}, gatewayAddress={}",
                    clientIps.size(), request.getMethod(), request.getRequestURI(), remoteAddress);

            throw unavailableException();
        }

        String clientIp = clientIps.get(0);

        // Validate the gateway-generated IP header.
        if (!StringUtils.hasText(clientIp)
                || clientIp.length() > 45
                || !clientIp.matches("[0-9a-fA-F:.]+")) {

            log.warn("Invalid trusted client IP header");

            throw unavailableException();
        }

        return clientIp;
    }

    private OtpAuthenticationException unavailableException() {

        return new OtpAuthenticationException(
                "OTP authentication is unavailable.",
                503);
    }
}