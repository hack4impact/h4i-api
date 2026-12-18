package org.hack4impact.api.joinrequests

import jakarta.validation.Valid
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.findByCodeOrThrow
import org.springframework.context.ApplicationEventPublisher
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/chapters/{code}/join-requests")
@PreAuthorize("@access.canManageChapter(#code, 'volunteers')")
class JoinRequestController(
	private val chapters: ChapterRepository,
	private val requests: JoinRequestRepository,
	private val events: ApplicationEventPublisher,
) {
	@GetMapping
	fun list(@PathVariable code: String): List<JoinRequest> =
		requests.findByChapterIdOrderByCreatedAt(chapters.findByCodeOrThrow(code).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable code: String, @PathVariable id: UUID): JoinRequest = findJoinRequest(code, id)

	@Transactional
	@PostMapping("/{id}/approve")
	fun approve(
		@PathVariable code: String,
		@PathVariable id: UUID,
		@Valid @RequestBody approval: JoinRequestApproval,
		@AuthenticationPrincipal token: Jwt,
	): JoinRequest {
		val request = decide(findJoinRequest(code, id), JoinRequestStatus.approved, token)
		val approved = requests.save(request.copy(orgEmail = approval.orgEmail.lowercase()))
		events.publishEvent(JoinRequestApproved(id))
		return approved
	}

	@PostMapping("/{id}/reject")
	fun reject(@PathVariable code: String, @PathVariable id: UUID, @AuthenticationPrincipal token: Jwt): JoinRequest =
		requests.save(decide(findJoinRequest(code, id), JoinRequestStatus.rejected, token))

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping("/{id}/complete")
	fun complete(@PathVariable code: String, @PathVariable id: UUID): JoinRequest {
		val request = findJoinRequest(code, id)
		if (request.status != JoinRequestStatus.approved) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Join request $id is ${request.status}, not approved")
		}
		return requests.save(request.copy(status = JoinRequestStatus.completed))
	}

	private fun decide(request: JoinRequest, status: JoinRequestStatus, token: Jwt): JoinRequest {
		if (request.status != JoinRequestStatus.pending) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Join request ${request.id} is already ${request.status}")
		}
		return request.copy(status = status, decidedBy = token.getClaimAsString("email"), decidedAt = Instant.now())
	}

	private fun findJoinRequest(code: String, id: UUID): JoinRequest =
		requests.findByIdAndChapterId(id, chapters.findByCodeOrThrow(code).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No join request $id in $code")
}
