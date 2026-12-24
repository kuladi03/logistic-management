package com.gl.shipment_service.exception;

public class WarehouseNotFound extends RuntimeException {
    public WarehouseNotFound(String message) {
        super(message);
    }
}
