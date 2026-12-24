package com.gl.shipment_service.kafka.event;

import java.util.UUID;

/** Local event shape for user-created messages consumed by shipment-service. */
public record UserCreatedEvent(
        UUID eventId,
        String eventType,
        UUID userId,
        String fullName,
        String email,
        String role
) {
}
