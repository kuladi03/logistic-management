package com.gl.warehouse_service.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WarehouseUtilizationDTO {
    private double maxPackageCapacity;
    private double occupiedPackageCount;
    private double maxWeightCapacity;
    private double occupiedWeight;

    private double packageUtilization;
    private double weightUtilization;
}
