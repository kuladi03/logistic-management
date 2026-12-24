package com.gl.warehouse_service;

import com.gl.warehouse_service.dto.request.WarehouseRequestDTO;
import com.gl.warehouse_service.dto.request.WarehouseUpdateDTO;
import com.gl.warehouse_service.dto.response.WarehouseDTO;
import com.gl.warehouse_service.dto.response.WarehouseUtilizationDTO;
import com.gl.warehouse_service.entity.Status;
import com.gl.warehouse_service.entity.Warehouse;
import com.gl.warehouse_service.exception.WarehouseNotFound;
import com.gl.warehouse_service.mapper.Mapper;
import com.gl.warehouse_service.repository.WarehouseRepository;
import com.gl.warehouse_service.service.WarehouseServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WarehouseServiceTest {
    @Mock
    private WarehouseRepository warehouseRepository;
    @InjectMocks
    private WarehouseServiceImpl warehouseService;
    @Mock
    private Mapper mapper;
    @Mock
    private MongoTemplate mongoTemplate;

    @Test
    void testCreateWarehouse() {
        // Arrange
        WarehouseRequestDTO request = new WarehouseRequestDTO();
        Warehouse warehouse = new Warehouse();
        WarehouseDTO expected = new WarehouseDTO();
        when(mapper.toEntity(request)).thenReturn(warehouse);
        when(warehouseRepository.save(warehouse)).thenReturn(warehouse);
        when(mapper.toDTO(warehouse)).thenReturn(expected);

        // Act
        WarehouseDTO result = warehouseService.createWarehouse(request);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertNotNull(warehouse.getId());
        assertEquals(0.0, warehouse.getOccupiedPackageCount());
        assertEquals(0.0, warehouse.getOccupiedWeight());
        assertEquals(Status.ACTIVE, warehouse.getStatus());
        assertNotNull(warehouse.getCreatedAt());
        assertEquals(warehouse.getCreatedAt(), warehouse.getUpdatedAt());

        // Verify
        verify(mapper).toEntity(request);
        verify(warehouseRepository).save(warehouse);
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testGetWarehouse() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        WarehouseDTO expected = new WarehouseDTO();
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));
        when(mapper.toDTO(warehouse)).thenReturn(expected);

        // Act
        WarehouseDTO result = warehouseService.getWarehouse(id);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);

        // Verify
        verify(warehouseRepository).findById(id);
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testGetWarehouse_NotFoundOrDeleted() {
        // Arrange
        UUID id = UUID.randomUUID();
        when(warehouseRepository.findById(id)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(WarehouseNotFound.class, () -> warehouseService.getWarehouse(id));

        // Verify
        verify(warehouseRepository).findById(id);
        verify(mapper, never()).toDTO(any());
    }

    @Test
    void testGetAllWarehouses() {
        // Arrange
        Warehouse activeWarehouse = new Warehouse();
        Warehouse deletedWarehouse = new Warehouse();
        deletedWarehouse.setDeleted(true);
        WarehouseDTO expected = new WarehouseDTO();
        when(warehouseRepository.findAll()).thenReturn(List.of(activeWarehouse, deletedWarehouse));
        when(mapper.toDTO(activeWarehouse)).thenReturn(expected);

        // Act
        List<WarehouseDTO> result = warehouseService.getAllWarehouses();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(expected, result.get(0));

        // Verify
        verify(warehouseRepository).findAll();
        verify(mapper).toDTO(activeWarehouse);
        verify(mapper, never()).toDTO(deletedWarehouse);
    }

    @Test
    void testSoftDeleteWarehouse() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));
        when(warehouseRepository.save(warehouse)).thenReturn(warehouse);

        // Act
        warehouseService.softDeleteWarehouse(id);

        // Assert
        assertTrue(warehouse.isDeleted());
        assertNotNull(warehouse.getUpdatedAt());

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository).save(warehouse);
    }

    @Test
    void testHardDeleteWarehouse() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setDeleted(true);
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));

        // Act
        warehouseService.hardDeleteWarehouse(id);

        // Assert
        assertTrue(warehouse.isDeleted());

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository).delete(warehouse);
    }

    @Test
    void testHardDeleteWarehouse_NotDeleted() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));

        // Act & Assert
        assertThrows(WarehouseNotFound.class, () -> warehouseService.hardDeleteWarehouse(id));

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository, never()).delete(any());
    }

    @Test
    void testHardDeleteWarehouse_NotFound() {
        // Arrange
        UUID id = UUID.randomUUID();
        when(warehouseRepository.findById(id)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(WarehouseNotFound.class, () -> warehouseService.hardDeleteWarehouse(id));

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository, never()).delete(any());
    }

    @Test
    void testUpdateWarehouse() {
        // Arrange
        UUID id = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        WarehouseUpdateDTO update = new WarehouseUpdateDTO();
        update.setName("Updated warehouse");
        update.setManagerId(managerId);
        update.setStatus(Status.INACTIVE);
        update.setMaxPackageCapacity(200);
        update.setMaxWeightCapacity(1500);
        WarehouseDTO expected = new WarehouseDTO();
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));
        when(warehouseRepository.save(warehouse)).thenReturn(warehouse);
        when(mapper.toDTO(warehouse)).thenReturn(expected);

        // Act
        WarehouseDTO result = warehouseService.updateWarehouse(id, update);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertEquals("Updated warehouse", warehouse.getName());
        assertEquals(managerId, warehouse.getManagerId());
        assertEquals(Status.INACTIVE, warehouse.getStatus());
        assertEquals(200.0, warehouse.getMaxPackageCapacity());
        assertEquals(1500.0, warehouse.getMaxWeightCapacity());
        assertNotNull(warehouse.getUpdatedAt());

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository).save(warehouse);
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testCheckAvailability_WhenCapacityIsAvailable() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setStatus(Status.ACTIVE);
        warehouse.setOccupiedPackageCount(2);
        warehouse.setMaxPackageCapacity(5);
        warehouse.setOccupiedWeight(30);
        warehouse.setMaxWeightCapacity(100);
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));

        // Act
        Boolean result = warehouseService.checkAvailability(id, 20);

        // Assert
        assertTrue(result);

        // Verify
        verify(warehouseRepository).findById(id);
    }

    @Test
    void testCheckAvailability_WhenWarehouseIsInactive() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setStatus(Status.INACTIVE);
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));

        // Act
        Boolean result = warehouseService.checkAvailability(id, 20);

        // Assert
        assertFalse(result);

        // Verify
        verify(warehouseRepository).findById(id);
    }

    @Test
    void testCheckAvailability_WhenCapacityIsExceeded() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setStatus(Status.ACTIVE);
        warehouse.setOccupiedPackageCount(5);
        warehouse.setMaxPackageCapacity(5);
        warehouse.setOccupiedWeight(30);
        warehouse.setMaxWeightCapacity(40);
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));

        // Act
        Boolean result = warehouseService.checkAvailability(id, 20);

        // Assert
        assertFalse(result);

        // Verify
        verify(warehouseRepository).findById(id);
    }

    @Test
    void testReserveCapacity() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setOccupiedPackageCount(2);
        warehouse.setOccupiedWeight(30);
        WarehouseDTO expected = new WarehouseDTO();
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));
        when(warehouseRepository.save(warehouse)).thenReturn(warehouse);
        when(mapper.toDTO(warehouse)).thenReturn(expected);

        // Act
        WarehouseDTO result = warehouseService.reserveCapacity(id, 15);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertEquals(3.0, warehouse.getOccupiedPackageCount());
        assertEquals(45.0, warehouse.getOccupiedWeight());
        assertNotNull(warehouse.getUpdatedAt());

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository).save(warehouse);
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testDecreaseWarehouseCapacity() {
        // Arrange
        UUID id = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        warehouse.setOccupiedPackageCount(3);
        warehouse.setOccupiedWeight(45);
        when(warehouseRepository.findById(id)).thenReturn(Optional.of(warehouse));
        when(warehouseRepository.save(warehouse)).thenReturn(warehouse);

        // Act
        warehouseService.decreaseWarehouseCapacity(id, 15);

        // Assert
        assertEquals(2.0, warehouse.getOccupiedPackageCount());
        assertEquals(30.0, warehouse.getOccupiedWeight());
        assertNotNull(warehouse.getUpdatedAt());

        // Verify
        verify(warehouseRepository).findById(id);
        verify(warehouseRepository).save(warehouse);
    }

    @Test
    void testGetAllWarehouse_WithStatus() {
        // Arrange
        int page = 0;
        int size = 10;
        Status status = Status.ACTIVE;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"));
        Warehouse warehouse = new Warehouse();
        WarehouseDTO warehouseDTO = new WarehouseDTO();
        Page<Warehouse> warehousePage = new PageImpl<>(List.of(warehouse), pageable, 1);
        when(warehouseRepository.findByStatusAndDeleted(status, false, pageable)).thenReturn(warehousePage);
        when(mapper.toDTO(warehouse)).thenReturn(warehouseDTO);

        // Act
        Page<WarehouseDTO> result = warehouseService.getAllWarehouse(page, size, status, "name", "ASC");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(warehouseDTO, result.getContent().get(0));

        // Verify
        verify(warehouseRepository).findByStatusAndDeleted(status, false, pageable);
        verify(warehouseRepository, never()).findByDeleted(anyBoolean(), any(Pageable.class));
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testGetAllWarehouse_WithoutStatus() {
        // Arrange
        int page = 0;
        int size = 10;
        Pageable pageable = PageRequest.of(page, size);
        Warehouse warehouse = new Warehouse();
        WarehouseDTO warehouseDTO = new WarehouseDTO();
        Page<Warehouse> warehousePage = new PageImpl<>(List.of(warehouse), pageable, 1);
        when(warehouseRepository.findByDeleted(false, pageable)).thenReturn(warehousePage);
        when(mapper.toDTO(warehouse)).thenReturn(warehouseDTO);

        // Act
        Page<WarehouseDTO> result = warehouseService.getAllWarehouse(page, size, null, null, null);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(warehouseDTO, result.getContent().get(0));

        // Verify
        verify(warehouseRepository).findByDeleted(false, pageable);
        verify(warehouseRepository, never()).findByStatusAndDeleted(any(), anyBoolean(), any(Pageable.class));
        verify(mapper).toDTO(warehouse);
    }

    @Test
    void testGetWarehouseUtilization_NoWarehouses() {
        // Arrange
        AggregationResults<WarehouseUtilizationDTO> aggregationResults = mock(AggregationResults.class);
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Warehouse.class), eq(WarehouseUtilizationDTO.class)))
                .thenReturn(aggregationResults);
        when(aggregationResults.getUniqueMappedResult()).thenReturn(null);

        // Act
        WarehouseUtilizationDTO result = warehouseService.getWarehouseUtilization();

        // Assert
        assertNotNull(result);
        assertEquals(0.0, result.getPackageUtilization());
        assertEquals(0.0, result.getWeightUtilization());

        // Verify
        verify(mongoTemplate).aggregate(any(Aggregation.class), eq(Warehouse.class), eq(WarehouseUtilizationDTO.class));
    }

    @Test
    void testGetWarehouseUtilization_CalculatesPercentages() {
        // Arrange
        WarehouseUtilizationDTO utilization = new WarehouseUtilizationDTO();
        utilization.setMaxPackageCapacity(100);
        utilization.setOccupiedPackageCount(25);
        utilization.setMaxWeightCapacity(1000);
        utilization.setOccupiedWeight(400);
        AggregationResults<WarehouseUtilizationDTO> aggregationResults = mock(AggregationResults.class);
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(Warehouse.class), eq(WarehouseUtilizationDTO.class)))
                .thenReturn(aggregationResults);
        when(aggregationResults.getUniqueMappedResult()).thenReturn(utilization);

        // Act
        WarehouseUtilizationDTO result = warehouseService.getWarehouseUtilization();

        // Assert
        assertEquals(25.0, result.getPackageUtilization());
        assertEquals(40.0, result.getWeightUtilization());

        // Verify
        verify(mongoTemplate).aggregate(any(Aggregation.class), eq(Warehouse.class), eq(WarehouseUtilizationDTO.class));
    }

    @Test
    void testGetWarehouseByManager() {
        // Arrange
        UUID managerId = UUID.randomUUID();
        Warehouse warehouse = new Warehouse();
        WarehouseDTO warehouseDTO = new WarehouseDTO();
        when(warehouseRepository.findByManagerIdAndDeleted(managerId, false)).thenReturn(List.of(warehouse));
        when(mapper.toDTO(warehouse)).thenReturn(warehouseDTO);

        // Act
        List<WarehouseDTO> result = warehouseService.getWarehouseByManager(managerId);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(warehouseDTO, result.get(0));

        // Verify
        verify(warehouseRepository).findByManagerIdAndDeleted(managerId, false);
        verify(mapper).toDTO(warehouse);
    }
}
