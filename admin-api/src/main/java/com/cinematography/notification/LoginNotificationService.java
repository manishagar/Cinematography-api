package com.cinematography.notification;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j 
public class LoginNotificationService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("dd MMM yyyy, hh:mm:ss a z")
            .withZone(ZoneId.of("Asia/Kolkata"));

    private final JavaMailSender mailSender;
    @org.springframework.beans.factory.annotation.Autowired private com.cinematography.adminapi.cinematography.service.Phase7MailTracking phase7Tracking;
    private final String fromAddress;

    public LoginNotificationService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromAddress) {

        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Async("loginMailExecutor")
    public void sendLoginSuccessEmail(
            String recipientEmail,
            String username,
            Instant loginTime) {

        if (!StringUtils.hasText(recipientEmail)) {
            log.warn(
                    "Login notification skipped: email missing for user '{}'",
                    username);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setFrom(fromAddress);
            message.setTo(recipientEmail);
            message.setSubject("Shree Vani - Successful Login");

            message.setText(
                    "Hello " + username + ",\n\n"
                            + "You have logged in successfully "
                            + "to the Shree Vani Admin Portal.\n\n"
                            + "Login time: "
                            + FORMATTER.format(loginTime) + "\n\n"
                            + "If this was not you, please change "
                            + "your password and contact support.\n\n"
                            + "Regards,\n"
                            + "Shree Vani Team");

            // Stable for repeated submission of the same recipient/user/login instant.
            String identity = java.util.Base64.getEncoder().encodeToString(username.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    + ":" + java.util.Base64.getEncoder().encodeToString(recipientEmail.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    + ":" + loginTime.toString();
            java.util.UUID requestId = java.util.UUID.nameUUIDFromBytes(("LOGIN_SUCCESS:v1:" + identity).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            phase7Tracking.send(mailSender, message, "LOGIN_SUCCESS", requestId);

        } catch (Exception ex) {
            // Login remains successful if email delivery fails.
            log.error(
                    "Unable to send login notification for user '{}'",
                    username,
                    ex);
        }
    }

    @Async("loginMailExecutor")
    public void sendSecurityAlert(
            String email,
            String username,
            String type,
            Instant time) {

        String detail = switch (type) {
            case "PASSWORD_LOCKED" ->
                "Password login was temporarily locked after repeated incorrect passwords.";
            case "OTP_BLOCKED" ->
                "An email OTP challenge was blocked after repeated incorrect codes.";
            case "NEW_LOGIN" ->
                "A successful login used an unrecognized IP/browser combination.";
            default ->
                "An account security event occurred.";
        };

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(email);
            message.setSubject("Shree Vani - Account Security Alert");
            message.setText(
                    "Hello " + username + ",\n\n"
                            + detail + "\nTime: " + FORMATTER.format(time)
                            + "\nIf this was not you, review your account security and active sessions.");
            phase7Tracking.send(mailSender, message, "SECURITY_ALERT");
        } catch (Exception ex) {
            log.warn("Security alert delivery failed for user '{}'", username, ex);
        }
    }
}