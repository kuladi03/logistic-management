package com.gl.shipment_service.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Receiver {
    private String fullName;
    private String address;
    private String city;
    private String State;
    private String Country;
    private int postalCode;
}
