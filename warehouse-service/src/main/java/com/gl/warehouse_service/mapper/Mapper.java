package com.gl.warehouse_service.mapper;

import com.gl.warehouse_service.dto.response.WarehouseDTO;
import com.gl.warehouse_service.dto.request.WarehouseRequestDTO;
import com.gl.warehouse_service.entity.Warehouse;
import org.springframework.stereotype.Component;

@Component
public class Mapper {
    public Warehouse toEntity(WarehouseRequestDTO warehouseRequestDTO){
        Warehouse warehouse = new Warehouse();
        warehouse.setName(warehouseRequestDTO.getName());
        warehouse.setAddress(warehouseRequestDTO.getAddress());
        warehouse.setMaxPackageCapacity(warehouseRequestDTO.getMaxPackageCapacity());
        warehouse.setMaxWeightCapacity(warehouseRequestDTO.getMaxWeightCapacity());
        warehouse.setManagerId(warehouseRequestDTO.getManagerId());

        return warehouse;
    }

    public WarehouseDTO toDTO(Warehouse warehouse){
        WarehouseDTO warehouseDTO = new WarehouseDTO();
        warehouseDTO.setId(warehouse.getId());
        warehouseDTO.setName(warehouse.getName());
        warehouseDTO.setAddress(warehouse.getAddress());
        warehouseDTO.setStatus(warehouse.getStatus());
        warehouseDTO.setManagerId(warehouse.getManagerId());
        warehouseDTO.setCreatedAt(warehouse.getCreatedAt());
        warehouseDTO.setOccupiedPackageCount(warehouse.getOccupiedPackageCount());
        warehouseDTO.setOccupiedWeight(warehouse.getOccupiedWeight());
        warehouseDTO.setUpdatedAt(warehouse.getUpdatedAt());
        warehouseDTO.setMaxPackageCapacity(warehouse.getMaxPackageCapacity());
        warehouseDTO.setMaxWeightCapacity(warehouse.getMaxWeightCapacity());
        return warehouseDTO;
    }
}
