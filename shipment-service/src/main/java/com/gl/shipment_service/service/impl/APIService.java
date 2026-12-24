package com.gl.shipment_service.service.impl;

import com.gl.shipment_service.dto.ShipmentDTO;
import com.gl.shipment_service.dto.request.ShipmentUpdateDTO;
import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.entity.Shipment;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;

import java.util.UUID;

@Service
public class APIService {

    private final RestTemplate restTemplate;

    private final String baseUrl;

    APIService(RestTemplate restTemplate, @Value("${warehouse.service.url:${WAREHOUSE_SERVICE_URL:http://localhost:8083}}") String baseUrl){
        this.restTemplate=restTemplate;
        this.baseUrl=baseUrl.replaceAll("/$", "") + "/warehouses";
        this.BASE_URL=this.baseUrl;
    }
//    get using the rest template

    private final String BASE_URL;

//    1.Get Object Directly

    public WarehouseDTO getWarehouse(UUID id){
        return restTemplate.getForObject(
                BASE_URL+"/{id}",
                WarehouseDTO.class,
                id
        );
    }

//    2. Get Full ResponseEntity (to check status codes)

    public ResponseEntity<WarehouseDTO> getWarehouseDetails(UUID id){
        return restTemplate.getForEntity(
                BASE_URL + "/{id}",
                WarehouseDTO.class,
                id
        );
    }

// 3. Post Request by Object

    public ShipmentDTO createShipmentObject(ShipmentDTO shipmentDTO){
        return restTemplate.postForObject(
                BASE_URL,
                shipmentDTO,
                ShipmentDTO.class
        );
    }

//  4. Post Request by Entity

    public ResponseEntity<ShipmentDTO> createShipmentEntity(ShipmentDTO shipmentDTO){
        return restTemplate.postForEntity(
                BASE_URL,
                shipmentDTO,
                ShipmentDTO.class
        );
    }

//    5. PUT request

    public void updateShipment(UUID id, ShipmentUpdateDTO shipmentUpdateDTO){
        restTemplate.put(
                BASE_URL+"/{id}",
                shipmentUpdateDTO,
                id
        );
    }

//    DELETE request

    public void deleteShipment(UUID id){
        restTemplate.delete(
                BASE_URL+ "/{id}",
                id
        );
    }
}
