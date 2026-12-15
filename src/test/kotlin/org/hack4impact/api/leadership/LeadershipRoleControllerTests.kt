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
@WithMockUser
class LeadershipRoleControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val areas: LeadershipAreaRepository,
	@Autowired private val roles: LeadershipRoleRepository,
) {
	private lateinit var finance: LeadershipArea
	private lateinit var outreach: LeadershipArea

	@BeforeEach
	fun setUp() {
		data.clear()
		finance = areas.save(LeadershipArea(name = "Finance"))
		outreach = areas.save(LeadershipArea(name = "Outreach"))
	}

	@Test
	fun `creates, reads, updates and deletes a leadership area`() {
		mvc.post("/api/leadership-areas") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Recruiting"}"""
		}.andExpect { status { isCreated() } }

		mvc.get("/api/leadership-areas").andExpect { jsonPath("$.length()") { value(3) } }

		mvc.put("/api/leadership-areas/${finance.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Finance and budget"}"""
		}.andExpect { jsonPath("$.name") { value("Finance and budget") } }

		mvc.delete("/api/leadership-areas/${finance.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/leadership-areas/${finance.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `creates, reads, updates and deletes a leadership role with its areas`() {
		mvc.post("/api/leadership-roles") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Co-director", "areas": ["${finance.id}", "${outreach.id}"]}"""
		}.andExpect {
			status { isCreated() }
			jsonPath("$.areas.length()") { value(2) }
		}
		val role = roles.save(LeadershipRole(name = "Treasurer", areas = setOf(LeadershipRoleArea(finance.id!!))))

		mvc.get("/api/leadership-roles").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/leadership-roles/${role.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Treasurer", "areas": ["${outreach.id}"]}"""
		}.andExpect {
			jsonPath("$.areas.length()") { value(1) }
			jsonPath("$.areas[0]") { value(outreach.id.toString()) }
		}

		mvc.delete("/api/leadership-roles/${role.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/leadership-roles/${role.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `a role's areas must exist`() {
		mvc.post("/api/leadership-roles") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Director", "areas": ["00000000-0000-0000-0000-000000000000"]}"""
		}.andExpect { status { isBadRequest() } }
	}
}
