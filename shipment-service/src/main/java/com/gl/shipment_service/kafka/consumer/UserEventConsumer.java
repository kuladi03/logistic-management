package com.gl.shipment_service.kafka.consumer;

import com.gl.shipment_service.kafka.event.UserCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Receives user lifecycle events so shipment-service is connected to user-service asynchronously. */
@Component
@Slf4j
public class UserEventConsumer {

    /** Shipment-service records lifecycle changes for observability; it does not own user data. */
    @KafkaListener(topics = "user-created")
    public void consumeUserCreated(UserCreatedEvent event) {
        log.info("Received user event. Type: {}, Event ID: {}, User ID: {}, Role: {}",
                event.eventType(), event.eventId(), event.userId(), event.role());
    }
}
