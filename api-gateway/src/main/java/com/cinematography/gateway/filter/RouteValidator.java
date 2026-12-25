package com.cinematography.gateway.filter;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import com.cinematography.gateway.config.GatewaySecurityProperties;

@Component
public class RouteValidator {

    private static final AntPathMatcher PATH_MATCHER =
            new AntPathMatcher();

    private static final String ADMIN_PATH_PATTERN =
            "/admin/users/admin/**";

    public static final String EXPIRED_PASSWORD_PATH =
            "/admin/users/admin/user/changeExpiredPassword";

    private static final String AUTHENTICATION_CAPABILITIES = "/admin/users/admin/authentication/capabilities";
    private static final String AUTHENTICATION_SETTINGS = "/admin/users/admin/authentication/settings";
    public boolean isAuthenticationSettingsWrite(ServerHttpRequest request) {
        String path=request.getURI().getRawPath();
        return (HttpMethod.PUT.equals(request.getMethod()) && AUTHENTICATION_SETTINGS.equals(path)) || (HttpMethod.POST.equals(request.getMethod()) && (AUTHENTICATION_SETTINGS+"/restore").equals(path));
    }
    private static final String OTP_BASE_PATH = "/admin/users/admin/otp";

    private static final Set<String> OTP_PUBLIC_ENDPOINTS = Set.of(
            OTP_BASE_PATH + "/send",
            OTP_BASE_PATH + "/verify",
            OTP_BASE_PATH + "/resend",
            "/admin/users/admin/password/forgot/send",
            "/admin/users/admin/password/forgot/resend",
            "/admin/users/admin/password/forgot/verify",
            "/admin/users/admin/password/forgot/reset");

    // Public Banner endpoints

    public static final String PUBLIC_LATEST_NEWS =
            "/api/public/banners/latest-news";

    public static final String PUBLIC_BANNER_IMAGE =
            "/api/public/banners/{id:[0-9]+}/image";

    // Swagger endpoints

    public static final String ADMIN_API_DOCS =
            "/admin/users/v3/api-docs";

    public static final String SWAGGER_UI_HTML =
            "/swagger-ui.html";

    public static final String API_DOCS_ALL =
            "/v3/api-docs/**";

    public static final String SWAGGER_UI_ALL =
            "/swagger-ui/**";

    private static final List<String> SWAGGER_ENDPOINTS =
            List.of(
                    ADMIN_API_DOCS,
                    SWAGGER_UI_HTML,
                    API_DOCS_ALL,
                    SWAGGER_UI_ALL);

    private final List<String> publicAdminPaths;


    public RouteValidator(
            GatewaySecurityProperties securityProperties) {

        this.publicAdminPaths =
                securityProperties.publicAdminPaths();


    }

    // =====================================================
    // Expired password request
    // =====================================================

    public boolean isExpiredPasswordRequest(
            ServerHttpRequest request) {

        return HttpMethod.PUT.equals(request.getMethod())
                && EXPIRED_PASSWORD_PATH.equals(
                        request.getURI().getRawPath());
    }

    // =====================================================
    // Public Latest News and Banner Image
    // =====================================================

    public boolean isPublicBannerRequest(
            ServerHttpRequest request) {

        // Only GET requests are publicly accessible

        if (!HttpMethod.GET.equals(request.getMethod())) {
            return false;
        }

        String path = request.getURI().getRawPath();

        return PUBLIC_LATEST_NEWS.equals(path)
                || PATH_MATCHER.match(
                        PUBLIC_BANNER_IMAGE, path);
    }

    // =====================================================
    // Public OTP authentication requests
    // =====================================================

    public boolean isOtpAuthenticationRequest(ServerHttpRequest request) {
        return HttpMethod.POST.equals(request.getMethod())
                && OTP_PUBLIC_ENDPOINTS.contains(request.getURI().getRawPath());
    }

    // =====================================================
    // Admin secured path
    // =====================================================

    public boolean isSecuredAdminRequest(String path) {

        // All admin paths are protected unless the request-level method/path
        // exception below explicitly permits the first-factor endpoint.
        return "/admin/users/admin".equals(path)
                || PATH_MATCHER.match(ADMIN_PATH_PATTERN, path);
    }

    // =====================================================
    // Overall security check
    // =====================================================

    public boolean isSecured(ServerHttpRequest request) {
        String raw = request.getURI().getRawPath();
        String decoded = request.getURI().getPath();
        if (isSecuredAdminRequest(raw) || isSecuredAdminRequest(decoded)) {
            return !isPublicAdminRequest(request);
        }
        if (isPublicBannerRequest(request)) return false;
        if (PATH_MATCHER.match("/api/public/banners/**", decoded)) return true;
        return SWAGGER_ENDPOINTS.stream().noneMatch(p -> PATH_MATCHER.match(p, raw))
                && !"/eureka".equals(raw);
    }

    private boolean isPublicAdminRequest(ServerHttpRequest request) {
        String path = request.getURI().getRawPath();
        if (AUTHENTICATION_CAPABILITIES.equals(path)) return HttpMethod.GET.equals(request.getMethod());
        if (isExpiredPasswordRequest(request) || isOtpAuthenticationRequest(request)) return true;
        if (!HttpMethod.POST.equals(request.getMethod())) return false;
        return Set.of("/admin/users/admin/login",
                "/admin/users/admin/session/refresh",
                "/admin/users/admin/forgot-password",
                "/admin/users/admin/reset-password").contains(path)
                && publicAdminPaths.contains(path);
    }

    // =====================================================
    // Admin-only security check
    // =====================================================

    public boolean isSecuredAdmin(
            ServerHttpRequest request) {
        return (isSecuredAdminRequest(request.getURI().getRawPath())
                || isSecuredAdminRequest(request.getURI().getPath()))
                && !isPublicAdminRequest(request);
    }
}
