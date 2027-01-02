package com.cinematography.adminapi.cinematography.service;

import java.net.URI;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationApiClient {
    private final boolean enabled;
    private final String key;
    private final String managementKey;
    private final URI endpoint;
    private final URI base;
    private final RestClient client;

    public NotificationApiClient(
            @Value("${app.notification.remote-enabled:false}") boolean enabled,
            @Value("${app.notification.base-url:https://localhost:8083}") String baseUrl,
            @Value("${app.notification.internal-key:}") String key, @Value("${app.notification.management-key:}") String managementKey) {
        this.enabled = enabled;
        this.key = key;
        this.managementKey = managementKey;
        URI base = URI.create(baseUrl);
        if (enabled && (key.length() < 32 || !"https".equalsIgnoreCase(base.getScheme())
                || base.getHost() == null || base.getUserInfo() != null
                || base.getQuery() != null || base.getFragment() != null
                || !(base.getPath().isEmpty() || "/".equals(base.getPath())))) {
            throw new IllegalStateException("Notification API requires an HTTPS base URL and a secure internal key");
        }
        this.base = base;
        this.endpoint = base.resolve("/internal/notifications/email");
        var factory = new SimpleClientHttpRequestFactory() {
            @Override protected void prepareConnection(java.net.HttpURLConnection connection, String method)
                    throws java.io.IOException {
                super.prepareConnection(connection, method);
                connection.setInstanceFollowRedirects(false);
            }
        };
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(25000);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public Object management(String path, Map<String,Object> payload) {
        if (managementKey.length()<32 || managementKey.equals(key) || !"https".equalsIgnoreCase(base.getScheme()) || base.getHost()==null || base.getUserInfo()!=null || base.getQuery()!=null || base.getFragment()!=null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"Notification management unavailable");
        try {
            var req=client.method(payload==null?org.springframework.http.HttpMethod.GET:org.springframework.http.HttpMethod.PUT).uri(base.resolve("/internal/notifications/"+path)).header("X-Notification-Management-Key",managementKey);
            if(payload!=null) req.contentType(MediaType.APPLICATION_JSON).body(payload);
            return req.retrieve().body(Object.class);
        } catch(org.springframework.web.client.RestClientResponseException e){
            int status=e.getStatusCode().value();
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification management upstream HTTP {}", status);
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatusCode.valueOf(status==400||status==403||status==409?status:503),"Notification management request failed");
        } catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification management transport failure: {} / {}",e.getClass().getSimpleName(),e.getCause()==null?"none":e.getCause().getClass().getSimpleName());throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"Notification management unavailable");}
    }
    @Value("${app.notification.queue-login-success:false}") private boolean queueLogin;
    public boolean isEnabled() { return enabled; }

    public void send(SimpleMailMessage mail, String eventType) {
        send(mail,eventType,java.util.UUID.randomUUID());
    }

    public void send(SimpleMailMessage mail, String eventType, java.util.UUID requestId) {
        java.util.Objects.requireNonNull(requestId);
        String[] recipients = mail.getTo();
        if (recipients == null || recipients.length != 1 || mail.getCc() != null
                || mail.getBcc() != null) {
            throw new MailSendException("Unsupported remote notification envelope");
        }
        try {
            if(queueLogin && "LOGIN_SUCCESS".equals(eventType)) {
                var response=client.post().uri(base.resolve("/internal/notifications/queue")).header("X-Notification-Key",key).contentType(MediaType.APPLICATION_JSON).body(Map.of("requestId",requestId.toString(),"email",new EmailRequest(recipients[0],mail.getSubject(),mail.getText(),eventType,mail.getReplyTo()))).retrieve().toEntity(Map.class);
                if(response.getStatusCode().value()!=202||response.getBody()==null||!"QUEUED".equals(response.getBody().get("status")))throw new MailSendException("Queue acceptance not confirmed");
                return;
            }
            var response = client.post().uri(endpoint)
                    .header("X-Notification-Key", key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new EmailRequest(recipients[0], mail.getSubject(), mail.getText(), eventType, mail.getReplyTo()))
                    .retrieve().toEntity(Map.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null
                    || !("SMTP_ACCEPTED".equals(response.getBody().get("status")) || ("LOGIN_SUCCESS".equals(eventType) && "SKIPPED".equals(response.getBody().get("status"))))) {
                throw new MailSendException("Notification API did not confirm SMTP acceptance");
            }
        } catch (RuntimeException ex) {
            // Do not propagate HTTP bodies, recipient addresses, OTPs or credentials into logs.
            throw new MailSendException("Remote notification delivery failed or outcome unknown");
        }
    }

    public record EmailRequest(String recipient, String subject, String body, String eventType, String replyTo) {
        @Override public String toString() { return "EmailRequest[redacted]"; }
    }
}
