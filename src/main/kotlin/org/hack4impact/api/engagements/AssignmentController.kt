package org.hack4impact.api.engagements

import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.findByCodeOrThrow
import org.hack4impact.api.projects.ProjectRoleRepository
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
@RequestMapping("/api/chapters/{code}/engagements/{engagementId}/assignments")
class AssignmentController(
	private val chapters: ChapterRepository,
	private val engagements: EngagementRepository,
	private val assignments: AssignmentRepository,
	private val volunteers: VolunteerRepository,
	private val roles: ProjectRoleRepository,
) {
	@PreAuthorize("@access.canSeeChapter(#code) or @access.canManageTeam(#code, #engagementId)")
	@GetMapping
	fun list(@PathVariable code: String, @PathVariable engagementId: UUID): List<Assignment> =
		assignments.findByProjectEngagementId(findEngagement(code, engagementId).id!!)

	@PreAuthorize("@access.canSeeChapter(#code) or @access.canManageTeam(#code, #engagementId)")
	@GetMapping("/{id}")
	fun get(@PathVariable code: String, @PathVariable engagementId: UUID, @PathVariable id: UUID): Assignment =
		findAssignment(findEngagement(code, engagementId), id)

	@PreAuthorize("@access.canManageTeam(#code, #engagementId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(
		@PathVariable code: String,
		@PathVariable engagementId: UUID,
		@RequestBody input: AssignmentInput,
	): Assignment {
		val engagement = findEngagement(code, engagementId)
		volunteers.requireExists(input.volunteerId)
		requireRoleExists(input.projectRoleId)
		val assignment = Assignment(
			volunteerId = input.volunteerId,
			projectEngagementId = engagement.id!!,
			projectRoleId = input.projectRoleId,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return assignments.save(assignment)
	}

	@PreAuthorize("@access.canManageTeam(#code, #engagementId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable code: String,
		@PathVariable engagementId: UUID,
		@PathVariable id: UUID,
		@RequestBody input: AssignmentUpdate,
	): Assignment {
		requireRoleExists(input.projectRoleId)
		val assignment = findAssignment(findEngagement(code, engagementId), id).copy(
			projectRoleId = input.projectRoleId,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return assignments.save(assignment)
	}

	@PreAuthorize("@access.canManageTeam(#code, #engagementId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable code: String, @PathVariable engagementId: UUID, @PathVariable id: UUID) {
		assignments.delete(findAssignment(findEngagement(code, engagementId), id))
	}

	private fun findEngagement(code: String, engagementId: UUID): Engagement =
		engagements.findInChapterOrThrow(chapters.findByCodeOrThrow(code), engagementId)

	private fun findAssignment(engagement: Engagement, id: UUID): Assignment =
		assignments.findByIdAndProjectEngagementId(id, engagement.id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No assignment $id on engagement ${engagement.id}")

	private fun requireRoleExists(roleId: UUID) {
		if (!roles.existsById(roleId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No project role $roleId")
		}
	}
}
