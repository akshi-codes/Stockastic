package com.stockastic.registry;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false"
})
class ServiceRegistryApplicationTests {

    @Test
    void contextLoads() {
        assertThat(true).isTrue();
    }
}
