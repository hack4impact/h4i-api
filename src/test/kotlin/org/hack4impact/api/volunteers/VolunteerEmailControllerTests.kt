package org.hack4impact.api.volunteers

import org.hack4impact.api.Source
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
class VolunteerEmailControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val emails: VolunteerEmailRepository,
) {
	private lateinit var ada: Volunteer
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		ada = data.volunteer("Ada")
		path = "/api/volunteers/${ada.id}/emails"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an email`() {
		add("""{"email": "Ada@Example.org", "type": "personal", "isPrimary": true}""").andExpect {
			status { isCreated() }
			jsonPath("$.email") { value("ada@example.org") }
			jsonPath("$.type") { value("personal") }
			jsonPath("$.source") { value("registered") }
		}
		val email = emails.save(
			VolunteerEmail(
				volunteerId = ada.id!!,
				email = "ada@umd.edu",
				type = EmailType.school,
				isPrimary = false,
				source = Source.registered,
			),
		)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${email.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"email": "ada@terpmail.umd.edu", "type": "school", "isPrimary": false}"""
		}.andExpect { jsonPath("$.email") { value("ada@terpmail.umd.edu") } }

		mvc.delete("$path/${email.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${email.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `emails are unique and one is primary`() {
		add("""{"email": "ada@example.org", "type": "personal", "isPrimary": true}""").andExpect { status { isCreated() } }
		add("""{"email": "ada@example.org", "type": "personal", "isPrimary": false}""").andExpect {
			status { isConflict() }
			jsonPath("$.constraint") { value("volunteer_emails_email_source_key") }
		}
		add("""{"email": "ada@other.org", "type": "personal", "isPrimary": true}""").andExpect {
			status { isConflict() }
			jsonPath("$.constraint") { value("one_primary_email_per_volunteer") }
		}
	}

	@Test
	fun `a registered email can match an imported one`() {
		emails.save(
			VolunteerEmail(
				volunteerId = data.volunteer("Imported Ada").id!!,
				email = "ada@example.org",
				type = EmailType.personal,
				isPrimary = true,
				source = Source.imported,
			),
		)
		add("""{"email": "ada@example.org", "type": "personal", "isPrimary": true}""").andExpect { status { isCreated() } }
	}

	@Test
	fun `invalid emails are a 400`() {
		add("""{"email": "not-an-email", "type": "personal", "isPrimary": false}""").andExpect { status { isBadRequest() } }
	}

	@Test
	fun `a deleted volunteer's emails are hidden`() {
		mvc.delete("/api/volunteers/${ada.id}")
		mvc.get(path).andExpect { status { isNotFound() } }
	}
}
