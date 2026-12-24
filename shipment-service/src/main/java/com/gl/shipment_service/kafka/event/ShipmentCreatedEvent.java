package com.gl.shipment_service.kafka.event;

import com.gl.shipment_service.entity.Status;

import java.util.UUID;

public record ShipmentCreatedEvent(
        UUID eventId,
        String eventType,
        UUID shipmentId,
        UUID userId,
        Status status
) {
}
