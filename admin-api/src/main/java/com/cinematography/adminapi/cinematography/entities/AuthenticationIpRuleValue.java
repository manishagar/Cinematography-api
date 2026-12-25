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
@Table(name = "authentication_ip_rules", schema = "dbo")
public class AuthenticationIpRuleValue {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "authentication_ip_rules_id_seq")
    @SequenceGenerator(name = "authentication_ip_rules_id_seq", sequenceName = "authentication_ip_rules_id_seq", schema = "dbo", allocationSize = 1)
    @Column(name = "rule_id", nullable = false, columnDefinition = "bigint")
    private Long ruleId;

    @Column(name = "settings_id", nullable = false, columnDefinition = "bigint")
    private Long settingsId;

    @Version
    @Column(name = "rule_version", nullable = false, columnDefinition = "bigint")
    private Long ruleVersion;

    @Column(name = "rule_name", nullable = false, columnDefinition = "nvarchar(100)")
    private String ruleName;

    @Column(name = "rule_type", nullable = false, columnDefinition = "varchar(10)")
    private String ruleType;

    @Column(name = "ip_version", nullable = false, columnDefinition = "tinyint")
    private Short ipVersion;

    @Column(name = "ip_address", nullable = false, columnDefinition = "varchar(45)")
    private String ipAddress;

    @Column(name = "network_address", nullable = false, columnDefinition = "varbinary(16)")
    private byte[] networkAddress;

    @Column(name = "prefix_length", nullable = false, columnDefinition = "tinyint")
    private Short prefixLength;

    @Column(name = "priority", nullable = false, columnDefinition = "int")
    private Integer priority;

    @Column(name = "active", nullable = false, columnDefinition = "bit")
    private Boolean active;

    @Column(name = "starts_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = true, columnDefinition = "datetime2(6)")
    private LocalDateTime endsAt;

    @Column(name = "description", nullable = true, columnDefinition = "nvarchar(500)")
    private String description;

    @Column(name = "change_reason", nullable = false, columnDefinition = "nvarchar(500)")
    private String changeReason;

    @Column(name = "created_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime createdAt;

    @Column(name = "created_by", nullable = false, columnDefinition = "varchar(50)")
    private String createdBy;

    @Column(name = "modified_at", nullable = false, columnDefinition = "datetime2(6)")
    private LocalDateTime modifiedAt;

    @Column(name = "modified_by", nullable = false, columnDefinition = "varchar(50)")
    private String modifiedBy;

}
