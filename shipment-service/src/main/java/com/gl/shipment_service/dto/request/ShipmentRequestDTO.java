package com.gl.shipment_service.dto.request;

import com.gl.shipment_service.entity.Receiver;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class ShipmentRequestDTO {
    private UUID originWarehouseId;

    private Receiver receiver;
    private Double weight;
}
