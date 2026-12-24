package com.gl.warehouse_service.service;

import com.gl.warehouse_service.dto.response.WarehouseDTO;
import com.gl.warehouse_service.dto.request.WarehouseRequestDTO;
import com.gl.warehouse_service.dto.request.WarehouseUpdateDTO;
import com.gl.warehouse_service.dto.response.WarehouseUtilizationDTO;
import com.gl.warehouse_service.entity.Status;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public interface WarehouseService {
    WarehouseDTO createWarehouse(WarehouseRequestDTO warehouseRequestDTO);

    WarehouseDTO getWarehouse(UUID id);

    List<WarehouseDTO> getAllWarehouses();

    void softDeleteWarehouse(UUID id);

    void hardDeleteWarehouse(UUID id);

    WarehouseDTO updateWarehouse(UUID id, WarehouseUpdateDTO warehouseUpdateDTO);

    Boolean checkAvailability(UUID id, double weight);

    WarehouseDTO reserveCapacity(UUID id, double weight);

    void decreaseWarehouseCapacity(UUID id, double weight);

    Page<WarehouseDTO> getAllWarehouse(int page, int size, Status status, String sortBy, String sortOrder);

    WarehouseUtilizationDTO getWarehouseUtilization();

    List<WarehouseDTO> getWarehouseByManager(UUID managerId);
}
