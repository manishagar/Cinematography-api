package com.cinematography.gateway.util;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import io.netty.util.NetUtil;

@Component
public class TrustedClientIpResolver {

    public static final String CLIENT_IP_HEADER =
            "X-Client-IP";

    private static final String REAL_IP_HEADER =
            "X-Real-IP";

    @Value("${cinematography.gateway.client-ip.trust-proxy:false}")
    private boolean trustProxy;

    @Value("${cinematography.gateway.client-ip.trusted-proxy-addresses:127.0.0.1,::1}")
    private Set<String> trustedProxyAddresses;

    public String resolveClientIp(
            ServerHttpRequest request) {

        InetSocketAddress remoteAddress =
                request.getRemoteAddress();

        if (remoteAddress == null
                || remoteAddress.getAddress() == null) {

            throw new IllegalStateException(
                "Unable to resolve client IP address."
            );
        }

        String remoteIp = normalizeIp(
                remoteAddress.getAddress()
                        .getHostAddress()
        );

        if (!trustProxy) {
            return remoteIp;
        }

        boolean trustedProxy =
                trustedProxyAddresses.stream()
                        .map(this::normalizeIp)
                        .anyMatch(remoteIp::equals);

        if (!trustedProxy) {
            return remoteIp;
        }

        List<String> forwardedIps =
                request.getHeaders().get(REAL_IP_HEADER);

        if (forwardedIps == null
                || forwardedIps.size() != 1) {

            throw new IllegalStateException(
                "Trusted proxy client IP is missing."
            );
        }

        return normalizeIp(forwardedIps.get(0));
    }

    private String normalizeIp(String value) {

        if (!StringUtils.hasText(value)) {

            throw new IllegalArgumentException(
                "IP address is required."
            );
        }

        String ip = value.trim();

        if (ip.contains("%")
                || (!NetUtil.isValidIpV4Address(ip)
                && !NetUtil.isValidIpV6Address(ip))) {

            throw new IllegalArgumentException(
                "Invalid IP address."
            );
        }

        try {

            byte[] addressBytes =
                    NetUtil.createByteArrayFromIpAddressString(ip);

            return InetAddress.getByAddress(addressBytes)
                    .getHostAddress();

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                "Invalid IP address."
            );
        }
    }
}