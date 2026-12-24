package com.gl.warehouse_service.kafka.consumer;

import com.gl.warehouse_service.kafka.event.ShipmentCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Component
@Slf4j
public class ShipmentEventConsumer {

    @KafkaListener(topics = "shipment-created")
    public void consumeShipmentCreated(ShipmentCreatedEvent event){
        // The eventType also identifies shipment updates and removals published on this topic.
        log.info("Received shipment event. Type: {}", event.eventType());
        log.info("Event ID: {}", event.eventId());
        log.info("Shipment ID: {}", event.shipmentId());
        log.info("User ID: {}", event.userId());
        log.info("Status: {}", event.status());
    }
}
