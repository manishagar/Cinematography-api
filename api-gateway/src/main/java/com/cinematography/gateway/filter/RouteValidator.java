package com.cinematography.gateway.filter;

import java.util.ArrayList;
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

    private final List<String> openApiEndpoints;

    public RouteValidator(
            GatewaySecurityProperties securityProperties) {

        this.publicAdminPaths =
                securityProperties.publicAdminPaths();

        List<String> tmp = new ArrayList<>();

        // Admin public endpoints

        tmp.addAll(publicAdminPaths);

        // Swagger / OpenAPI docs

        tmp.addAll(SWAGGER_ENDPOINTS);

        // Eureka client registration

        tmp.add("/eureka");

        this.openApiEndpoints = List.copyOf(tmp);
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

        if (path.equals(AUTHENTICATION_CAPABILITIES) || path.equals(AUTHENTICATION_SETTINGS) || path.startsWith(AUTHENTICATION_SETTINGS+"/")) return true;
        if (path.startsWith("/admin/users/admin/sessions/") || "/admin/users/admin/session/refresh".equals(path) || "/admin/users/admin/sessions/logout-all".equals(path) || EXPIRED_PASSWORD_PATH.equals(path)
                || path.startsWith("/admin/users/admin/password/forgot/")
                || OTP_BASE_PATH.equals(path)
                || path.startsWith(OTP_BASE_PATH + "/")) {
            return true;
        }

        return PATH_MATCHER.match(
                    ADMIN_PATH_PATTERN, path)
                && publicAdminPaths.stream()
                    .noneMatch(publicPath ->
                            PATH_MATCHER.match(
                                    publicPath, path));
    }

    // =====================================================
    // Overall security check
    // =====================================================

    public boolean isSecured(ServerHttpRequest request) {
        if (AUTHENTICATION_CAPABILITIES.equals(request.getURI().getRawPath())) return !HttpMethod.GET.equals(request.getMethod());
        if ("/admin/users/admin/login".equals(request.getURI().getRawPath())) return !HttpMethod.POST.equals(request.getMethod());

        // Allow public expired-password requests

        if ((HttpMethod.POST.equals(request.getMethod()) && "/admin/users/admin/session/refresh".equals(request.getURI().getRawPath())) || isExpiredPasswordRequest(request)
                || isOtpAuthenticationRequest(request)) {
            return false;
        }

        // Allow public Latest News and Banner Images

        if (isPublicBannerRequest(request)) {
            return false;
        }

        String path = request.getURI().getPath();

        // Other public banner methods remain secured

        if (PATH_MATCHER.match(
                "/api/public/banners/**", path)) {

            return true;
        }

        // Admin security rule overrides open list

        if (isSecuredAdminRequest(path)) {
            return true;
        }

        // Check existing public endpoints

        return openApiEndpoints.stream()
                .noneMatch(publicPath ->
                        PATH_MATCHER.match(
                                publicPath, path));
    }

    // =====================================================
    // Admin-only security check
    // =====================================================

    public boolean isSecuredAdmin(
            ServerHttpRequest request) {
        if (AUTHENTICATION_CAPABILITIES.equals(request.getURI().getRawPath())) return !HttpMethod.GET.equals(request.getMethod());
        if ("/admin/users/admin/login".equals(request.getURI().getRawPath())) return !HttpMethod.POST.equals(request.getMethod());

        if ((HttpMethod.POST.equals(request.getMethod()) && "/admin/users/admin/session/refresh".equals(request.getURI().getRawPath())) || isExpiredPasswordRequest(request)
                || isPublicBannerRequest(request)
                || isOtpAuthenticationRequest(request)) {

            return false;
        }

        return isSecuredAdminRequest(
                request.getURI().getPath());
    }
}
