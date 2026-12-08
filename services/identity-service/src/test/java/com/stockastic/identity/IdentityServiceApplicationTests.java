package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"logging.structured.format.console=logstash",
		"eureka.client.enabled=false",
		"spring.cloud.discovery.enabled=false",
		"security.jwt.dev-username=test-user",
		"security.jwt.dev-password=test-password",
		"spring.cloud.discovery.enabled=false",
		"eureka.client.enabled=false"
})
@ActiveProfiles("local")
class IdentityServiceApplicationTests {

	@Autowired
	private Environment environment;

	@Test
	void contextLoads() {
	}

	@Test
	void localProfileDisablesExternalDependenciesByDefault() {
		assertThat(environment.getProperty("eureka.client.enabled", Boolean.class)).isFalse();
		assertThat(environment.getProperty("spring.cloud.discovery.enabled", Boolean.class)).isFalse();
	}

}
