package com.fleetops.audit;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @Column(name = "user_id")
    public Long userId;

    @Column(nullable = false)
    public String action;

    @Column(name = "entity_type", nullable = false)
    public String entityType;

    @Column(name = "entity_id")
    public Long entityId;

    @Lob
    public String details;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
