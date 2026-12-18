package org.hack4impact.api.leadership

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
class LeadershipRoleControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val roles: LeadershipRoleRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `creates, reads, updates and deletes a leadership role with its areas`() {
		mvc.post("/api/leadership-roles") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Executive Director", "areas": ["chapter", "volunteers"]}"""
		}.andExpect {
			status { isCreated() }
			jsonPath("$.areas.length()") { value(2) }
		}
		val role = roles.save(LeadershipRole(name = "Treasurer", areas = setOf(LeadershipRoleArea(LeadershipArea.finance))))

		mvc.get("/api/leadership-roles").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/leadership-roles/${role.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Treasurer", "areas": ["partners"]}"""
		}.andExpect {
			jsonPath("$.areas.length()") { value(1) }
			jsonPath("$.areas[0]") { value("partners") }
		}

		mvc.delete("/api/leadership-roles/${role.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/leadership-roles/${role.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `areas come from a fixed list`() {
		mvc.post("/api/leadership-roles") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Director", "areas": ["outreach"]}"""
		}.andExpect { status { isBadRequest() } }
	}
}
