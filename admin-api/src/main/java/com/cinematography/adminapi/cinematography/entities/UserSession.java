package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.*;
import com.cinematography.adminapi.cinematography.enums.*;

@Entity
@Table(name = "user_sessions", schema = "dbo")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class UserSession {
    @Id
    @Column(name = "session_id", length = 36, nullable = false)
    private String sessionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "login_method", length = 20, nullable = false)
    private LoginMethod loginMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_status", length = 20, nullable = false)
    private SessionStatus sessionStatus;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "nvarchar(1000)")
    private String userAgent;

    @Column(name = "login_at", nullable = false)
    private LocalDateTime loginAt;

    @Column(name = "last_activity_at", nullable = false)
    private LocalDateTime lastActivityAt;

    @Column(name = "idle_expires_at", nullable = false)
    private LocalDateTime idleExpiresAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "logout_at")
    private LocalDateTime logoutAt;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "revocation_reason", columnDefinition = "nvarchar(250)")
    private String revocationReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by", length = 50, nullable = false)
    private String createdBy;

    @Column(name = "modified_at")
    private LocalDateTime modifiedAt;

    @Column(name = "modified_by", length = 50)
    private String modifiedBy;

}
