package org.hack4impact.api.chapters

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.engagements.EngagementRepository
import org.hack4impact.api.engagements.EngagementStatus
import org.hack4impact.api.institutions.Institution
import org.hack4impact.api.volunteers.VolunteerRepository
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
import java.time.Instant
import java.time.LocalDate

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = ["ADMIN"])
class ChapterControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val memberships: MembershipRepository,
	@Autowired private val engagements: EngagementRepository,
	@Autowired private val volunteers: VolunteerRepository,
) {
	private lateinit var umd: Institution

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.academicInstitution("University of Maryland")
	}

	private fun create(body: String) = mvc.post("/api/chapters") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a chapter`() {
		create("""{"academicInstitutionId": "${umd.id}", "code": "umd", "name": "Maryland", "status": "active"}""").andExpect {
			status { isCreated() }
			jsonPath("$.code") { value("umd") }
			jsonPath("$.status") { value("active") }
		}

		mvc.get("/api/chapters/umd").andExpect { jsonPath("$.name") { value("Maryland") } }

		mvc.put("/api/chapters/umd") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"academicInstitutionId": "${umd.id}", "code": "umd", "name": "UMD", "status": "supported"}"""
		}.andExpect {
			jsonPath("$.name") { value("UMD") }
			jsonPath("$.status") { value("supported") }
		}

		mvc.delete("/api/chapters/umd").andExpect { status { isNoContent() } }
		mvc.get("/api/chapters/umd").andExpect { status { isNotFound() } }
		mvc.get("/api/chapters").andExpect { jsonPath("$.length()") { value(0) } }
	}

	@Test
	fun `codes are unique`() {
		create("""{"academicInstitutionId": "${umd.id}", "code": "umd", "name": "Maryland", "status": "active"}""")
			.andExpect { status { isCreated() } }
		create("""{"academicInstitutionId": "${umd.id}", "code": "umd", "name": "Again", "status": "active"}""")
			.andExpect { status { isConflict() } }
	}

	@Test
	fun `the academic institution must exist`() {
		create("""{"academicInstitutionId": "00000000-0000-0000-0000-000000000000", "code": "umd", "name": "Maryland", "status": "active"}""")
			.andExpect { status { isBadRequest() } }
	}

	@Test
	fun `a chapter with an open membership can't be deleted`() {
		val membership = data.membership(data.chapter("gt"), data.volunteer("Ada"))
		mvc.delete("/api/chapters/gt").andExpect { status { isConflict() } }

		memberships.save(membership.copy(endDate = LocalDate.of(2026, 5, 15)))
		mvc.delete("/api/chapters/gt").andExpect { status { isNoContent() } }
	}

	@Test
	fun `lists the chapter's current volunteers and leaders`() {
		val gt = data.chapter("gt")
		val ada = data.volunteer("Ada")
		val hal = data.volunteer("Hal")
		data.membership(gt, ada)
		data.membership(gt, hal)
		memberships.save(data.membership(gt, data.volunteer("Grace")).copy(endDate = LocalDate.of(2026, 5, 15)))
		volunteers.save(hal.copy(deletedAt = Instant.now()))
		data.leadershipAssignment(gt, ada, data.leadershipRole("Director"))

		mvc.get("/api/chapters/gt/volunteers").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].firstName") { value("Ada") }
		}
		mvc.get("/api/chapters/gt/leaders").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].firstName") { value("Ada") }
		}
	}

	@Test
	fun `lists the chapter's current projects and partners`() {
		val gt = data.chapter("gt")
		val foodBank = data.partner("Food Bank")
		data.engagement(gt, data.project("Rise"), foodBank)
		val finished = data.engagement(gt, data.project("Pantry"), data.partner("Library"))
		engagements.save(finished.copy(status = EngagementStatus.completed, endDate = LocalDate.of(2026, 5, 15)))

		mvc.get("/api/chapters/gt/projects").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].name") { value("Rise") }
		}
		mvc.get("/api/chapters/gt/partners").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].name") { value("Food Bank") }
		}
	}
}
