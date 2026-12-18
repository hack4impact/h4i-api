package org.hack4impact.api.chapters

import org.hack4impact.api.Source
import org.hack4impact.api.volunteers.VolunteerRepository
import org.hack4impact.api.volunteers.requireExists
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/chapters/{code}/memberships")
class MembershipController(
	private val chapters: ChapterRepository,
	private val memberships: MembershipRepository,
	private val volunteers: VolunteerRepository,
) {
	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping
	fun list(@PathVariable code: String): List<Membership> =
		memberships.findByChapterId(chapters.findByCodeOrThrow(code).id!!)

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{id}")
	fun get(@PathVariable code: String, @PathVariable id: UUID): Membership = findMembership(code, id)

	@PreAuthorize("@access.canManageChapter(#code, 'volunteers')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable code: String, @RequestBody input: MembershipInput): Membership {
		val chapter = chapters.findByCodeOrThrow(code)
		volunteers.requireExists(input.volunteerId)
		val membership = Membership(
			volunteerId = input.volunteerId,
			kind = MembershipKind.chapter,
			chapterId = chapter.id,
			startDate = input.startDate,
			endDate = input.endDate,
			source = Source.registered,
		)
		return memberships.save(membership)
	}

	@PreAuthorize("@access.canManageChapter(#code, 'volunteers')")
	@PutMapping("/{id}")
	fun update(
		@PathVariable code: String,
		@PathVariable id: UUID,
		@RequestBody input: MembershipUpdate,
	): Membership {
		val membership = findMembership(code, id).copy(startDate = input.startDate, endDate = input.endDate)
		return memberships.save(membership)
	}

	@PreAuthorize("@access.canManageChapter(#code, 'volunteers')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable code: String, @PathVariable id: UUID) {
		memberships.delete(findMembership(code, id))
	}

	private fun findMembership(code: String, id: UUID): Membership =
		memberships.findByIdAndChapterId(id, chapters.findByCodeOrThrow(code).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No membership $id in $code")
}
