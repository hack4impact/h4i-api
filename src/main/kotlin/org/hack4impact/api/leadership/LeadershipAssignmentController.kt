package org.hack4impact.api.leadership

import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.findByCodeOrThrow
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
@RequestMapping("/api/chapters/{code}/leadership-assignments")
class LeadershipAssignmentController(
	private val chapters: ChapterRepository,
	private val assignments: LeadershipAssignmentRepository,
	private val volunteers: VolunteerRepository,
	private val roles: LeadershipRoleRepository,
) {
	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping
	fun list(@PathVariable code: String): List<LeadershipAssignment> =
		assignments.findByChapterId(chapters.findByCodeOrThrow(code).id!!)

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{id}")
	fun get(@PathVariable code: String, @PathVariable id: UUID): LeadershipAssignment = findAssignment(code, id)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable code: String, @RequestBody input: LeadershipAssignmentInput): LeadershipAssignment {
		val chapter = chapters.findByCodeOrThrow(code)
		volunteers.requireExists(input.volunteerId)
		requireRoleExists(input.leadershipRoleId)
		val assignment = LeadershipAssignment(
			volunteerId = input.volunteerId,
			chapterId = chapter.id!!,
			leadershipRoleId = input.leadershipRoleId,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return assignments.save(assignment)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{id}")
	fun update(
		@PathVariable code: String,
		@PathVariable id: UUID,
		@RequestBody input: LeadershipAssignmentUpdate,
	): LeadershipAssignment {
		requireRoleExists(input.leadershipRoleId)
		val assignment = findAssignment(code, id).copy(
			leadershipRoleId = input.leadershipRoleId,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return assignments.save(assignment)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable code: String, @PathVariable id: UUID) {
		assignments.delete(findAssignment(code, id))
	}

	private fun findAssignment(code: String, id: UUID): LeadershipAssignment =
		assignments.findByIdAndChapterId(id, chapters.findByCodeOrThrow(code).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No leadership assignment $id in $code")

	private fun requireRoleExists(roleId: UUID) {
		if (!roles.existsById(roleId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No leadership role $roleId")
		}
	}
}
