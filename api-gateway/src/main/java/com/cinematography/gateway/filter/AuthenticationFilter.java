package com.cinematography.gateway.filter;

import java.util.ArrayList;
import java.util.List;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.http.HttpHeaders;

import com.cinematography.core.dto.ApiResponse;
import com.cinematography.gateway.config.ApiResponseCode;
import com.cinematography.gateway.exception.ApiResponseException;
import com.cinematography.gateway.util.JwtUtil;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.TraceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import com.cinematography.core.constants.CommonResponseCodes;
import com.cinematography.gateway.util.TrustedClientIpResolver;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationFilter implements GatewayFilter, Ordered {
    private final JwtUtil jwtUtil;
 private final com.cinematography.gateway.service.SessionValidationService sessions;
    private final ObservationRegistry observationRegistry;
    private final RouteValidator routeValidator;
    private final TrustedClientIpResolver trustedClientIpResolver;
    private final com.cinematography.gateway.service.IpEnforcementService ipEnforcement;

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String SPAN_ID_HEADER = "X-Span-Id";
    private static final String PARENT_SPAN_ID_HEADER = "X-Parent-Span-Id";

    /**
     * Filter method for intercepting HTTP requests in a Spring Cloud Gateway.
     * Performs authentication and validation based on the request path and JWT
     * token.
     *
     * @param exchange the current server exchange
     * @param chain    the gateway filter chain
     * @return Mono<Void> that signals when request processing is complete
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        if(exchange.getRequest().getURI().getPath().startsWith("/internal/")){exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);return exchange.getResponse().setComplete();}
        // FIRST: let Gateway decide if a route exists
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);

        if (route == null) {
            // ❌ No route matched → DO NOT enforce auth
            // ✅ Let GatewayGlobalErrorHandler return 404
            return chain.filter(exchange);
        }

        // A global adapter and an existing route filter may both invoke this bean.
        // Exchange attributes are server-side, never supplied by the browser.
        if (Boolean.TRUE.equals(exchange.getAttribute("cinematography.auth.applied"))) {
            return chain.filter(exchange);
        }
        exchange.getAttributes().put("cinematography.auth.applied", Boolean.TRUE);

        // Inject trace headers
        ServerWebExchange mutatedExchange = injectTracingHeaders(exchange);
        ServerHttpRequest serverHttpRequest = mutatedExchange.getRequest();

        log.debug(
                "Trace info in AuthenticationFilter: traceId={}, spanId={}, parentSpanId={}",
                serverHttpRequest.getHeaders().getFirst(TRACE_ID_HEADER),
                serverHttpRequest.getHeaders().getFirst(SPAN_ID_HEADER),
                serverHttpRequest.getHeaders().getFirst(PARENT_SPAN_ID_HEADER));

        ApiResponse<?> apiResponse = new ApiResponse<>();
        List<String> messages = new ArrayList<>();

        String issuerName = JwtUtil.getIssuer(serverHttpRequest);
        log.debug("Resolved issuerName={}", issuerName);

        // Resolve trusted client IP for authentication and password changes.
        String clientIp = null;
        log.info("IP DEBUG Gateway: route={}, method={}, path={}",
                route.getId(), serverHttpRequest.getMethod(),
                serverHttpRequest.getURI().getRawPath());
        if (serverHttpRequest.getURI().getPath().startsWith("/admin/users/admin/") || routeValidator.isAuthenticationSettingsWrite(serverHttpRequest) || routeValidator.isOtpAuthenticationRequest(serverHttpRequest) || (HttpMethod.POST.equals(serverHttpRequest.getMethod()) && "/admin/users/admin/login".equals(serverHttpRequest.getURI().getRawPath()))
                || routeValidator.isExpiredPasswordRequest(serverHttpRequest)
                || (HttpMethod.PUT.equals(serverHttpRequest.getMethod()) && "/admin/users/admin/user/changePassword".equals(serverHttpRequest.getURI().getRawPath()))) {
            try {
                clientIp = trustedClientIpResolver.resolveClientIp(serverHttpRequest);
                if (!StringUtils.hasText(clientIp)) {
                    throw new IllegalStateException("Client IP unavailable");
                }
                log.info("IP DEBUG Gateway: client IP resolved");
            } catch (IllegalArgumentException | IllegalStateException exception) {
                log.warn("Unable to resolve trusted authentication client IP");
                messages.add("Authentication is unavailable.");
                apiResponse.setMessages(messages);
                apiResponse.setStatus(CommonResponseCodes.ERROR);
                apiResponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE.value());
                mutatedExchange.getResponse().getHeaders().setCacheControl("no-store");
                return onError(mutatedExchange, HttpStatus.SERVICE_UNAVAILABLE, apiResponse);
            }
        }
        final String resolvedClientIp = clientIp;

        ServerHttpRequest modifiedRequest = serverHttpRequest.mutate()
                .headers(headers -> {
                    headers.remove("X-IP-Probe");
                    headers.remove("X-Issuer-Name");
                    if (StringUtils.hasText(issuerName)) {
                        headers.set("X-Issuer-Name", issuerName);
                    }

                    // Never forward a client-supplied X-Client-IP header.
                    headers.remove(TrustedClientIpResolver.CLIENT_IP_HEADER);
                    if (StringUtils.hasText(resolvedClientIp)) {
                        headers.set(TrustedClientIpResolver.CLIENT_IP_HEADER, resolvedClientIp);
                    }
                })
                .build();

        log.info("IP DEBUG Gateway: outgoing header count={}",
                modifiedRequest.getHeaders().getOrEmpty(TrustedClientIpResolver.CLIENT_IP_HEADER).size());

        ServerWebExchange finalExchange = mutatedExchange.mutate()
                .request(modifiedRequest)
                .build();

        if (serverHttpRequest.getURI().getPath().startsWith("/admin/users/admin/")) {
            return ipEnforcement.decide(resolvedClientIp).flatMap(status -> {
                if (status == 204) {
                    if (HttpMethod.GET.equals(serverHttpRequest.getMethod()) && "/admin/users/admin/authentication/ip-enforcement-readiness".equals(serverHttpRequest.getURI().getPath())) {
                        return ipEnforcement.connectivityProbe(resolvedClientIp).flatMap(probe -> {
                            var signed = ipEnforcement.signProbe(resolvedClientIp, probe);
                            var req = finalExchange.getRequest().mutate().headers(h -> h.set("X-IP-Probe", signed)).build();
                            return continueAuthentication(finalExchange.mutate().request(req).build(), chain, serverHttpRequest, issuerName, apiResponse, messages);
                        });
                    }
                    return continueAuthentication(finalExchange, chain, serverHttpRequest, issuerName, apiResponse, messages);
                }
                finalExchange.getResponse().setStatusCode(HttpStatus.valueOf(status));
                finalExchange.getResponse().getHeaders().setCacheControl("no-store");
                return finalExchange.getResponse().setComplete();
            });
        }
        return continueAuthentication(finalExchange, chain, serverHttpRequest, issuerName, apiResponse, messages);
    }
    private Mono<Void> continueAuthentication(ServerWebExchange finalExchange, GatewayFilterChain chain, ServerHttpRequest serverHttpRequest, String issuerName, ApiResponse<?> apiResponse, List<String> messages) {
        boolean isAdminSecured = routeValidator.isSecuredAdmin(serverHttpRequest);
        boolean isSecured = routeValidator.isSecured(serverHttpRequest);

        if (!isAdminSecured && !isSecured) {
            if (routeValidator.isExpiredPasswordRequest(serverHttpRequest)) {
                log.debug("Forwarding expired-password request for current-password verification");
            }
            if (routeValidator.isOtpAuthenticationRequest(serverHttpRequest)) {
                log.debug("Forwarding OTP authentication request");
            }
            return handlePublic(finalExchange, chain);
        }

        // All remaining secured requests must pass authentication.
        return handleAdmin(finalExchange, chain, issuerName, apiResponse, messages);
    }

    /*
     * =========================
     * Helper methods below
     * =========================
     */

    private Mono<Void> handlePublic(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange);
    }

    private Mono<Void> handleAdmin(ServerWebExchange exchange,
            GatewayFilterChain chain,
            String resolvedIssuer,
            ApiResponse<?> apiResponse,
            List<String> messages) {

        String authHeader = getCustomHeaderValue(exchange, HttpHeaders.AUTHORIZATION);

        Jws<Claims> claims;
        String tokenIssuer;
        try {
            if(exchange.getRequest().getHeaders().getOrEmpty(HttpHeaders.AUTHORIZATION).size()!=1) throw new JwtException("Invalid authorization header count");
            claims = processAuthToken(authHeader);
            if(claims.getPayload().getExpiration()==null || claims.getPayload().getIssuedAt()==null || !StringUtils.hasText(claims.getPayload().getSubject()) || !StringUtils.hasText(claims.getPayload().get("sid",String.class)) || !StringUtils.hasText(claims.getPayload().getId())) throw new JwtException("Missing session claims");
            tokenIssuer = claims.getPayload().get("iss", String.class);
        } catch (ExpiredJwtException e) {
            log.warn("JWT expired: method={}, path={}",
                    exchange.getRequest().getMethod(), exchange.getRequest().getPath());
            return handleTokenValidationError(
                    apiResponse, messages, exchange, ApiResponseCode.ERROR_MSG_TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("JWT validation failed: method={}, path={}, failureType={}",
                    exchange.getRequest().getMethod(), exchange.getRequest().getPath(),
                    e.getClass().getSimpleName());
            return handleTokenValidationError(
                    apiResponse, messages, exchange, ApiResponseCode.ERROR_MSG_TOKEN_VALIDATION);
        }

        Mono<Void> flow = validateIssuerDomain(resolvedIssuer, tokenIssuer, apiResponse, messages, exchange)
                .filter(Boolean::booleanValue)
                .flatMap(valid -> sessions.validate(authHeader).flatMap(ok -> { if(ok) return chain.filter(exchange); return handleTokenValidationError(apiResponse,messages,exchange,ApiResponseCode.ERROR_MSG_TOKEN_VALIDATION); }));

        return withAuthErrorHandling(flow, exchange, messages);
    }

    /**
     * Centralized reactive error handling for secured flows (admin and non-admin).
     * - Properly handles ApiResponseException - Maps Service Unavailable correctly
     * to 503 - Keeps Unauthorized only for auth failures
     */
    private <T> Mono<T> withAuthErrorHandling(
            Mono<T> publisher,
            ServerWebExchange exchange,
            List<String> messages) {

        return publisher
                .onErrorResume(org.springframework.web.server.ResponseStatusException.class, ex -> {
                    if (exchange.getResponse().isCommitted()) return Mono.empty();
                    ApiResponse<Object> error = new ApiResponse<>();
                    error.setStatus(CommonResponseCodes.ERROR);
                    error.setStatusCode(ex.getStatusCode().value());
                    error.setMessages(List.of(ex.getReason() == null ? "Request failed" : ex.getReason()));
                    return onErrorTyped(exchange, HttpStatus.valueOf(ex.getStatusCode().value()), error);
                })

                // ✅ Auth / validation errors BEFORE routing only
                .onErrorResume(ApiResponseException.class, ex -> {

                    if (exchange.getResponse().isCommitted()) {
                        // ✅ Downstream already handled it
                        log.debug("Response already committed, skipping ApiResponseException handling");
                        return Mono.empty();
                    }

                    ApiResponse<?> apiResponse = ex.getApiResponse();
                    if (apiResponse != null && apiResponse.getMessages() != null) {
                        messages.clear();
                        messages.addAll(apiResponse.getMessages());
                    }

                    return onErrorTyped(
                            exchange,
                            ex.getHttpStatus(),
                            apiResponse);
                })

                // ✅ Gateway infrastructure errors BEFORE routing only
                .onErrorResume(org.springframework.cloud.gateway.support.NotFoundException.class, ex -> {

                    if (exchange.getResponse().isCommitted()) {
                        log.debug("Response already committed, skipping NotFound handling");
                        return Mono.empty();
                    }

                    messages.clear();
                    messages.add(CommonResponseCodes.ERROR_MSG);
                    messages.add("Service temporarily unavailable. Please try again later.");

                    ApiResponse<Object> errorResponse = new ApiResponse<>();
                    errorResponse.setStatus(CommonResponseCodes.ERROR);
                    errorResponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE.value());
                    errorResponse.setMessages(messages);

                    return onErrorTyped(
                            exchange,
                            HttpStatus.SERVICE_UNAVAILABLE,
                            errorResponse);
                })

                // ✅ FINAL fallback — LOG ONLY, NEVER WRITE
                .onErrorResume(ex -> {

                    if (exchange.getResponse().isCommitted()) {
                        // 🔑 THIS LINE STOPS THE WARNING
                        log.debug("Downstream response already committed; gateway will not rewrite", ex);
                        return Mono.empty();
                    }

                    // ✅ Only true pre-routing auth failures reach here
                    messages.clear();
                    messages.add(CommonResponseCodes.ERROR_MSG);
                    messages.add("Service temporarily unavailable");

                    ApiResponse<Object> errorResponse = new ApiResponse<>();
                    errorResponse.setStatus(CommonResponseCodes.ERROR);
                    errorResponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE.value());
                    errorResponse.setMessages(messages);

                    return onErrorTyped(
                            exchange,
                            HttpStatus.SERVICE_UNAVAILABLE,
                            errorResponse);
                });
    }

    /**
     * Extracts and validates a JWT token from the Authorization header.
     *
     * This method removes the "Bearer " prefix from the Authorization header (if
     * present),
     * and then uses the jwtUtil to validate the token and parse the claims.
     *
     * @param authHeader The Authorization header from the incoming HTTP request
     * @return A Jws<Claims> object containing the parsed claims from the JWT token
     * @throws JwtException If the token is invalid, expired, or malformed
     */
    private Jws<Claims> processAuthToken(String authHeader) {

        // 1️. Header missing or blank
        if (!StringUtils.hasText(authHeader)) {
            throw new JwtException("Authorization header is missing");
        }

        // 2️. Wrong scheme (not Bearer)
        if (!authHeader.startsWith("Bearer ")) {
            throw new JwtException("Invalid Authorization scheme");
        }

        // 3️. Extract token
        String token = authHeader.substring(7).trim();

        // 4️. Token missing after Bearer
        if (!StringUtils.hasText(token)) {
            throw new JwtException("Bearer token is missing");
        }

        // 5️. Validate token
        return jwtUtil.validateToken(token);
    }

    /**
     * Validates that the issuer domain in the JWT token matches the domain of the
     * request host.
     *
     * This ensures the JWT token was issued by the same domain making the API
     * request.
     * If they do not match, the request is rejected with an UNAUTHORIZED error.
     *
     * @param issuerName  The hostname from the incoming HTTP request (e.g.,
     *                    example.com)
     * @param issuer      The issuer (iss) claim extracted from the JWT token
     * @param apiResponse The response object used to send error details to the
     *                    client
     * @param messages    A list of messages to accumulate error reasons
     * @param exchange    The current server web exchange object
     * @return Mono.empty() if issuer is valid, or error Mono if not
     */
    private Mono<Boolean> validateIssuerDomain(
            String issuerName,
            String issuer,
            ApiResponse<?> apiResponse,
            List<String> messages,
            ServerWebExchange exchange) {

        // ✅ Validate issuer vs request domain
        if (!StringUtils.hasText(issuerName)
                || !StringUtils.hasText(issuer)
                || !issuerName.equalsIgnoreCase(issuer)) {

            // ✅ CLEAR previous messages (IMPORTANT)
            messages.clear();

            // ✅ Populate error response
            messages.add(CommonResponseCodes.ERROR_MSG);
            messages.add(ApiResponseCode.ERROR_MSG_TOKEN_DOMAIN);

            apiResponse.setMessages(messages);
            apiResponse.setStatus(CommonResponseCodes.ERROR);
            apiResponse.setStatusCode(HttpStatus.UNAUTHORIZED.value());

            // ✅ Security‑relevant client error → WARN (correct)
            log.warn(
                    "Issuer validation failed: expected={}, actual={}, method={}, path={}",
                    issuerName,
                    issuer,
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath());

            // ✅ Write response AND signal validation failure
            return onError(exchange, HttpStatus.UNAUTHORIZED, apiResponse)
                    .thenReturn(false);
        }

        // ✅ Validation passed → allow next step
        return Mono.just(true);
    }

    /**
     * Handles token validation errors by populating the ApiResponse with
     * appropriate error messages,
     * setting the HTTP status to 401 Unauthorized, and returning the error response
     * via the exchange.
     *
     * @param apiResponse the response object to populate with error info
     * @param messages    the list of error messages to include
     * @param exchange    the current server exchange context
     * @return a Mono<Void> indicating completion of the error handling flow
     */
    private Mono<Void> handleTokenValidationError(
            ApiResponse<?> apiResponse,
            List<String> messages,
            ServerWebExchange exchange,
            String errorMessage) {

        // ✅ CLEAR previous messages
        messages.clear();

        messages.add(CommonResponseCodes.ERROR_MSG);
        messages.add(errorMessage);

        apiResponse.setMessages(messages);
        apiResponse.setStatus(CommonResponseCodes.ERROR);
        apiResponse.setStatusCode(HttpStatus.UNAUTHORIZED.value());

        log.warn(
                "Token validation failed: method={}, path={}",
                exchange.getRequest().getMethod(),
                exchange.getRequest().getPath());

        return onError(exchange, HttpStatus.UNAUTHORIZED, apiResponse);
    }

    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus statusCode, ApiResponse<?> apiResponse) {
        exchange.getResponse().getHeaders().setCacheControl("no-store");

        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            log.debug("Response already committed, skipping error write");
            return Mono.empty();
        }

        response.setStatusCode(statusCode);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = (apiResponse != null) ? ApiResponse.toByteArray(apiResponse) : new byte[0];
        } catch (Exception e) {
            log.error("Failed to serialize ApiResponse, returning empty body", e);
            bytes = new byte[0];
        }

        return response.writeWith(
                Mono.just(response.bufferFactory().wrap(bytes)))
                .doOnError(err -> log.error("Error writing response to client", err))
                .then();
    }

    /**
     * Retrieves the first value of a custom header from the incoming HTTP request.
     *
     * @param exchange   the current ServerWebExchange containing the request
     * @param headerName the name of the header to retrieve
     * @return the first value of the specified header, or null if not present
     */
    public String getCustomHeaderValue(ServerWebExchange exchange, String headerName) {
        // Extract the ServerHttpRequest object from the exchange
        ServerHttpRequest request = exchange.getRequest();

        // Return the first occurrence of the specified header
        return request.getHeaders().getFirst(headerName);
    }

    /**
     * Specifies the execution order of the filter.
     * Filters with lower order values are executed earlier.
     *
     * @return -1 to indicate high precedence (executed before filters with higher
     *         order values)
     */
    @Override
    public int getOrder() {
        return -1; // slightly later, but still early
    }

    /**
     * Injects tracing headers (traceId, spanId, parentSpanId) into the
     * ServerWebExchange request.
     * This enables downstream microservices to log and propagate tracing context
     * consistently.
     *
     * @param exchange the current ServerWebExchange from Spring WebFlux pipeline
     * @return modified ServerWebExchange with tracing headers, or the original if
     *         tracing context is missing
     */
    public ServerWebExchange injectTracingHeaders(ServerWebExchange exchange) {
        // Extract the current observation from the ObservationRegistry
        Observation currentObservation = observationRegistry.getCurrentObservation();

        if (currentObservation != null) {
            TraceContext traceContext = currentObservation.getContext().get(TraceContext.class);

            if (traceContext != null) {
                String traceId = traceContext.traceId();
                String spanId = traceContext.spanId();
                String parentId = traceContext.parentId() != null ? traceContext.parentId() : "none";

                log.debug("🔍 Injecting tracing headers: traceId={}, spanId={}, parentSpanId={}", traceId, spanId,
                        parentId);

                // Mutate the request with tracing headers
                ServerHttpRequest mutatedRequest = exchange.getRequest()
                        .mutate()
                        .header(TRACE_ID_HEADER, traceId)
                        .header(SPAN_ID_HEADER, spanId)
                        .header(PARENT_SPAN_ID_HEADER, parentId)
                        .build();

                return exchange.mutate().request(mutatedRequest).build();
            }
        }

        // Fallback: return the original exchange if no trace context is found
        return exchange;
    }

    /**
     * Generic bridge that writes the API error response and returns a typed error
     * Mono.
     */
    private <T> Mono<T> onErrorTyped(
            ServerWebExchange exchange,
            HttpStatus statusCode,
            ApiResponse<?> apiResponse) {

        return onError(exchange, statusCode, apiResponse)
                .then(Mono.empty());
    }

}
