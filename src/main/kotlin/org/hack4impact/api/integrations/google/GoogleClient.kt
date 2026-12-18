package org.hack4impact.api.integrations.google

import com.google.auth.oauth2.GoogleCredentials
import org.springframework.http.HttpStatus
import org.springframework.web.client.RestClient
import java.util.Base64

data class GoogleUser(val recoveryEmail: String? = null)

class GoogleClient(
	private val http: RestClient,
	credentials: GoogleCredentials,
	admin: String,
	private val sender: String,
) {
	private val directory = credentials.createScoped(DIRECTORY_SCOPE).createDelegated(admin)
	private val gmail = credentials.createScoped(GMAIL_SCOPE).createDelegated(sender)

	fun findUser(email: String): GoogleUser? =
		http.get()
			.uri("$DIRECTORY_API/users/{email}", email)
			.headers { it.setBearerAuth(directory.token()) }
			.exchange { _, response ->
				if (response.statusCode == HttpStatus.NOT_FOUND) null else response.bodyTo(GoogleUser::class.java)
			}

	fun createUser(email: String, firstName: String, lastName: String, recoveryEmail: String, password: String) {
		val user = mapOf(
			"primaryEmail" to email,
			"name" to mapOf("givenName" to firstName, "familyName" to lastName),
			"recoveryEmail" to recoveryEmail,
			"password" to password,
			"changePasswordAtNextLogin" to true,
		)
		http.post()
			.uri("$DIRECTORY_API/users")
			.headers { it.setBearerAuth(directory.token()) }
			.body(user)
			.retrieve()
			.toBodilessEntity()
	}

	fun resetPassword(email: String, password: String) {
		http.put()
			.uri("$DIRECTORY_API/users/{email}", email)
			.headers { it.setBearerAuth(directory.token()) }
			.body(mapOf("password" to password, "changePasswordAtNextLogin" to true))
			.retrieve()
			.toBodilessEntity()
	}

	fun sendEmail(to: String, subject: String, text: String) {
		val message = "From: $sender\r\nTo: $to\r\nSubject: $subject\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n$text"
		http.post()
			.uri("$GMAIL_API/users/me/messages/send")
			.headers { it.setBearerAuth(gmail.token()) }
			.body(mapOf("raw" to Base64.getUrlEncoder().encodeToString(message.toByteArray())))
			.retrieve()
			.toBodilessEntity()
	}

	private fun GoogleCredentials.token(): String {
		refreshIfExpired()
		return accessToken!!.tokenValue
	}

	companion object {
		private const val DIRECTORY_API = "https://admin.googleapis.com/admin/directory/v1"
		private const val GMAIL_API = "https://gmail.googleapis.com/gmail/v1"
		private const val DIRECTORY_SCOPE = "https://www.googleapis.com/auth/admin.directory.user"
		private const val GMAIL_SCOPE = "https://www.googleapis.com/auth/gmail.send"
	}
}
