package io.github.mukesh.deliverymanagement;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Integration test — requires live PostgreSQL and Redis. Run manually after: docker compose up -d")
class DeliveryManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
