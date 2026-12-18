package org.hack4impact.api.volunteers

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
class ProfessionalProfileControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val profiles: ProfessionalProfileRepository,
) {
	private lateinit var ada: Volunteer
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		ada = data.volunteer("Ada")
		path = "/api/volunteers/${ada.id}/professional-profiles"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a professional profile`() {
		add("""{"employer": "Acme", "jobTitle": "Engineer"}""").andExpect { status { isCreated() } }
		val profile = profiles.save(ProfessionalProfile(volunteerId = ada.id!!, employer = "Globex", jobTitle = "Analyst"))

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${profile.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"employer": "Globex", "jobTitle": "Senior Analyst"}"""
		}.andExpect { jsonPath("$.jobTitle") { value("Senior Analyst") } }

		mvc.delete("$path/${profile.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${profile.id}").andExpect { status { isNotFound() } }
	}
}
