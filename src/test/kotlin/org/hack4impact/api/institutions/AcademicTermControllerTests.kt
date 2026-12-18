package org.hack4impact.api.institutions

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
class AcademicTermControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val terms: AcademicTermRepository,
) {
	private lateinit var umd: Institution
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.academicInstitution("University of Maryland")
		path = "/api/institutions/${umd.id}/terms"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an academic term`() {
		add("""{"season": "fall", "year": 2026, "code": "F26", "startDate": "2026-08-31", "endDate": "2026-12-20"}""")
			.andExpect {
				status { isCreated() }
				jsonPath("$.season") { value("fall") }
			}
		val term = data.academicTerm(umd)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${term.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"season": "spring", "year": 2027, "code": "SP27", "startDate": "2027-01-25", "endDate": "2027-05-20"}"""
		}.andExpect { jsonPath("$.code") { value("SP27") } }

		mvc.delete("$path/${term.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${term.id}").andExpect { status { isNotFound() } }
	}
}
