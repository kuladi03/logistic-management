package com.gl.shipment_service.mapper;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentRequestDTO;
import com.gl.shipment_service.entity.Shipment;
import org.springframework.stereotype.Component;

@Component
public class Mapper {
    public Shipment toShipmentEntity(ShipmentRequestDTO shipmentRequestDTO){
        Shipment shipment = new Shipment();
        shipment.setOriginWarehouseId(shipmentRequestDTO.getOriginWarehouseId());
        shipment.setReceiver(shipmentRequestDTO.getReceiver());
        shipment.setWeight(shipmentRequestDTO.getWeight());

        return shipment;
    }

    public ShipmentDTO toShipmentDTO(Shipment shipment){
        ShipmentDTO shipmentDTO = new ShipmentDTO();
        shipmentDTO.setId(shipment.getId());
        shipmentDTO.setUserId(shipment.getUserId());
        shipmentDTO.setTrackingId(shipment.getTrackingId());
        shipmentDTO.setOriginWarehouseId(shipment.getOriginWarehouseId());
        shipmentDTO.setReceiver(shipment.getReceiver());
        shipmentDTO.setStatus(shipment.getStatus());
        shipmentDTO.setWeight(shipment.getWeight());
        shipmentDTO.setTrackingHistory(shipment.getTrackingHistory());
        shipmentDTO.setCreatedAt(shipment.getCreatedAt());
        shipmentDTO.setUpdatedAt(shipment.getUpdatedAt());
        return shipmentDTO;
    }
}
