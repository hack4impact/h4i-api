package org.hack4impact.api.institutions

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class PublicInstitutionControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists academic institutions by name only`() {
		val umd = data.academicInstitution("University of Maryland")

		mvc.get("/api/public/institutions").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].name") { value("University of Maryland") }
			jsonPath("$[0].addressId") { doesNotExist() }
		}
		mvc.get("/api/public/institutions/${umd.id}").andExpect { jsonPath("$.name") { value("University of Maryland") } }
	}
}
