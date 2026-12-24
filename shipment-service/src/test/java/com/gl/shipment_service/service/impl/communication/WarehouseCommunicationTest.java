package com.gl.shipment_service.service.impl.communication;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WarehouseCommunicationTest {

    @Test
    void availabilityUsesConfiguredBaseUrlAndForwardsAuthorizationHeader() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        HttpServletRequest request = mock(HttpServletRequest.class);
        String authorization = "Bearer test-token";
        when(request.getHeader("Authorization")).thenReturn(authorization);

        String warehouseBaseUrl = "https://logistic-warehouse.onrender.com";
        String warehouseId = "30b2fae8-f07d-4ea6-b504-a0539465b2cb";
        server.expect(requestTo(warehouseBaseUrl + "/warehouses/" + warehouseId + "/availability?weight=12.5"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", authorization))
                .andRespond(withSuccess("true", MediaType.APPLICATION_JSON));

        WarehouseCommunication communication = new WarehouseCommunication(
                restTemplate,
                request,
                warehouseBaseUrl
        );

        assertTrue(communication.isWarehouseAvailable(
                java.util.UUID.fromString(warehouseId),
                12.5
        ));
        server.verify();
    }
}
