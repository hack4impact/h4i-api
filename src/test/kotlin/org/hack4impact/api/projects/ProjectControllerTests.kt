package org.hack4impact.api.projects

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
class ProjectControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val engagements: EngagementRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	private fun create(body: String) = mvc.post("/api/projects") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a project`() {
		create("""{"name": "Rise", "status": "draft"}""").andExpect {
			status { isCreated() }
			jsonPath("$.status") { value("draft") }
		}
		val project = data.project("Pantry")

		mvc.get("/api/projects").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/projects/${project.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Pantry Tracker", "status": "approved"}"""
		}.andExpect {
			jsonPath("$.name") { value("Pantry Tracker") }
			jsonPath("$.status") { value("approved") }
		}

		mvc.delete("/api/projects/${project.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/projects/${project.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `lists a project's engagements across chapters`() {
		val rise = data.project("Rise")
		val foodBank = data.partner("Food Bank")
		data.engagement(data.chapter("umd"), rise, foodBank)
		data.engagement(data.chapter("gt"), rise, foodBank)

		mvc.get("/api/projects/${rise.id}/engagements").andExpect { jsonPath("$.length()") { value(2) } }
	}

	@Test
	fun `a project with an open engagement can't be deleted`() {
		val rise = data.project("Rise")
		val engagement = data.engagement(data.chapter("umd"), rise, data.partner("Food Bank"))

		mvc.delete("/api/projects/${rise.id}").andExpect { status { isConflict() } }

		engagements.save(engagement.copy(status = EngagementStatus.completed, endDate = LocalDate.of(2026, 5, 15)))
		mvc.delete("/api/projects/${rise.id}").andExpect { status { isNoContent() } }
	}
}
