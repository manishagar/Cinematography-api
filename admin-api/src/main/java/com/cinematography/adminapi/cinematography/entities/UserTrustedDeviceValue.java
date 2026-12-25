package com.cinematography.adminapi.cinematography.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "user_trusted_devices", schema = "dbo")
public class UserTrustedDeviceValue {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "trusted_device_id", nullable = false, columnDefinition = "bigint")
    private Long trustedDeviceId;

    @Column(name = "user_id", nullable = false, columnDefinition = "bigint")
    private Long userId;

    @Column(name = "device_name", nullable = false, columnDefinition = "nvarchar(150)")
    private String deviceName;

    @JsonIgnore
    @ToString.Exclude
    @Column(name = "device_hash", nullable = false, columnDefinition = "char(64)")
    private String deviceHash;

    @JsonIgnore
    @ToString.Exclude
    @Column(name = "trust_token_hash", nullable = false, columnDefinition = "char(64)")
    private String trustTokenHash;

    @Column(name = "trusted_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime trustedAt;

    @Column(name = "trust_expires_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime trustExpiresAt;

    @Column(name = "last_used_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime lastUsedAt;

    @Column(name = "ip_address", nullable = true, columnDefinition = "varchar(45)")
    private String ipAddress;

    @Column(name = "user_agent", nullable = true, columnDefinition = "nvarchar(1000)")
    private String userAgent;

    @Column(name = "revoked_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime revokedAt;

    @Column(name = "revoked_by", nullable = true, columnDefinition = "bigint")
    private Long revokedBy;

    @Column(name = "revocation_reason", nullable = true, columnDefinition = "nvarchar(500)")
    private String revocationReason;

    @Column(name = "created_by", nullable = false, columnDefinition = "varchar(50)")
    private String createdBy;

}
