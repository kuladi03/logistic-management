package com.gl.shipment_service.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Document(collection = "shipments")
@Getter
@Setter
public class Shipment {
    @Id
    private UUID id;
    private String trackingId;
    private UUID userId;
    private UUID originWarehouseId;

    private Receiver receiver;
    private Double weight;
    private Status status;
    private List<TrackingHistory> trackingHistory;

    private boolean deleted;

    private Instant createdAt;
    private Instant updatedAt;
}
