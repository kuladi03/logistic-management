package com.gl.shipment_service.dto.request;

import com.gl.shipment_service.entity.Receiver;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShipmentUpdateDTO {

    private Receiver receiver;
    private Double weight;
}
