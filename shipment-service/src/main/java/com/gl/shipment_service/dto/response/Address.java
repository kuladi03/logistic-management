package com.gl.shipment_service.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Address {
    private String address;
    private String city;
    private String state;
    private String postal_Code;
}
