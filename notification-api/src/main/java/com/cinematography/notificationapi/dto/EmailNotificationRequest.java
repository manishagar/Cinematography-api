package com.cinematography.notificationapi.dto;
import jakarta.validation.constraints.*;
public record EmailNotificationRequest(@NotBlank @Email @Size(max=254) String recipient,
 @NotBlank @Size(max=200) @Pattern(regexp="[^\\r\\n]+") String subject,
 @NotBlank @Size(max=20000) String body,
 @NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{0,49}") String eventType,
 @Email @Size(max=254) @Pattern(regexp="[^\\r\\n]+") String replyTo) {
 @Override public String toString() { return "EmailNotificationRequest[redacted]"; }
}
