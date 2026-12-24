package com.gl.user_service.kafka.producer;

import com.gl.user_service.kafka.event.UserCreatedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/** Sends user lifecycle events to Kafka for other microservices to consume. */
@Service
public class UserEventProducer {
    // Spring Boot configures this template from the producer settings in application.yml.
    private final KafkaTemplate<String, UserCreatedEvent> kafkaTemplate;

    public UserEventProducer(KafkaTemplate<String, UserCreatedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /** Publish using userId as the key so events for one user retain partition ordering. */
    public CompletableFuture<SendResult<String, UserCreatedEvent>> publishUserCreated(UserCreatedEvent event) {
        return kafkaTemplate.send("user-created", event.userId().toString(), event);
    }
}
