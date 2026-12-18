package org.hack4impact.api.chapters

import org.hack4impact.api.Source
import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.volunteers.Volunteer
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
class MembershipControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val memberships: MembershipRepository,
) {
	private lateinit var umd: Chapter
	private lateinit var ada: Volunteer

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		ada = data.volunteer("Ada")
	}

	private fun add(body: String) = mvc.post("/api/chapters/umd/memberships") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `adds, lists, updates and removes a membership`() {
		add("""{"volunteerId": "${ada.id}"}""").andExpect {
			status { isCreated() }
			jsonPath("$.kind") { value("chapter") }
			jsonPath("$.source") { value("registered") }
		}
		val membership = data.membership(umd, data.volunteer("Grace"))

		mvc.get("/api/chapters/umd/memberships").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/chapters/umd/memberships/${membership.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"startDate": "2026-01-15", "endDate": "2026-05-15"}"""
		}.andExpect { jsonPath("$.endDate") { value("2026-05-15") } }

		mvc.delete("/api/chapters/umd/memberships/${membership.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/chapters/umd/memberships/${membership.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `a volunteer has one open chapter membership`() {
		add("""{"volunteerId": "${ada.id}"}""").andExpect { status { isCreated() } }
		add("""{"volunteerId": "${ada.id}"}""").andExpect { status { isConflict() } }
	}

	@Test
	fun `an imported membership without a start date can be ended`() {
		val membership = memberships.save(data.membership(umd, ada).copy(source = Source.imported, startDate = null))

		mvc.put("/api/chapters/umd/memberships/${membership.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"endDate": "2026-05-15"}"""
		}.andExpect {
			status { isOk() }
			jsonPath("$.endDate") { value("2026-05-15") }
		}
	}

	@Test
	fun `the volunteer must exist`() {
		add("""{"volunteerId": "00000000-0000-0000-0000-000000000000"}""").andExpect { status { isBadRequest() } }
	}
}
