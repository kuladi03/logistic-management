package com.gl.shipment_service.dto.request;

import com.gl.shipment_service.entity.Status;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShipmentStatusUpdateDTO {
    private Status status;
}
