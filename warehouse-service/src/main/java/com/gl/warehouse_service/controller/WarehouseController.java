package com.gl.warehouse_service.controller;

import com.gl.warehouse_service.dto.response.WarehouseDTO;
import com.gl.warehouse_service.dto.request.WarehouseRequestDTO;
import com.gl.warehouse_service.dto.request.WarehouseUpdateDTO;
import com.gl.warehouse_service.dto.response.WarehouseUtilizationDTO;
import com.gl.warehouse_service.entity.Status;
import com.gl.warehouse_service.service.WarehouseService;
import org.apache.coyote.Response;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;
    public WarehouseController(WarehouseService warehouseService){
        this.warehouseService=warehouseService;
    }
    @PostMapping("/")
    public ResponseEntity<WarehouseDTO> createWarehouse(@RequestBody WarehouseRequestDTO warehouseRequestDTO){
        return ResponseEntity.status(HttpStatus.CREATED).body(warehouseService.createWarehouse(warehouseRequestDTO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WarehouseDTO> getWarehouse(@PathVariable UUID id){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.getWarehouse(id));
    }

    @GetMapping("/")
    public ResponseEntity<List<WarehouseDTO>> getAllWarehouses(){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.getAllWarehouses());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> softDeleteWarehouse(@PathVariable UUID id){
        warehouseService.softDeleteWarehouse(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @DeleteMapping("/permanent/{id}")
    public ResponseEntity<Void> hardDeleteWarehouse(@PathVariable UUID id){
        warehouseService.hardDeleteWarehouse(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<WarehouseDTO> updateWarehouse(@PathVariable UUID id, @RequestBody WarehouseUpdateDTO warehouseUpdateDTO){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.updateWarehouse(id, warehouseUpdateDTO));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<Boolean> checkAvailability(@PathVariable UUID id, @RequestParam double weight){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.checkAvailability(id, weight));
    }

    @PutMapping("/{id}/reserve")
    public ResponseEntity<WarehouseDTO> reserveWarehouseCapacity(@PathVariable UUID id, @RequestParam double weight){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.reserveCapacity(id,weight));
    }

    @DeleteMapping("/{id}/decrease")
    public ResponseEntity<Void> decreaseWarehouseCapacity(@PathVariable UUID id, @RequestParam double weight){
        warehouseService.decreaseWarehouseCapacity(id,weight);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping
    Page<WarehouseDTO> getAllWarehouses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortOrder){
        return warehouseService.getAllWarehouse(page, size, status, sortBy, sortOrder);
    }

    @GetMapping("/utilization")
    public ResponseEntity<WarehouseUtilizationDTO> getWarehouseUtilization(){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.getWarehouseUtilization());
    }

    @GetMapping("/manager/{managerId}")
    public ResponseEntity<List<WarehouseDTO>> getWarehouseByManager(@PathVariable UUID managerId){
        return ResponseEntity.status(HttpStatus.OK).body(warehouseService.getWarehouseByManager(managerId));
    }
}

