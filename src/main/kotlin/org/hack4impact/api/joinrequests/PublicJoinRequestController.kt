package org.hack4impact.api.joinrequests

import jakarta.validation.Valid
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.isPublic
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/public/join-requests")
class PublicJoinRequestController(
	private val chapters: ChapterRepository,
	private val joinRequests: JoinRequestRepository,
) {
	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	fun create(@Valid @RequestBody input: JoinRequestInput) {
		val chapter = chapters.findByCodeAndDeletedAtIsNull(input.chapterCode)?.takeIf { it.isPublic }
			?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No active or supported chapter ${input.chapterCode}")
		val request = JoinRequest(
			chapterId = chapter.id!!,
			firstName = input.firstName,
			lastName = input.lastName,
			personalEmail = input.personalEmail.lowercase(),
			status = JoinRequestStatus.pending,
			orgEmail = null,
			decidedBy = null,
			decidedAt = null,
		)
		joinRequests.save(request)
	}
}
