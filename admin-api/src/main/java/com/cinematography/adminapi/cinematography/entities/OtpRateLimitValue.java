package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;

import com.cinematography.adminapi.cinematography.enums.OtpRateLimitType;

import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@Entity
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Table(
    name = "otp_rate_limits",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "UQ_otp_rate_limits_type_key",
            columnNames = {"limit_type", "key_hash"}
        )
    }
)
public class OtpRateLimitValue extends AuditValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rate_limit_id")
    private Long rateLimitId;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "limit_type",
        length = 30,
        nullable = false
    )
    private OtpRateLimitType limitType;

    @ToString.Exclude
    @Column(
        name = "key_hash",
        length = 64,
        nullable = false
    )
    private String keyHash;

    @Builder.Default
    @Column(
        name = "request_count",
        nullable = false
    )
    private Integer requestCount = 0;

    @Column(
        name = "window_start",
        nullable = false
    )
    private LocalDateTime windowStart;

    @Column(
        name = "expires_at",
        nullable = false
    )
    private LocalDateTime expiresAt;
}