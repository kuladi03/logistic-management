package com.gl.shipment_service.exception;

public class ShipmentNotFound extends RuntimeException {
    public ShipmentNotFound(String message) {
        super(message);
    }
}
