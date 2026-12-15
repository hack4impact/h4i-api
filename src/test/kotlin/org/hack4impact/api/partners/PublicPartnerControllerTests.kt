package org.hack4impact.api.partners

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hamcrest.Matchers.containsInAnyOrder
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
class PublicPartnerControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val partners: PartnerRepository,
) {
	private fun partner(name: String, status: PartnerStatus) =
		partners.save(data.partner(name).copy(status = status, email = "private@example.org", ein = "12-3456789"))

	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists partners that are not suspended without private fields`() {
		partner("Food Bank", PartnerStatus.active)
		partner("Library", PartnerStatus.inactive)
		partner("Shelter", PartnerStatus.unknown)
		val suspended = partner("Clinic", PartnerStatus.suspended)

		mvc.get("/api/public/partners").andExpect {
			jsonPath("$[*].name") { value(containsInAnyOrder("Food Bank", "Library", "Shelter")) }
			jsonPath("$[0].email") { doesNotExist() }
			jsonPath("$[0].ein") { doesNotExist() }
		}
		mvc.get("/api/public/partners/${suspended.id}").andExpect { status { isNotFound() } }
	}
}
