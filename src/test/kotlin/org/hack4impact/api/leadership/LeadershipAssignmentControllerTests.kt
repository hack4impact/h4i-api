package org.hack4impact.api.leadership

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.Chapter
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
@WithMockUser
class LeadershipAssignmentControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val roles: LeadershipRoleRepository,
	@Autowired private val assignments: LeadershipAssignmentRepository,
) {
	private lateinit var umd: Chapter
	private lateinit var ada: Volunteer
	private lateinit var director: LeadershipRole
	private val path = "/api/chapters/umd/leadership-assignments"

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		ada = data.volunteer("Ada")
		director = data.leadershipRole("Director")
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `adds, lists, updates and removes a leadership assignment`() {
		add("""{"volunteerId": "${ada.id}", "leadershipRoleId": "${director.id}"}""").andExpect { status { isCreated() } }
		val treasurer = data.leadershipRole("Treasurer")
		val assignment = data.leadershipAssignment(umd, data.volunteer("Grace"), director)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${assignment.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"leadershipRoleId": "${treasurer.id}", "startDate": "2026-01-15", "endDate": "2026-05-15"}"""
		}.andExpect { jsonPath("$.leadershipRoleId") { value(treasurer.id.toString()) } }

		mvc.delete("$path/${assignment.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${assignment.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `the volunteer and role must exist`() {
		add("""{"volunteerId": "00000000-0000-0000-0000-000000000000", "leadershipRoleId": "${director.id}"}""")
			.andExpect { status { isBadRequest() } }
		add("""{"volunteerId": "${ada.id}", "leadershipRoleId": "00000000-0000-0000-0000-000000000000"}""")
			.andExpect { status { isBadRequest() } }
	}
}
