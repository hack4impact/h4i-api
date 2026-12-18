package org.hack4impact.api.engagements

import org.hack4impact.api.Source
import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.partners.Partner
import org.hack4impact.api.projects.Project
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
@WithMockUser(roles = ["ADMIN"])
class EngagementControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val engagements: EngagementRepository,
) {
	private lateinit var umd: Chapter
	private lateinit var rise: Project
	private lateinit var foodBank: Partner

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		rise = data.project("Rise")
		foodBank = data.partner("Food Bank")
	}

	private fun create(body: String) = mvc.post("/api/chapters/umd/engagements") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an engagement`() {
		create("""{"projectId": "${rise.id}", "partnerId": "${foodBank.id}", "startDate": "2025-09-01", "endDate": "2025-12-15", "status": "completed"}""")
			.andExpect {
				status { isCreated() }
				jsonPath("$.source") { value("registered") }
			}
		val engagement = data.engagement(umd, rise, foodBank)

		mvc.get("/api/chapters/umd/engagements").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/chapters/umd/engagements/${engagement.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"projectId": "${rise.id}", "partnerId": "${foodBank.id}", "startDate": "2026-01-15", "status": "paused"}"""
		}.andExpect { jsonPath("$.status") { value("paused") } }

		mvc.delete("/api/chapters/umd/engagements/${engagement.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/chapters/umd/engagements/${engagement.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `a project's engagements in a chapter can't overlap`() {
		data.engagement(umd, rise, foodBank)
		create("""{"projectId": "${rise.id}", "partnerId": "${foodBank.id}", "startDate": "2026-03-01", "status": "active"}""")
			.andExpect { status { isConflict() } }
	}

	@Test
	fun `the project and partner must exist`() {
		mvc.delete("/api/projects/${rise.id}")
		create("""{"projectId": "${rise.id}", "partnerId": "${foodBank.id}", "startDate": "2026-01-15", "status": "active"}""").andExpect { status { isBadRequest() } }
		create("""{"projectId": "${data.project("Pantry").id}", "partnerId": "00000000-0000-0000-0000-000000000000", "startDate": "2026-01-15", "status": "active"}""")
			.andExpect { status { isBadRequest() } }
	}

	@Test
	fun `an imported engagement without a start date or partner can be ended`() {
		val engagement = engagements.save(
			data.engagement(umd, rise, foodBank).copy(source = Source.imported, startDate = null, partnerId = null),
		)

		mvc.put("/api/chapters/umd/engagements/${engagement.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"projectId": "${rise.id}", "endDate": "2026-05-15", "status": "completed"}"""
		}.andExpect {
			status { isOk() }
			jsonPath("$.endDate") { value("2026-05-15") }
		}
	}

	@Test
	fun `an engagement with assignments can't be deleted`() {
		val engagement = data.engagement(umd, rise, foodBank)
		data.assignment(engagement, data.volunteer("Ada"), data.projectRole("Developer"))
		mvc.delete("/api/chapters/umd/engagements/${engagement.id}").andExpect { status { isConflict() } }
	}
}
