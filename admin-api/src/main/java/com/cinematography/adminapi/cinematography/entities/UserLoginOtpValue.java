package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@Entity
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Table(name = "user_login_otp")
public class UserLoginOtpValue extends AuditValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "otp_id")
    private Long otpId;

    @Column(name = "challenge_id",
            length = 36,
            nullable = false,
            unique = true)
    private String challengeId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @JsonIgnore
    @ToString.Exclude
    @Column(name = "otp_hash",
            length = 64,
            nullable = false)
    private String otpHash;

    @Column(name = "otp_channel",
            length = 10,
            nullable = false)
    private String otpChannel;

    @Column(name = "otp_purpose",
            length = 30,
            nullable = false)
    private String otpPurpose;

    @JsonIgnore
    @ToString.Exclude
    @Column(name = "destination_hash",
            length = 64,
            nullable = false)
    private String destinationHash;

    @Builder.Default
    @Column(name = "otp_status",
            length = 20,
            nullable = false)
    private String otpStatus = "PENDING";

    @Builder.Default
    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Builder.Default
    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts = 5;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "consumed_at")
    private LocalDateTime consumedAt;

    @Column(name = "otp_length")
    private Integer otpLength;

    @Column(name = "policy_version")
    private Long policyVersion;

    @Column(name = "resend_available_at")
    private LocalDateTime resendAvailableAt;

}