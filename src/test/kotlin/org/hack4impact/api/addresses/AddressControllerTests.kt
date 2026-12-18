package org.hack4impact.api.addresses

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
class AddressControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val addresses: AddressRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	private fun create(body: String) = mvc.post("/api/addresses") {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	private fun address(): Address = addresses.save(
		Address(
			name = null,
			line1 = "1 Main St",
			line2 = null,
			city = "College Park",
			regionCode = "MD",
			postalCode = "20742",
			countryCode = "US",
		),
	)

	@Test
	fun `creates, reads, updates and deletes an address`() {
		create("""{"line1": "1 Main St", "city": "Atlanta", "regionCode": "GA", "postalCode": "30332", "countryCode": "US"}""").andExpect {
			status { isCreated() }
			jsonPath("$.countryCode") { value("US") }
		}
		val address = address()

		mvc.get("/api/addresses").andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("/api/addresses/${address.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"line1": "2 Main St", "regionCode": "MD", "postalCode": "20742", "countryCode": "US"}"""
		}.andExpect { jsonPath("$.line1") { value("2 Main St") } }

		mvc.delete("/api/addresses/${address.id}").andExpect { status { isNoContent() } }
		mvc.get("/api/addresses/${address.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `academic institutions and partners point at an existing address`() {
		val address = address()
		mvc.post("/api/partners") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "Food Bank", "addressId": "${address.id}", "status": "active"}"""
		}.andExpect { jsonPath("$.addressId") { value(address.id.toString()) } }
		mvc.post("/api/institutions") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "UMD", "addressId": "00000000-0000-0000-0000-000000000000"}"""
		}.andExpect { status { isBadRequest() } }
	}
}
