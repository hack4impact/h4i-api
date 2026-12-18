package org.hack4impact.api.engagements

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.projects.ProjectRole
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
class AssignmentControllerTests(@Autowired private val mvc: MockMvc, @Autowired private val data: TestData) {
	private lateinit var engagement: Engagement
	private lateinit var ada: Volunteer
	private lateinit var developer: ProjectRole
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		engagement = data.engagement(data.chapter("umd"), data.project("Rise"), data.partner("Food Bank"))
		ada = data.volunteer("Ada")
		developer = data.projectRole("Developer")
		path = "/api/chapters/umd/engagements/${engagement.id}/assignments"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `adds, lists, updates and removes an assignment`() {
		add("""{"volunteerId": "${ada.id}", "projectRoleId": "${developer.id}"}""").andExpect { status { isCreated() } }
		val lead = data.projectRole("Tech lead")
		val assignment = data.assignment(engagement, data.volunteer("Grace"), developer)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${assignment.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"projectRoleId": "${lead.id}", "startDate": "2026-01-15"}"""
		}.andExpect { jsonPath("$.projectRoleId") { value(lead.id.toString()) } }

		mvc.delete("$path/${assignment.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${assignment.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `the volunteer and role must exist`() {
		add("""{"volunteerId": "00000000-0000-0000-0000-000000000000", "projectRoleId": "${developer.id}"}""")
			.andExpect { status { isBadRequest() } }
		add("""{"volunteerId": "${ada.id}", "projectRoleId": "00000000-0000-0000-0000-000000000000"}""")
			.andExpect { status { isBadRequest() } }
	}
}
