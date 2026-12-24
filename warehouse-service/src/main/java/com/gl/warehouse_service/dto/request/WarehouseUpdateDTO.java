package com.gl.warehouse_service.dto.request;

import com.gl.warehouse_service.entity.Address;
import com.gl.warehouse_service.entity.Status;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class WarehouseUpdateDTO {
    private String name;
    private Address address;
    private UUID managerId;
    private Status status;
    private Integer maxWeightCapacity;
    private Integer maxPackageCapacity;
}
