package com.fleetops.event;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.hibernate.exception.ConstraintViolationException;

/**
 * Guards consumer handlers against duplicate delivery. Kafka's at-least-once
 * semantics mean the same message can arrive more than once (consumer restart,
 * rebalance, retry); this makes "already handled" a safe, idempotent no-op
 * instead of double-applying side effects.
 */
@ApplicationScoped
public class ProcessedEventGuard {

    @Inject
    ProcessedEventRepository repository;

    /**
     * Attempts to claim this event id. Returns true if this is the first time
     * it has been seen (caller should process it), false if it was already
     * processed (caller should skip it).
     */
    @Transactional
    public boolean claim(String eventId, String eventType) {
        if (repository.find("eventId", eventId).firstResultOptional().isPresent()) {
            return false;
        }
        try {
            ProcessedEvent entity = new ProcessedEvent();
            entity.eventId = eventId;
            entity.eventType = eventType;
            repository.persist(entity);
            repository.flush();
            return true;
        } catch (ConstraintViolationException raceLost) {
            // Another consumer instance claimed it concurrently - safe to skip.
            return false;
        }
    }
}
