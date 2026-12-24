package com.gl.warehouse_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "CONFIG_SERVER_IMPORT=",
        "spring.cloud.config.fail-fast=false",
        "spring.cloud.config.retry.enabled=false",
        "spring.mongodb.uri=mongodb://localhost:27017/shipflow_test",
        "jwt.secret=local-test-secret-012345678901234567890123456789",
        "jwt.expiration-ms=3600000",
        "spring.kafka.bootstrap-servers=localhost:9092",
        "spring.kafka.consumer.group-id=shipflow-test"
})
class WarehouseServiceImplApplicationTests {

	@Test
	void contextLoads() {
	}

}
