package com.gl.warehouse_service.service;

import com.gl.warehouse_service.dto.response.WarehouseDTO;
import com.gl.warehouse_service.dto.request.WarehouseRequestDTO;
import com.gl.warehouse_service.dto.request.WarehouseUpdateDTO;
import com.gl.warehouse_service.dto.response.WarehouseUtilizationDTO;
import com.gl.warehouse_service.entity.Status;
import com.gl.warehouse_service.entity.Warehouse;
import com.gl.warehouse_service.exception.WarehouseNotFound;
import com.gl.warehouse_service.mapper.Mapper;
import com.gl.warehouse_service.repository.WarehouseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WarehouseServiceImpl implements WarehouseService {
    private final Mapper mapper;
    private final WarehouseRepository warehouseRepository;
    private final MongoTemplate mongoTemplate;

    public WarehouseServiceImpl(Mapper mapper, WarehouseRepository warehouseRepository, MongoTemplate mongoTemplate){
        this.mapper = mapper;
        this.warehouseRepository = warehouseRepository;
        this.mongoTemplate=mongoTemplate;
    }

    @Override
    public WarehouseDTO createWarehouse(WarehouseRequestDTO warehouseRequestDTO) {
        Warehouse warehouse = mapper.toEntity(warehouseRequestDTO);
        warehouse.setId(UUID.randomUUID());
        warehouse.setOccupiedPackageCount(0);
        warehouse.setOccupiedWeight(0);
        Instant time = Instant.now();
        warehouse.setCreatedAt(time);
        warehouse.setUpdatedAt(time);
        warehouse.setStatus(Status.ACTIVE);
        return mapper.toDTO(warehouseRepository.save(warehouse));
    }

    @Override
    public WarehouseDTO getWarehouse(UUID id) {
        return mapper.toDTO(findActiveWarehouse(id));
    }

    @Override
    public List<WarehouseDTO> getAllWarehouses() {
        List<Warehouse> warehouses = warehouseRepository.findAll();
        return warehouses
                .stream()
                .filter(warehouse -> !warehouse.isDeleted())
                .map(warehouse -> mapper.toDTO(warehouse))
                .toList();
    }

    @Override
    public void softDeleteWarehouse(UUID id) {
        Warehouse warehouse = findActiveWarehouse(id);
        warehouse.setDeleted(true);
        warehouse.setUpdatedAt(Instant.now());
        warehouseRepository.save(warehouse);
    }

    @Override
    public void hardDeleteWarehouse(UUID id) {
        Warehouse warehouse = warehouseRepository
                .findById(id)
                .orElseThrow(() -> new WarehouseNotFound("Warehouse with id : " + id + "not found."));

        if(warehouse.isDeleted()) {
            warehouseRepository.delete(warehouse);
        }
        else {
            throw new WarehouseNotFound("Warehouse with id : " + id + "not found.");
        }

    }

    @Override
    public WarehouseDTO updateWarehouse(UUID id, WarehouseUpdateDTO warehouseUpdateDTO) {
        Warehouse warehouse = findActiveWarehouse(id);
        if(warehouseUpdateDTO.getName() != null){
            warehouse.setName(warehouseUpdateDTO.getName());
        }

        if(warehouseUpdateDTO.getAddress() != null){
            warehouse.setAddress(warehouseUpdateDTO.getAddress());
        }

        if(warehouseUpdateDTO.getManagerId() != null){
            warehouse.setManagerId(warehouseUpdateDTO.getManagerId());
        }

        if(warehouseUpdateDTO.getStatus() != null){
            warehouse.setStatus(warehouseUpdateDTO.getStatus());
        }

        if (warehouseUpdateDTO.getMaxWeightCapacity() != null) {
            warehouse.setMaxWeightCapacity(
                    warehouseUpdateDTO.getMaxWeightCapacity()
            );
        }

        if (warehouseUpdateDTO.getMaxPackageCapacity() != null) {
            warehouse.setMaxPackageCapacity(
                    warehouseUpdateDTO.getMaxPackageCapacity()
            );
        }
        warehouse.setUpdatedAt(Instant.now());
        return mapper.toDTO(warehouseRepository.save(warehouse));
    }

    @Override
    public Boolean checkAvailability(UUID id, double weight) {
        Warehouse warehouse = findActiveWarehouse(id);

        if(warehouse.getStatus() != Status.ACTIVE) return false;

        boolean packageCapacityAvailability = warehouse.getOccupiedPackageCount() < warehouse.getMaxPackageCapacity();
        boolean packageWeightAvailability = warehouse.getOccupiedWeight() + weight <= warehouse.getMaxWeightCapacity();

        return packageCapacityAvailability && packageWeightAvailability;
    }

    @Override
    public WarehouseDTO reserveCapacity(UUID id, double weight) {
        Warehouse warehouse = findActiveWarehouse(id);
        warehouse.setOccupiedPackageCount(warehouse.getOccupiedPackageCount() + 1);
        warehouse.setOccupiedWeight(warehouse.getOccupiedWeight()+weight);

        warehouse.setUpdatedAt(Instant.now());
        warehouseRepository.save(warehouse);
        return mapper.toDTO(warehouse);
    }

    @Override
    public void decreaseWarehouseCapacity(UUID id, double weight) {
        Warehouse warehouse = findActiveWarehouse(id);

        warehouse.setOccupiedPackageCount(
                warehouse.getOccupiedPackageCount()-1
        );

        warehouse.setOccupiedWeight(
                warehouse.getOccupiedWeight()-weight
        );

        warehouse.setUpdatedAt(Instant.now());

        warehouseRepository.save(warehouse);
    }

    @Override
    public Page<WarehouseDTO> getAllWarehouse(int page, int size, Status status, String sortBy, String sortOrder) {
        Sort sort = Sort.unsorted();
        if(sortBy != null && !sortBy.isBlank()){
            Sort.Direction sortDirection =
                    "ASC".equalsIgnoreCase(sortOrder) ? Sort.Direction.ASC : Sort.Direction.DESC;

            sort = Sort.by(sortDirection, sortBy);
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                sort
        );

        Page<Warehouse> warehousePage = null;
        if(status != null){
            warehousePage = warehouseRepository.findByStatusAndDeleted(status,false,pageable);
        } else {
            warehousePage = warehouseRepository.findByDeleted(false, pageable);
        }
        return warehousePage
                .map(warehouse -> mapper.toDTO(warehouse));
    }

    private Warehouse findActiveWarehouse(UUID id){
        return warehouseRepository
                .findById(id)
                .filter(warehouse -> !warehouse.isDeleted())
                .orElseThrow(() -> new WarehouseNotFound("Warehouse with id : " + id + " not found."));
    }

    public WarehouseUtilizationDTO getWarehouseUtilization(){
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(
                        Criteria.where("deleted").is(false)
                                .and("status").is(Status.ACTIVE)
                ),

                Aggregation.group()
                        .sum("maxPackageCapacity")
                        .as("maxPackageCapacity")

                        .sum("maxWeightCapacity")
                        .as("maxWeightCapacity")

                        .sum("occupiedPackageCount")
                        .as("occupiedPackageCount")

                        .sum("occupiedWeight")
                        .as("occupiedWeight")
        );

        WarehouseUtilizationDTO result = mongoTemplate.aggregate(
                aggregation,
                Warehouse.class,
                WarehouseUtilizationDTO.class).getUniqueMappedResult();

        if(result == null) return new WarehouseUtilizationDTO();

        double packageUtilization = result.getMaxPackageCapacity() == 0
                ? 0
                : (result.getOccupiedPackageCount() / result.getMaxPackageCapacity()) * 100;

        double weightUtilization = result.getMaxWeightCapacity() == 0
                ? 0
                : (result.getOccupiedWeight() / result.getMaxWeightCapacity()) * 100;

        result.setPackageUtilization(
                Math.round(packageUtilization * 100.0) / 100.0
        );

        result.setWeightUtilization(
                Math.round(weightUtilization * 100.0) / 100.0
        );

        return result;
    }

    @Override
    public List<WarehouseDTO> getWarehouseByManager(UUID managerId) {
        List<Warehouse> warehouseList = warehouseRepository.findByManagerIdAndDeleted(managerId, false);
        return warehouseList.stream()
                .map(warehouse -> mapper.toDTO(warehouse))
                .toList();
    }
}
