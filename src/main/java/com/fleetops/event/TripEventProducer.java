package com.fleetops.event;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

@ApplicationScoped
public class TripEventProducer {

    private static final Logger LOG = Logger.getLogger(TripEventProducer.class);

    @Channel("trip-events")
    Emitter<TripEvent> emitter;

    @Retry(maxRetries = 3, delay = 200)
    public void publish(Long organizationId, Long tripId, Long vehicleId, Long driverId, String type) {
        TripEvent event = TripEvent.of(organizationId, tripId, vehicleId, driverId, type);
        try {
            emitter.send(event);
        } catch (Exception e) {
            LOG.errorf(e, "Failed to publish trip event %s for trip %d; will retry", event.eventId(), tripId);
            throw e;
        }
    }
}
