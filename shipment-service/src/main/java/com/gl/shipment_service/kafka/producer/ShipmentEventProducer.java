package com.gl.shipment_service.kafka.producer;

import com.gl.shipment_service.kafka.event.ShipmentCreatedEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class ShipmentEventProducer {
    private final KafkaTemplate<String, ShipmentCreatedEvent> kafkaTemplate;

    public ShipmentEventProducer(KafkaTemplate<String, ShipmentCreatedEvent> kafkaTemplate){
        this.kafkaTemplate=kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, ShipmentCreatedEvent>> publishShipmentCreated(ShipmentCreatedEvent event){
        return kafkaTemplate.send(
                "shipment-created",
                event.shipmentId().toString(),
                event
        );
    }
}
