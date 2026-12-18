package org.hack4impact.api.volunteers

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.MembershipRepository
import org.hack4impact.api.engagements.AssignmentRepository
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
import java.util.UUID

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = ["ADMIN"])
class VolunteerControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val assignments: AssignmentRepository,
	@Autowired private val memberships: MembershipRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	private fun create(body: String) = mvc.post("/api/volunteers") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a volunteer`() {
		create("""{"firstName": "Ada", "lastName": "Lovelace", "type": "student", "status": "active"}""").andExpect {
			status { isCreated() }
			jsonPath("$.id") { exists() }
			jsonPath("$.type") { value("student") }
			jsonPath("$.status") { value("active") }
			jsonPath("$.source") { value("registered") }
			jsonPath("$.createdAt") { exists() }
			jsonPath("$.deletedAt") { doesNotExist() }
		}
		val grace = data.volunteer("Grace")

		mvc.get("/api/volunteers").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/volunteers/${grace.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"firstName": "Grace", "lastName": "Hopper", "type": "alumni", "status": "hiatus"}"""
		}.andExpect {
			status { isOk() }
			jsonPath("$.lastName") { value("Hopper") }
			jsonPath("$.status") { value("hiatus") }
		}

		mvc.delete("/api/volunteers/${grace.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/volunteers/${grace.id}").andExpect { status { isNotFound() } }
		mvc.get("/api/volunteers").andExpect { jsonPath("$.length()") { value(1) } }
	}

	@Test
	fun `invalid input is a 400`() {
		create("""{"firstName": "", "lastName": "L", "type": "student", "status": "active"}""").andExpect { status { isBadRequest() } }
		create("""{"lastName": "L", "type": "student", "status": "active"}""").andExpect { status { isBadRequest() } }
		create("""{"firstName": "Ada", "lastName": "L", "type": "student", "status": "ACTIVE"}""").andExpect { status { isBadRequest() } }
	}

	@Test
	fun `errors are problem details`() {
		mvc.get("/api/volunteers/${UUID.randomUUID()}").andExpect {
			status { isNotFound() }
			content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
			jsonPath("$.status") { value(404) }
		}
	}

	@Test
	fun `lists a volunteer's current projects`() {
		val ada = data.volunteer("Ada")
		val umd = data.chapter("umd")
		val developer = data.projectRole("Developer")
		val foodBank = data.partner("Food Bank")
		data.assignment(data.engagement(umd, data.project("Rise"), foodBank), ada, developer)
		val ended = data.assignment(data.engagement(umd, data.project("Pantry"), foodBank), ada, developer)
		assignments.save(ended.copy(endDate = LocalDate.of(2026, 5, 15)))

		mvc.get("/api/volunteers/${ada.id}/projects").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].name") { value("Rise") }
		}
	}

	@Test
	fun `a volunteer with an open membership can't be deleted`() {
		val ada = data.volunteer("Ada")
		val membership = data.membership(data.chapter("umd"), ada)

		mvc.delete("/api/volunteers/${ada.id}").andExpect { status { isConflict() } }

		memberships.save(membership.copy(endDate = LocalDate.of(2026, 5, 15)))
		mvc.delete("/api/volunteers/${ada.id}").andExpect { status { isNoContent() } }
	}
}
