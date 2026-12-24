package com.gl.shipment_service.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class TrackingHistory {
    private Status status;
    private String location;
    private String description;
    private Instant timeStamp;
}
