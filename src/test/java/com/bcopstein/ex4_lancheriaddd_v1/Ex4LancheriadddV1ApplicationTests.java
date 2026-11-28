package com.bcopstein.ex4_lancheriaddd_v1;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1")
class Ex4LancheriadddV1ApplicationTests {

	@Test
	void contextLoads() {
	}

}
