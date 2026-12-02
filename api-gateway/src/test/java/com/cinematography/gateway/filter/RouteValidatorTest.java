package com.cinematography.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import com.cinematography.gateway.config.GatewaySecurityProperties;

class RouteValidatorTest {
    private final RouteValidator routeValidator = new RouteValidator(
            new GatewaySecurityProperties(List.of("/admin/users/admin/login")));

    @Test
    void latestNewsGetIsPublic() {
        var request = MockServerHttpRequest.get("/api/public/banners/latest-news").build();

        assertFalse(routeValidator.isSecured(request));
    }

    @Test
    void latestNewsOtherMethodsRemainSecured() {
        var request = MockServerHttpRequest.method(HttpMethod.POST, "/api/public/banners/latest-news").build();

        assertTrue(routeValidator.isSecured(request));
    }

    @Test
    void otherBannerPathsRemainSecured() {
        var request = MockServerHttpRequest.get("/api/public/banners/private").build();

        assertTrue(routeValidator.isSecured(request));
    }
}
