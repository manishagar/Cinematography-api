package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.*;
import com.cinematography.adminapi.cinematography.enums.*;

@Entity
@Table(name = "user_session_audit", schema = "dbo")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class UserSessionAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "session_id", length = 36)
    private String sessionId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", length = 50)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name = "login_method", length = 20)
    private LoginMethod loginMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", length = 40, nullable = false)
    private SessionAuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_status", length = 20, nullable = false)
    private SessionAuditStatus actionStatus;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "nvarchar(1000)")
    private String userAgent;

    @Column(name = "description", columnDefinition = "nvarchar(500)")
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by", length = 50, nullable = false)
    private String createdBy;

}
