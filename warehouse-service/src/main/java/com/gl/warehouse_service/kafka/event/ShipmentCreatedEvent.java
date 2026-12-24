package com.gl.warehouse_service.kafka.event;

import java.util.UUID;

public record ShipmentCreatedEvent(
        UUID eventId,
        String eventType,
        UUID shipmentId,
        UUID userId,
        String status
) {
}
