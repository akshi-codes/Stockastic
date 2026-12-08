package com.stockastic.notification;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"EUREKA_ENABLED=false", "DISCOVERY_ENABLED=false"})
class NotificationServiceApplicationTests {
    @Test
    void contextLoads() {
    }
}
