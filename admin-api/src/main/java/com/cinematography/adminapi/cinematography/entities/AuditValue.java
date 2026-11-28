package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;


import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@MappedSuperclass
public abstract class AuditValue {
      @Column(
            name = "created_by",
            nullable = false,
            updatable = false)
    private String createdBy;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "modified_by")
    private String modifiedBy;

    @Column(name = "modified_at")
    private LocalDateTime modifiedAt;
}
