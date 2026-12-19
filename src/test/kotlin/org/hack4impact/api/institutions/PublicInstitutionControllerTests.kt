package org.hack4impact.api.institutions

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.addresses.Address
import org.hack4impact.api.addresses.AddressRepository
import org.hamcrest.Matchers.nullValue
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
	@Autowired private val institutions: InstitutionRepository,
	@Autowired private val addresses: AddressRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists academic institutions with their addresses`() {
		val address = addresses.save(
			Address(
				name = null,
				line1 = null,
				line2 = null,
				city = "College Park",
				regionCode = "MD",
				postalCode = "20742",
				countryCode = "US",
			),
		)
		val umd = institutions.save(data.academicInstitution("University of Maryland").copy(addressId = address.id))
		val gt = data.academicInstitution("Georgia Tech")

		mvc.get("/api/public/institutions").andExpect {
			jsonPath("$.length()") { value(2) }
			jsonPath("$[0].addressId") { doesNotExist() }
		}
		mvc.get("/api/public/institutions/${umd.id}").andExpect {
			jsonPath("$.address.city") { value("College Park") }
			jsonPath("$.address.id") { doesNotExist() }
		}
		mvc.get("/api/public/institutions/${gt.id}").andExpect { jsonPath("$.address") { value(nullValue()) } }
	}
}
