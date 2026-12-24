package com.gl.shipment_service;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentRequestDTO;
import com.gl.shipment_service.dto.request.ShipmentStatusUpdateDTO;
import com.gl.shipment_service.dto.request.ShipmentUpdateDTO;
import com.gl.shipment_service.dto.response.ShipmentSummaryDTO;
import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.entity.Receiver;
import com.gl.shipment_service.entity.Shipment;
import com.gl.shipment_service.entity.Status;
import com.gl.shipment_service.exception.ShipmentNotDeleted;
import com.gl.shipment_service.exception.ShipmentNotFound;
import com.gl.shipment_service.exception.WarehouseNotAvailable;
import com.gl.shipment_service.mapper.Mapper;
import com.gl.shipment_service.repository.ShipmentRepository;
import com.gl.shipment_service.security.ShipmentAuthorizationService;
import com.gl.shipment_service.kafka.producer.ShipmentEventProducer;
import org.mockito.Answers;
import com.gl.shipment_service.service.impl.ShipmentServiceImpl;
import com.gl.shipment_service.service.impl.communication.WarehouseCommunication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ShipmentServiceTest {
    @Mock
    private ShipmentRepository shipmentRepository;
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ShipmentEventProducer shipmentEventProducer;
    @InjectMocks
    private ShipmentServiceImpl shipmentService;
    @Mock
    private Mapper mapper;
    @Mock
    private WarehouseCommunication warehouseCommunication;
    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private ShipmentAuthorizationService shipmentAuthorizationService;

    @Test
    void testCreateShipment() {
        // Arrange
        UUID userId = UUID.randomUUID();
        UUID warehouseId = UUID.randomUUID();
        ShipmentRequestDTO request = new ShipmentRequestDTO();
        request.setOriginWarehouseId(warehouseId);
        request.setWeight(12.5);
        Shipment shipment = new Shipment();
        shipment.setOriginWarehouseId(warehouseId);
        shipment.setWeight(12.5);
        ShipmentDTO expected = new ShipmentDTO();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null));

        when(warehouseCommunication.isWarehouseAvailable(warehouseId, 12.5)).thenReturn(true);
        when(mapper.toShipmentEntity(request)).thenReturn(shipment);
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(mapper.toShipmentDTO(shipment)).thenReturn(expected);

        // Act
        ShipmentDTO result = shipmentService.createShipment(request);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertNotNull(shipment.getId());
        assertTrue(shipment.getTrackingId().startsWith("SHP-"));
        assertEquals(userId, shipment.getUserId());
        assertEquals(Status.CREATED, shipment.getStatus());
        assertFalse(shipment.isDeleted());
        assertEquals(1, shipment.getTrackingHistory().size());
        assertEquals(Status.CREATED, shipment.getTrackingHistory().get(0).getStatus());
        assertNotNull(shipment.getCreatedAt());
        assertEquals(shipment.getCreatedAt(), shipment.getUpdatedAt());

        // Verify
        verify(warehouseCommunication).isWarehouseAvailable(warehouseId, 12.5);
        verify(mapper).toShipmentEntity(request);
        verify(warehouseCommunication).reserveCapacity(warehouseId, 12.5);
        verify(shipmentRepository).save(shipment);
        verify(mapper).toShipmentDTO(shipment);
        SecurityContextHolder.clearContext();
    }

    @Test
    void testCreateShipment_WarehouseNotAvailable() {
        // Arrange
        UUID warehouseId = UUID.randomUUID();
        ShipmentRequestDTO request = new ShipmentRequestDTO();
        request.setOriginWarehouseId(warehouseId);
        request.setWeight(10.0);
        when(warehouseCommunication.isWarehouseAvailable(warehouseId, 10.0)).thenReturn(false);

        // Act & Assert
        assertThrows(WarehouseNotAvailable.class, () -> shipmentService.createShipment(request));

        // Verify
        verify(warehouseCommunication).isWarehouseAvailable(warehouseId, 10.0);
        verify(mapper, never()).toShipmentEntity(any());
        verify(shipmentRepository, never()).save(any());
        verify(warehouseCommunication, never()).reserveCapacity(any(), anyDouble());
    }

    @Test
    void testGetShipment() {
        // Arrange
        UUID id = UUID.randomUUID();
        Shipment shipment = new Shipment();
        ShipmentDTO expected = new ShipmentDTO();
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));
        when(mapper.toShipmentDTO(shipment)).thenReturn(expected);

        // Act
        ShipmentDTO result = shipmentService.getShipment(id);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);

        // Verify
        verify(shipmentRepository).findById(id);
        verify(mapper).toShipmentDTO(shipment);
    }

    @Test
    void testGetShipment_NotFoundOrDeleted() {
        // Arrange
        UUID id = UUID.randomUUID();
        when(shipmentRepository.findById(id)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ShipmentNotFound.class, () -> shipmentService.getShipment(id));

        // Verify
        verify(shipmentRepository).findById(id);
        verify(mapper, never()).toShipmentDTO(any());
    }

    @Test
    void testGetAllShipments() {
        // Arrange
        Shipment activeShipment = new Shipment();
        Shipment deletedShipment = new Shipment();
        deletedShipment.setDeleted(true);
        ShipmentDTO activeDTO = new ShipmentDTO();
        when(shipmentRepository.findAll()).thenReturn(List.of(activeShipment, deletedShipment));
        when(mapper.toShipmentDTO(activeShipment)).thenReturn(activeDTO);

        // Act
        List<ShipmentDTO> result = shipmentService.getAllShipments();

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(activeDTO, result.get(0));

        // Verify
        verify(shipmentRepository).findAll();
        verify(mapper).toShipmentDTO(activeShipment);
        verify(mapper, never()).toShipmentDTO(deletedShipment);
    }

    @Test
    void testDeleteShipment() {
        // Arrange
        UUID id = UUID.randomUUID();
        UUID warehouseId = UUID.randomUUID();
        Shipment shipment = new Shipment();
        shipment.setOriginWarehouseId(warehouseId);
        shipment.setWeight(8.0);
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);

        // Act
        shipmentService.deleteShipment(id);

        // Assert
        assertTrue(shipment.isDeleted());
        assertNotNull(shipment.getUpdatedAt());

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository).save(shipment);
        verify(warehouseCommunication).decreaseCapacity(warehouseId, 8.0);
    }

    @Test
    void testPermanentlyDeleteShipment() {
        // Arrange
        UUID id = UUID.randomUUID();
        Shipment shipment = new Shipment();
        shipment.setDeleted(true);
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));

        // Act
        shipmentService.permanentlyDeleteShipment(id);

        // Assert
        assertTrue(shipment.isDeleted());

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository).delete(shipment);
    }

    @Test
    void testPermanentlyDeleteShipment_NotDeleted() {
        // Arrange
        UUID id = UUID.randomUUID();
        Shipment shipment = new Shipment();
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));

        // Act & Assert
        assertThrows(ShipmentNotDeleted.class, () -> shipmentService.permanentlyDeleteShipment(id));

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository, never()).delete(any());
    }

    @Test
    void testPermanentlyDeleteShipment_NotFound() {
        // Arrange
        UUID id = UUID.randomUUID();
        when(shipmentRepository.findById(id)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ShipmentNotFound.class, () -> shipmentService.permanentlyDeleteShipment(id));

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository, never()).delete(any());
    }

    @Test
    void testUpdateShipment() {
        // Arrange
        UUID id = UUID.randomUUID();
        Shipment shipment = new Shipment();
        ShipmentUpdateDTO update = new ShipmentUpdateDTO();
        Receiver receiver = new Receiver();
        update.setReceiver(receiver);
        update.setWeight(20.0);
        ShipmentDTO expected = new ShipmentDTO();
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(mapper.toShipmentDTO(shipment)).thenReturn(expected);

        // Act
        ShipmentDTO result = shipmentService.updateShipment(id, update);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertEquals(receiver, shipment.getReceiver());
        assertEquals(20.0, shipment.getWeight());
        assertNotNull(shipment.getUpdatedAt());

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository).save(shipment);
        verify(mapper).toShipmentDTO(shipment);
    }

    @Test
    void testUpdateShipmentStatus() {
        // Arrange
        UUID id = UUID.randomUUID();
        Shipment shipment = new Shipment();
        shipment.setTrackingHistory(new ArrayList<>());
        ShipmentStatusUpdateDTO update = new ShipmentStatusUpdateDTO();
        update.setStatus(Status.IN_TRANSIT);
        ShipmentDTO expected = new ShipmentDTO();
        when(shipmentRepository.findById(id)).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);
        when(mapper.toShipmentDTO(shipment)).thenReturn(expected);

        // Act
        ShipmentDTO result = shipmentService.updateShipmentStatus(id, update);

        // Assert
        assertNotNull(result);
        assertEquals(expected, result);
        assertEquals(Status.IN_TRANSIT, shipment.getStatus());
        assertEquals(1, shipment.getTrackingHistory().size());
        assertEquals(Status.IN_TRANSIT, shipment.getTrackingHistory().get(0).getStatus());
        assertNotNull(shipment.getTrackingHistory().get(0).getTimeStamp());
        assertNotNull(shipment.getUpdatedAt());

        // Verify
        verify(shipmentRepository).findById(id);
        verify(shipmentRepository).save(shipment);
        verify(mapper).toShipmentDTO(shipment);
    }

    @Test
    void testUpdateShipmentStatus_NullStatus() {
        // Arrange
        UUID id = UUID.randomUUID();
        ShipmentStatusUpdateDTO update = new ShipmentStatusUpdateDTO();

        // Act & Assert
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> shipmentService.updateShipmentStatus(id, update));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        // Verify
        verify(shipmentRepository, never()).findById(any());
        verify(shipmentRepository, never()).save(any());
    }

    @Test
    void testGetWarehouseDetails() {
        // Arrange
        UUID warehouseId = UUID.randomUUID();
        WarehouseDTO expected = new WarehouseDTO();
        when(warehouseCommunication.getWarehouseDetails(warehouseId)).thenReturn(
                org.springframework.http.ResponseEntity.ok(expected));

        // Act
        WarehouseDTO result = shipmentService.getWarehouseDetails(warehouseId);

        // Assert
        assertEquals(expected, result);

        // Verify
        verify(warehouseCommunication).getWarehouseDetails(warehouseId);
    }

    @Test
    void testGetAllShipments_WithStatus() {
        // Arrange
        int page = 0;
        int size = 10;
        Status status = Status.CREATED;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "trackingId"));
        Shipment shipment = new Shipment();
        ShipmentDTO shipmentDTO = new ShipmentDTO();
        Page<Shipment> shipments = new PageImpl<>(List.of(shipment), pageable, 1);
        when(shipmentRepository.findByStatusAndDeleted(status, false, pageable)).thenReturn(shipments);
        when(mapper.toShipmentDTO(shipment)).thenReturn(shipmentDTO);

        // Act
        Page<ShipmentDTO> result = shipmentService.getAllShipments(page, size, status, "trackingId", "ASC");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(shipmentDTO, result.getContent().get(0));

        // Verify
        verify(shipmentRepository).findByStatusAndDeleted(status, false, pageable);
        verify(shipmentRepository, never()).findByDeleted(anyBoolean(), any(Pageable.class));
        verify(mapper).toShipmentDTO(shipment);
    }

    @Test
    void testGetAllShipments_WithoutStatus() {
        // Arrange
        int page = 0;
        int size = 10;
        Pageable pageable = PageRequest.of(page, size);
        Shipment shipment = new Shipment();
        ShipmentDTO shipmentDTO = new ShipmentDTO();
        Page<Shipment> shipments = new PageImpl<>(List.of(shipment), pageable, 1);
        when(shipmentRepository.findByDeleted(false, pageable)).thenReturn(shipments);
        when(mapper.toShipmentDTO(shipment)).thenReturn(shipmentDTO);

        // Act
        Page<ShipmentDTO> result = shipmentService.getAllShipments(page, size, null, null, null);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(shipmentDTO, result.getContent().get(0));

        // Verify
        verify(shipmentRepository).findByDeleted(false, pageable);
        verify(shipmentRepository, never()).findByStatusAndDeleted(any(), anyBoolean(), any(Pageable.class));
        verify(mapper).toShipmentDTO(shipment);
    }

    @Test
    void testGetShipmentDashboard_NoShipments() {
        // Arrange
        AggregationResults<ShipmentSummaryDTO> aggregationResults = mock(AggregationResults.class);
        when(mongoTemplate.aggregate(any(org.springframework.data.mongodb.core.aggregation.Aggregation.class),
                eq(Shipment.class), eq(ShipmentSummaryDTO.class))).thenReturn(aggregationResults);
        when(aggregationResults.getUniqueMappedResult()).thenReturn(null);

        // Act
        ShipmentSummaryDTO result = shipmentService.getShipmentDashboard();

        // Assert
        assertNotNull(result);
        assertEquals(0, result.getTotalShipments());
        assertEquals(0.0, result.getDeliveredPercentage());

        // Verify
        verify(mongoTemplate).aggregate(any(org.springframework.data.mongodb.core.aggregation.Aggregation.class),
                eq(Shipment.class), eq(ShipmentSummaryDTO.class));
    }

    @Test
    void testGetShipmentDashboard_CalculatesSummary() {
        // Arrange
        ShipmentSummaryDTO summary = new ShipmentSummaryDTO();
        summary.setTotalShipments(10);
        summary.setDelivered(3);
        summary.setInTransit(2);
        AggregationResults<ShipmentSummaryDTO> aggregationResults = mock(AggregationResults.class);
        when(mongoTemplate.aggregate(any(org.springframework.data.mongodb.core.aggregation.Aggregation.class),
                eq(Shipment.class), eq(ShipmentSummaryDTO.class))).thenReturn(aggregationResults);
        when(aggregationResults.getUniqueMappedResult()).thenReturn(summary);

        // Act
        ShipmentSummaryDTO result = shipmentService.getShipmentDashboard();

        // Assert
        assertEquals(10, result.getTotalShipments());
        assertEquals(30.0, result.getDeliveredPercentage());
        assertEquals(5, result.getOtherStatuses());

        // Verify
        verify(mongoTemplate).aggregate(any(org.springframework.data.mongodb.core.aggregation.Aggregation.class),
                eq(Shipment.class), eq(ShipmentSummaryDTO.class));
    }
}
