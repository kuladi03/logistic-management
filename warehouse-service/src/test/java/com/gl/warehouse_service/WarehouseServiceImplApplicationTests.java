package com.gl.warehouse_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "CONFIG_SERVER_IMPORT=",
        "spring.cloud.config.fail-fast=false",
        "spring.cloud.config.retry.enabled=false",
        "spring.mongodb.uri=mongodb://localhost:27017/shipflow_test",
        "jwt.secret=local-test-secret-012345678901234567890123456789",
        "jwt.expiration-ms=3600000",
        "spring.kafka.bootstrap-servers=localhost:9092",
        "spring.kafka.consumer.group-id=shipflow-test",
        "management.endpoints.web.exposure.include=health,info",
        "management.health.mongodb.enabled=false",
        "management.health.kafka.enabled=false"
})
@AutoConfigureMockMvc
class WarehouseServiceImplApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void healthIsAnonymousAndProtectedRoutesStillRequireAuthentication() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		mockMvc.perform(get("/warehouses"))
				.andExpect(status().isForbidden());
	}

}
