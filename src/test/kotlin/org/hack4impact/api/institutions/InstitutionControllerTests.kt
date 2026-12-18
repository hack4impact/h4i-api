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
class InstitutionControllerTests(@Autowired private val mvc: MockMvc, @Autowired private val data: TestData) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `creates, reads, updates and deletes an academic institution`() {
		mvc.post("/api/institutions") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "University of Maryland"}"""
		}.andExpect { status { isCreated() } }
		val gt = data.academicInstitution("Georgia Tech")

		mvc.get("/api/institutions").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/institutions/${gt.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Georgia Institute of Technology"}"""
		}.andExpect { jsonPath("$.name") { value("Georgia Institute of Technology") } }

		mvc.delete("/api/institutions/${gt.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/institutions/${gt.id}").andExpect { status { isNotFound() } }
	}
}
