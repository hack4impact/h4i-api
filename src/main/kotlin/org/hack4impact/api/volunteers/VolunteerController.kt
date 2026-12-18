package org.hack4impact.api.volunteers

import jakarta.validation.Valid
import org.hack4impact.api.Access
import org.hack4impact.api.Source
import org.hack4impact.api.projects.Project
import org.hack4impact.api.projects.ProjectRepository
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
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/volunteers")
class VolunteerController(
	private val volunteers: VolunteerRepository,
	private val projects: ProjectRepository,
	private val access: Access,
) {
	@PreAuthorize("hasRole('ADMIN')")
	@GetMapping
	fun list(): List<Volunteer> = volunteers.findByDeletedAtIsNull()

	@PreAuthorize("@access.canSeeVolunteer(#id)")
	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): Volunteer = hideNotesUnlessManaged(volunteers.findByIdOrThrow(id))

	@PreAuthorize("@access.canSeeVolunteer(#id)")
	@GetMapping("/{id}/projects")
	fun projects(@PathVariable id: UUID): List<Project> =
		projects.findCurrentByVolunteerId(volunteers.findByIdOrThrow(id).id!!)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: VolunteerInput): Volunteer {
		val volunteer = Volunteer(
			firstName = input.firstName,
			lastName = input.lastName,
			preferredName = input.preferredName,
			type = input.type,
			status = input.status,
			source = Source.registered,
			notes = input.notes,
		)
		return volunteers.save(volunteer)
	}

	@PreAuthorize("@access.canEditVolunteer(#id)")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: VolunteerInput): Volunteer {
		val current = volunteers.findByIdOrThrow(id)
		val canManage = access.canManageVolunteer(id)
		if (!canManage && (input.type != current.type || input.status != current.status)) {
			throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only leaders can change a volunteer's type or status")
		}
		val volunteer = current.copy(
			firstName = input.firstName,
			lastName = input.lastName,
			preferredName = input.preferredName,
			type = input.type,
			status = input.status,
			notes = if (canManage) input.notes else current.notes,
		)
		return hideNotesUnlessManaged(volunteers.save(volunteer))
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		val volunteer = volunteers.findByIdOrThrow(id)
		if (volunteers.hasOpenLinks(id)) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Volunteer $id still has open memberships or assignments")
		}
		volunteers.save(volunteer.copy(deletedAt = Instant.now()))
	}

	private fun hideNotesUnlessManaged(volunteer: Volunteer): Volunteer =
		if (access.canManageVolunteer(volunteer.id!!)) volunteer else volunteer.copy(notes = null)
}
