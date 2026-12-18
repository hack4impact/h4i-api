package org.hack4impact.api.projects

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
@WithMockUser(roles = ["ADMIN"])
class ProjectRoleControllerTests(@Autowired private val mvc: MockMvc, @Autowired private val data: TestData) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `creates, reads, updates and deletes a project role`() {
		mvc.post("/api/project-roles") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Developer", "isLead": false}"""
		}.andExpect {
			status { isCreated() }
			jsonPath("$.isLead") { value(false) }
		}
		val role = data.projectRole("Tech lead")

		mvc.put("/api/project-roles/${role.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Tech lead", "isLead": true}"""
		}.andExpect { jsonPath("$.isLead") { value(true) } }

		mvc.get("/api/project-roles").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.delete("/api/project-roles/${role.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/project-roles/${role.id}").andExpect { status { isNotFound() } }
	}
}
