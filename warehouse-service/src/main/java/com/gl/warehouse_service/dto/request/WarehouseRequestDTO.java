package com.gl.warehouse_service.dto.request;

import com.gl.warehouse_service.entity.Address;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class WarehouseRequestDTO {
    private String name;
    private Address address;
    private int maxPackageCapacity;
    private int maxWeightCapacity;
    private UUID managerId;
}
