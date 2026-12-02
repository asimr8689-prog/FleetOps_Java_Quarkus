package com.fleetops.event;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

/** One row per successfully processed Kafka event id, used to make consumers idempotent. */
@Entity
@Table(name = "processed_events")
public class ProcessedEvent extends PanacheEntity {

    @Column(name = "event_id", nullable = false, unique = true)
    public String eventId;

    @Column(name = "event_type", nullable = false)
    public String eventType;

    @Column(name = "processed_at", nullable = false)
    public Instant processedAt = Instant.now();
}
