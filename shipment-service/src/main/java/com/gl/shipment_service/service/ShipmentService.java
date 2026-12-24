package com.gl.shipment_service.service;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentRequestDTO;
import com.gl.shipment_service.dto.request.ShipmentUpdateDTO;
import com.gl.shipment_service.dto.request.ShipmentStatusUpdateDTO;
import com.gl.shipment_service.dto.response.ShipmentSummaryDTO;
import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.entity.Shipment;
import com.gl.shipment_service.entity.Status;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public interface ShipmentService {

    ShipmentDTO createShipment(ShipmentRequestDTO shipmentRequestDTO);

    ShipmentDTO getShipment(UUID id);

    List<ShipmentDTO> getAllShipments();

    void deleteShipment(UUID id);

    void permanentlyDeleteShipment(UUID id);

    ShipmentDTO updateShipment(UUID id, ShipmentUpdateDTO shipmentUpdateDTO);

    ShipmentDTO updateShipmentStatus(UUID id, ShipmentStatusUpdateDTO shipmentStatusUpdateDTO);

    WarehouseDTO getWarehouseDetails(UUID warehouseId);

    Page<ShipmentDTO> getAllShipments(int page, int size, Status status, String sortBy, String sortOrder);


    ShipmentSummaryDTO getShipmentDashboard();
}
