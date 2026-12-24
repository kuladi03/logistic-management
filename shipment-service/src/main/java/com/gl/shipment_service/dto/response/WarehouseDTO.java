package com.gl.shipment_service.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class WarehouseDTO {
    private UUID id;

    private String name;
    private Address address;
    private UUID managerId;
    private Status status;
    private int maxPackageCapacity;
    private int occupiedPackageCount;
    private int maxWeightCapacity;
    private int occupiedWeight;
    private boolean deleted;
    private Instant createdAt;
    private Instant updatedAt;
}
