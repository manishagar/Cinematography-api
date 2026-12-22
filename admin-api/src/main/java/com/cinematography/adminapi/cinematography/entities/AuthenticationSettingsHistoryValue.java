package com.cinematography.adminapi.cinematography.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.annotations.Immutable;
@Immutable
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "authentication_settings_history", schema = "dbo")
public class AuthenticationSettingsHistoryValue {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "authentication_settings_history_id_seq")
    @SequenceGenerator(name = "authentication_settings_history_id_seq", sequenceName = "authentication_settings_history_id_seq", schema = "dbo", allocationSize = 1)
    @Column(name = "history_id", nullable = false, columnDefinition = "bigint", updatable = false)
    private Long historyId;

    @Column(name = "settings_id", nullable = false, columnDefinition = "bigint", updatable = false)
    private Long settingsId;

    @Column(name = "previous_version", nullable = true, columnDefinition = "bigint", updatable = false)
    private Long previousVersion;

    @Column(name = "new_version", nullable = false, columnDefinition = "bigint", updatable = false)
    private Long newVersion;

    @Column(name = "snapshot_schema_version", nullable = false, columnDefinition = "int", updatable = false)
    private Integer snapshotSchemaVersion;

    @Column(name = "action_type", nullable = false, columnDefinition = "varchar(20)", updatable = false)
    private String actionType;

    @Column(name = "policy_category", nullable = false, columnDefinition = "varchar(50)", updatable = false)
    private String policyCategory;

    @Column(name = "previous_settings", nullable = true, columnDefinition = "nvarchar(max)", updatable = false)
    private String previousSettings;

    @Column(name = "new_settings", nullable = false, columnDefinition = "nvarchar(max)", updatable = false)
    private String newSettings;

    @Column(name = "changed_fields", nullable = true, columnDefinition = "nvarchar(max)", updatable = false)
    private String changedFields;

    @Column(name = "restored_from_version", nullable = true, columnDefinition = "bigint", updatable = false)
    private Long restoredFromVersion;

    @Column(name = "changed_by_user_id", nullable = true, columnDefinition = "bigint", updatable = false)
    private Long changedByUserId;

    @Column(name = "changed_by", nullable = false, columnDefinition = "varchar(50)", updatable = false)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, columnDefinition = "datetime2(6)", updatable = false)
    private LocalDateTime changedAt;

    @Column(name = "change_reason", nullable = false, columnDefinition = "nvarchar(500)", updatable = false)
    private String changeReason;

    @Column(name = "ip_address", nullable = true, columnDefinition = "varchar(45)", updatable = false)
    private String ipAddress;

    @Column(name = "user_agent", nullable = true, columnDefinition = "nvarchar(1000)", updatable = false)
    private String userAgent;

    @Column(name = "correlation_id", nullable = true, columnDefinition = "varchar(100)", updatable = false)
    private String correlationId;

}
