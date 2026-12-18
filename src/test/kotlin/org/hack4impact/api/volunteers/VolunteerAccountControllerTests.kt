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
@WithMockUser(roles = ["ADMIN"])
class VolunteerAccountControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val accounts: VolunteerAccountRepository,
) {
	private lateinit var ada: Volunteer
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		ada = data.volunteer("Ada")
		path = "/api/volunteers/${ada.id}/accounts"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an account`() {
		add("""{"provider": "github", "externalId": "ada"}""").andExpect {
			status { isCreated() }
			jsonPath("$.provider") { value("github") }
		}
		val account = accounts.save(
			VolunteerAccount(
				volunteerId = ada.id!!,
				provider = AccountProvider.slack,
				externalId = "U123",
				source = Source.registered,
			),
		)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${account.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"provider": "slack", "externalId": "U456"}"""
		}.andExpect { jsonPath("$.externalId") { value("U456") } }

		mvc.delete("$path/${account.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${account.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `an account belongs to one volunteer`() {
		add("""{"provider": "github", "externalId": "ada"}""").andExpect { status { isCreated() } }
		mvc.post("/api/volunteers/${data.volunteer("Grace").id}/accounts") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"provider": "github", "externalId": "ada"}"""
		}.andExpect { status { isConflict() } }
	}

	@Test
	fun `a registered account can match an imported one`() {
		accounts.save(
			VolunteerAccount(
				volunteerId = data.volunteer("Imported Ada").id!!,
				provider = AccountProvider.google,
				externalId = "123",
				source = Source.imported,
			),
		)
		add("""{"provider": "google", "externalId": "123"}""").andExpect { status { isCreated() } }
	}
}
