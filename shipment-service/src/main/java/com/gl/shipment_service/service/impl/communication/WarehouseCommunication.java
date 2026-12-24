package com.gl.shipment_service.service.impl.communication;

import com.gl.shipment_service.dto.response.WarehouseDTO;
import com.gl.shipment_service.exception.WarehouseNotAvailable;
import com.gl.shipment_service.exception.WarehouseNotFound;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;

@Component
public class WarehouseCommunication {
    private final RestTemplate restTemplate;
    private final HttpServletRequest httpServletRequest;
    private final String baseUrl;

    public WarehouseCommunication(RestTemplate restTemplate, HttpServletRequest httpServletRequest,
                                  @Value("${warehouse.service.url:${WAREHOUSE_SERVICE_URL:http://localhost:8083}}") String baseUrl){
        this.restTemplate=restTemplate;
        this.httpServletRequest=httpServletRequest;
        this.baseUrl = baseUrl.replaceAll("/$", "") + "/warehouses/";
    }

    public ResponseEntity<WarehouseDTO> getWarehouseDetails(UUID id){
        return executeCall(id, () -> restTemplate.exchange(
                baseUrl+"{id}",
                HttpMethod.GET,
                createRequestEntity(),
                WarehouseDTO.class,
                id
        ));
    }

    public Boolean isWarehouseAvailable(UUID id, double weight) {

        return executeCall(id, () -> restTemplate.exchange(
                baseUrl + "{id}/availability?weight={weight}",
                HttpMethod.GET,
                createRequestEntity(),
                Boolean.class,
                id,
                weight
        ).getBody());
    }

    public void reserveCapacity(UUID id, double weight){
        executeCall(id, () -> {
            restTemplate.exchange(
                    baseUrl + "{id}/reserve?weight={weight}",
                    HttpMethod.PUT,
                    createRequestEntity(),
                    Void.class,
                    id,
                    weight
            );
            return null;
        });
    }

    public void decreaseCapacity(UUID id, double weight){
        executeCall(id, () -> {
            restTemplate.exchange(
                    baseUrl+"{id}/decrease?weight={weight}",
                    HttpMethod.DELETE,
                    createRequestEntity(),
                    Void.class,
                    id,
                    weight
            );
            return null;
        });
    }

    public List<WarehouseDTO> getWarehouseByManager(UUID managerId){
        return executeCall(managerId , () -> restTemplate.exchange(
                baseUrl+"manager/{managerId}",
                HttpMethod.GET,
                createRequestEntity(),
                new ParameterizedTypeReference<List<WarehouseDTO>>() {},
                managerId
        ).getBody());
    }

    private <T> T executeCall(UUID warehouseId , Supplier<T> action){
        try{
            return action.get();
        } catch (HttpClientErrorException.NotFound ex){
            throw new WarehouseNotFound(ex.getMessage());
        } catch (HttpClientErrorException.Conflict ex) {
            throw new WarehouseNotAvailable(ex.getMessage());
        }
    }

    private HttpEntity<Void> createRequestEntity() {

        String authHeader =
                httpServletRequest.getHeader("Authorization");

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authHeader);

        return new HttpEntity<>(headers);
    }
}
