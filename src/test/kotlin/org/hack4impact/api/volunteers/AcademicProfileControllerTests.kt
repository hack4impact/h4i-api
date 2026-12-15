package org.hack4impact.api.volunteers

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.institutions.AcademicTerm
import org.hack4impact.api.institutions.AcademicTermRepository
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
class AcademicProfileControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val profiles: AcademicProfileRepository,
	@Autowired private val terms: AcademicTermRepository,
) {
	private lateinit var ada: Volunteer
	private lateinit var spring27: AcademicTerm
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		ada = data.volunteer("Ada")
		spring27 = data.academicTerm(data.academicInstitution("University of Maryland"))
		path = "/api/volunteers/${ada.id}/academic-profiles"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an academic profile`() {
		add("""{"major": "Computer Science", "degreeType": "BS", "graduationTermId": "${spring27.id}"}""").andExpect {
			status { isCreated() }
			jsonPath("$.graduationTermId") { value(spring27.id.toString()) }
		}
		val profile = profiles.save(
			AcademicProfile(volunteerId = ada.id!!, graduationTermId = null, major = "Mathematics", degreeType = "BA"),
		)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${profile.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"major": "Statistics", "degreeType": "BS"}"""
		}.andExpect { jsonPath("$.major") { value("Statistics") } }

		mvc.delete("$path/${profile.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${profile.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `the graduation term must exist`() {
		add("""{"major": "CS", "degreeType": "BS", "graduationTermId": "00000000-0000-0000-0000-000000000000"}""")
			.andExpect { status { isBadRequest() } }
	}
}
