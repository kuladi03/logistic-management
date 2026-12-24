package com.gl.shipment_service.exception;

public class WarehouseNotAvailable extends RuntimeException {
    public WarehouseNotAvailable(String message) {
        super(message);
    }
}
