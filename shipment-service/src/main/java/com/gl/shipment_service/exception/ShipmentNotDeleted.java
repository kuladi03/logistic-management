package com.gl.shipment_service.exception;

public class ShipmentNotDeleted extends RuntimeException {
    public ShipmentNotDeleted(String message) {
        super(message);
    }
}
