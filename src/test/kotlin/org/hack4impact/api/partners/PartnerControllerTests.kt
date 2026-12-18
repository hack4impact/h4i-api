package org.hack4impact.api.partners

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.engagements.EngagementRepository
import org.hack4impact.api.engagements.EngagementStatus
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
import java.time.LocalDate

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = ["ADMIN"])
class PartnerControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val engagements: EngagementRepository,
) {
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

	@Test
	fun `a partner with an open engagement can't be deleted`() {
		val foodBank = data.partner("Food Bank")
		val engagement = data.engagement(data.chapter("umd"), data.project("Rise"), foodBank)
		mvc.delete("/api/partners/${foodBank.id}").andExpect { status { isConflict() } }

		engagements.save(engagement.copy(status = EngagementStatus.completed, endDate = LocalDate.of(2026, 5, 15)))
		mvc.delete("/api/partners/${foodBank.id}").andExpect { status { isNoContent() } }
	}
}
