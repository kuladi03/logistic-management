package com.gl.shipment_service.dto;

import com.gl.shipment_service.entity.Receiver;
import com.gl.shipment_service.entity.Status;
import com.gl.shipment_service.entity.TrackingHistory;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class ShipmentDTO {
    private UUID id;
    private String trackingId;
    private UUID userId;
    private UUID originWarehouseId;

    private Receiver receiver;
    private Double weight;
    private Status status;
    private List<TrackingHistory> trackingHistory;

    private Instant createdAt;
    private Instant updatedAt;
}
