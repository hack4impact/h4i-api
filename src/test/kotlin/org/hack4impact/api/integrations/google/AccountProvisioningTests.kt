package org.hack4impact.api.integrations.google

import com.google.auth.oauth2.AccessToken
import com.google.auth.oauth2.GoogleCredentials
import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.joinrequests.JoinRequest
import org.hack4impact.api.joinrequests.JoinRequestApproved
import org.hack4impact.api.joinrequests.JoinRequestRepository
import org.hack4impact.api.joinrequests.JoinRequestStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.time.Instant

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
class AccountProvisioningTests(
	@Autowired private val data: TestData,
	@Autowired private val joinRequests: JoinRequestRepository,
) {
	private val user = "https://admin.googleapis.com/admin/directory/v1/users/ada%40hack4impact.org"
	private lateinit var google: MockRestServiceServer
	private lateinit var provisioning: AccountProvisioning
	private lateinit var request: JoinRequest

	@BeforeEach
	fun setUp() {
		data.clear()
		val http = RestClient.builder()
		google = MockRestServiceServer.bindTo(http).build()
		val credentials = GoogleCredentials.create(AccessToken("token", null))
		val client = GoogleClient(http.build(), credentials, "admin@hack4impact.org", "accounts@hack4impact.org")
		provisioning = AccountProvisioning(joinRequests, client)
		request = joinRequests.save(
			JoinRequest(
				chapterId = data.chapter("umd").id!!,
				firstName = "Ada",
				lastName = "Lovelace",
				personalEmail = "ada@example.com",
				status = JoinRequestStatus.approved,
				orgEmail = "ada@hack4impact.org",
				decidedBy = "grace@hack4impact.org",
				decidedAt = Instant.now(),
			),
		)
	}

	private fun expectWelcomeEmail() {
		google.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/me/messages/send"))
			.andExpect(method(HttpMethod.POST))
			.andRespond(withSuccess())
	}

	private fun status() = joinRequests.findByIdOrNull(request.id!!)!!.status

	@Test
	fun `creates the account and emails a temporary password`() {
		google.expect(requestTo(user)).andRespond(withStatus(HttpStatus.NOT_FOUND))
		google.expect(requestTo("https://admin.googleapis.com/admin/directory/v1/users"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(jsonPath("$.primaryEmail").value("ada@hack4impact.org"))
			.andExpect(jsonPath("$.recoveryEmail").value("ada@example.com"))
			.andExpect(jsonPath("$.changePasswordAtNextLogin").value(true))
			.andRespond(withSuccess())
		expectWelcomeEmail()

		provisioning.on(JoinRequestApproved(request.id!!))

		google.verify()
		assertEquals(JoinRequestStatus.completed, status())
	}

	@Test
	fun `running again resets the password of the account it created`() {
		google.expect(requestTo(user))
			.andRespond(withSuccess("""{"recoveryEmail": "ada@example.com"}""", MediaType.APPLICATION_JSON))
		google.expect(requestTo(user)).andExpect(method(HttpMethod.PUT)).andRespond(withSuccess())
		expectWelcomeEmail()

		provisioning.on(JoinRequestApproved(request.id!!))

		google.verify()
		assertEquals(JoinRequestStatus.completed, status())
	}

	@Test
	fun `leaves someone else's account alone`() {
		google.expect(requestTo(user))
			.andRespond(withSuccess("""{"recoveryEmail": "someone@example.com"}""", MediaType.APPLICATION_JSON))

		provisioning.on(JoinRequestApproved(request.id!!))

		google.verify()
		assertEquals(JoinRequestStatus.approved, status())
	}
}
