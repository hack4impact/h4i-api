package org.hack4impact.api.partners

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
class PartnerControllerTests(@Autowired private val mvc: MockMvc, @Autowired private val data: TestData) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	private fun create(body: String) = mvc.post("/api/partners") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a partner`() {
		create("""{"name": "Food Bank", "website": "https://food.example", "status": "active"}""").andExpect {
			status { isCreated() }
			jsonPath("$.status") { value("active") }
		}
		val partner = data.partner("Library")

		mvc.get("/api/partners").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/partners/${partner.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "City Library", "status": "inactive"}"""
		}.andExpect {
			jsonPath("$.name") { value("City Library") }
			jsonPath("$.status") { value("inactive") }
		}

		mvc.delete("/api/partners/${partner.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/partners/${partner.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `names are unique regardless of case until deleted`() {
		val partner = data.partner("Library")
		create("""{"name": "LIBRARY", "status": "active"}""").andExpect { status { isConflict() } }

		mvc.delete("/api/partners/${partner.id}")
		create("""{"name": "LIBRARY", "status": "active"}""").andExpect { status { isCreated() } }
	}
}
