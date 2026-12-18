package org.hack4impact.api.integrations.google

import org.hack4impact.api.joinrequests.JoinRequest
import org.hack4impact.api.joinrequests.JoinRequestApproved
import org.hack4impact.api.joinrequests.JoinRequestRepository
import org.hack4impact.api.joinrequests.JoinRequestStatus
import org.slf4j.LoggerFactory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.modulith.events.ApplicationModuleListener
import java.security.SecureRandom
import java.util.Base64

class AccountProvisioning(
	private val joinRequests: JoinRequestRepository,
	private val google: GoogleClient,
) {
	private val log = LoggerFactory.getLogger(javaClass)

	@ApplicationModuleListener
	fun on(event: JoinRequestApproved) {
		val request = joinRequests.findByIdOrNull(event.joinRequestId)
		if (request?.status != JoinRequestStatus.approved) return
		val email = request.orgEmail!!
		val password = temporaryPassword()
		val existing = google.findUser(email)
		when {
			existing == null ->
				google.createUser(email, request.firstName, request.lastName, request.personalEmail, password)
			existing.recoveryEmail.equals(request.personalEmail, ignoreCase = true) ->
				google.resetPassword(email, password)
			else -> {
				log.warn("Didn't create {} for join request {}: it already belongs to someone else", email, request.id)
				return
			}
		}
		google.sendEmail(request.personalEmail, "Your Hack4Impact account", welcome(request, password))
		joinRequests.save(request.copy(status = JoinRequestStatus.completed))
	}

	private fun temporaryPassword(): String =
		Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(12).also(SecureRandom()::nextBytes))

	private fun welcome(request: JoinRequest, password: String) = """
		Hi ${request.firstName},

		Your Hack4Impact account is ready.

		Email: ${request.orgEmail}
		Temporary password: $password

		Sign in at https://accounts.google.com. You'll be asked to choose a new password.
	""".trimIndent()
}
