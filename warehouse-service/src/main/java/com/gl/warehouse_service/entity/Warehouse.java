package com.gl.warehouse_service.entity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "warehouses")
@Getter
@Setter
public class Warehouse {
    @Id
    private UUID id;

    private String name;
    private Address address;
    private double maxPackageCapacity;
    private double occupiedPackageCount;
    private double maxWeightCapacity;
    private double occupiedWeight;
    private UUID managerId;
    private Status status;
    private boolean deleted;
    private Instant createdAt;
    private Instant updatedAt;
}
