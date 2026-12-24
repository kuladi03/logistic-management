package com.gl.shipment_service.dto.response;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class ShipmentSummaryDTO {
    private long totalShipments;
    private long inTransit;
    private long delivered;
    private long otherStatuses;
    private double deliveredPercentage;

}
