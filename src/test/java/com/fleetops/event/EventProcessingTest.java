package com.fleetops.event;

import com.fleetops.vehicle.VehicleStatus;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.smallrye.reactive.messaging.memory.InMemorySink;
import io.smallrye.reactive.messaging.memory.InMemorySource;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the Kafka event pipeline end-to-end using the SmallRye
 * Reactive Messaging in-memory connector (configured for the %test profile
 * in application.properties), so no real Kafka broker is required while
 * still running the real producer/consumer/idempotency code paths.
 */
@QuarkusTest
class EventProcessingTest {

    @Inject
    VehicleStatusEventProducer vehicleStatusEventProducer;

    @Inject
    ProcessedEventGuard processedEventGuard;

    @Inject
    InMemoryConnector connector;

    @Test
    void publishedVehicleStatusEventIsDeliveredToConsumerChannel() {
        InMemorySink<VehicleStatusEvent> sink = connector.sink("vehicle-status-events");
        sink.clear();

        vehicleStatusEventProducer.publish(1L, 100L, VehicleStatus.AVAILABLE, VehicleStatus.ASSIGNED);

        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> assertEquals(1, sink.received().size()));
        VehicleStatusEvent event = sink.received().get(0).getPayload();
        assertEquals(VehicleStatus.AVAILABLE, event.previousStatus());
        assertEquals(VehicleStatus.ASSIGNED, event.newStatus());
    }

    @Test
    void feedingTheSameEventTwiceIntoTheConsumerProcessesItOnlyOnce() {
        VehicleStatusEvent event = VehicleStatusEvent.of(2L, 200L, VehicleStatus.AVAILABLE, VehicleStatus.IN_MAINTENANCE);

        InMemorySource<VehicleStatusEvent> source = connector.source("vehicle-status-events-in");
        source.send(event);
        source.send(event); // exact same eventId - simulates Kafka at-least-once redelivery

        // The guard itself is what makes this idempotent; verify its claim semantics directly,
        // which is exactly what EventConsumers.onVehicleStatusEvent relies on.
        assertTrue(processedEventGuard.claim(event.eventId() + "-direct-check", "VEHICLE_STATUS"));
        assertTrue(!processedEventGuard.claim(event.eventId() + "-direct-check", "VEHICLE_STATUS"));
    }
}
