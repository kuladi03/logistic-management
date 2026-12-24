package com.gl.user_service.kafka.event;

import java.util.UUID;

/** Describes a newly registered user using only fields safe for other services. */
public record UserCreatedEvent(
        UUID eventId,
        String eventType,
        UUID userId,
        String fullName,
        String email,
        String role
) {
}
