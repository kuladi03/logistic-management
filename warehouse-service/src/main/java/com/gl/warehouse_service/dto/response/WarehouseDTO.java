package com.gl.warehouse_service.dto.response;

import com.gl.warehouse_service.entity.Address;
import com.gl.warehouse_service.entity.Status;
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
    private double maxPackageCapacity;
    private double occupiedPackageCount;
    private double maxWeightCapacity;
    private double occupiedWeight;
    private boolean deleted;
    private Instant createdAt;
    private Instant updatedAt;
}
