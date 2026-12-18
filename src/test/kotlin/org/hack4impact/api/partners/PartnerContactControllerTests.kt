package org.hack4impact.api.partners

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
class PartnerContactControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val contacts: PartnerContactRepository,
) {
	private lateinit var foodBank: Partner
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		foodBank = data.partner("Food Bank")
		path = "/api/partners/${foodBank.id}/contacts"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes a contact`() {
		add("""{"firstName": "Pat", "lastName": "Lee", "title": "Director", "email": "pat@food.example", "isPrimary": true}""")
			.andExpect {
				status { isCreated() }
				jsonPath("$.isPrimary") { value(true) }
			}
		val contact = contacts.save(
			PartnerContact(
				partnerId = foodBank.id!!,
				firstName = "Sam",
				lastName = "Ng",
				title = "Volunteer lead",
				email = null,
				phone = "555-0100",
				isPrimary = false,
			),
		)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${contact.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"firstName": "Sam", "lastName": "Ng", "title": "Coordinator", "phone": "555-0100", "isPrimary": false}"""
		}.andExpect { jsonPath("$.title") { value("Coordinator") } }

		mvc.delete("$path/${contact.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${contact.id}").andExpect { status { isNotFound() } }
	}
}
