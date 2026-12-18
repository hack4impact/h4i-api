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
class OpenApiTests(@Autowired private val mvc: MockMvc) {
	@Test
	fun `the spec is public and public paths need no token`() {
		mvc.get("/v3/api-docs").andExpect {
			status { isOk() }
			jsonPath("$.info.title") { value("H4I Data API") }
			jsonPath("$.paths['/api/register'].post") { exists() }
			jsonPath("$.paths['/api/public/chapters'].get.security") { isEmpty() }
		}
	}

	@Test
	fun `the docs page is public`() {
		mvc.get("/swagger-ui/index.html").andExpect {
			status { isOk() }
		}
	}
}
