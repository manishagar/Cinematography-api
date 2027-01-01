package com.cinematography.adminapi.cinematography.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    @org.springframework.beans.factory.annotation.Autowired private com.cinematography.adminapi.cinematography.service.Phase7MailTracking phase7Tracking;
    private final String fromEmail;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromEmail) {

        this.mailSender = mailSender;
        this.fromEmail = fromEmail;
    }

    public void sendPasswordChangedEmail(
            String email,
            String name,
            String username) {

        String subject =
                "Shree Vani - Password Changed Successfully";

        String message = """
                Dear %s,

                Your Shree Vani account password
                has been changed successfully.

                Username: %s

                If you made this change, no further
                action is required.

                If you did not change your password,
                please contact the administrator immediately.

                Regards,
                Shree Vani Team
                """.formatted(name, username);

        sendEmail(email, subject, message);
    }

    public void sendLoginOtpEmail(
            String email,
            String name,
            String otp,
            int expiryMinutes) {

        String subject =
                "Shree Vani - Login Verification Code";

        String message = """
                Dear %s,

                Your One-Time Password (OTP) is:

                %s

                This OTP is valid for %d minutes.

                Do not share this OTP with anyone.

                If you did not request this OTP,
                please ignore this email.

                Regards,
                Shree Vani Team
                """.formatted(name, otp, expiryMinutes);

        sendEmail(email, subject, message);
    }

    private void sendEmail(
            String email,
            String subject,
            String message) {

        SimpleMailMessage mail = new SimpleMailMessage();

        mail.setFrom(fromEmail);
        mail.setTo(email);
        mail.setSubject(subject);
        mail.setText(message);

        phase7Tracking.send(mailSender, mail, "ACCOUNT_EMAIL");
    }
}