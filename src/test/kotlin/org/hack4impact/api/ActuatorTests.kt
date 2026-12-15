package org.hack4impact.api

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorTests(@Autowired private val mvc: MockMvc) {
	@Test
	fun `readiness is up`() {
		mvc.get("/actuator/health/readiness").andExpect {
			status { isOk() }
			jsonPath("$.status") { value("UP") }
		}
	}

	@Test
	fun `info reports the version`() {
		mvc.get("/actuator/info").andExpect {
			status { isOk() }
			jsonPath("$.app.version") { value("dev") }
		}
	}
}
