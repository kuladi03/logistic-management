package com.gl.shipment_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ShipmentNotFound.class)
    public ResponseEntity<String> handleShipmentNotFound(ShipmentNotFound err){
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(err.getMessage());
    }

    @ExceptionHandler(ShipmentNotDeleted.class)
    public ResponseEntity<String> handleShipmentNotDeleted(ShipmentNotDeleted err){
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(err.getMessage());
    }

    @ExceptionHandler(WarehouseNotAvailable.class)
    public ResponseEntity<String> handleWarehouseNotAvailable(WarehouseNotAvailable err){
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(err.getMessage());
    }

    @ExceptionHandler(WarehouseNotFound.class)
    public ResponseEntity<String> handleWarehouseNotFound(WarehouseNotFound err){
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(err.getMessage());
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<String> handleResourceAccessException(ResourceAccessException err){
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(err.getMessage());
    }
}
