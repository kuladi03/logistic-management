package com.gl.shipment_service.entity;

public enum Status {
    CREATED,
    PICKUP_SCHEDULED,
    PICKED_UP,
    AT_WAREHOUSE,
    DISPATCHED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    DELIVERY_FAILED,
    CANCELLED,
    RETURNED
}