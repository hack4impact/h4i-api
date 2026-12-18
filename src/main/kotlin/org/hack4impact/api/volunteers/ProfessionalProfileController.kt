package org.hack4impact.api.volunteers

import jakarta.validation.Valid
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
@RequestMapping("/api/volunteers/{volunteerId}/professional-profiles")
class ProfessionalProfileController(
	private val volunteers: VolunteerRepository,
	private val profiles: ProfessionalProfileRepository,
) {
	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping
	fun list(@PathVariable volunteerId: UUID): List<ProfessionalProfile> =
		profiles.findByVolunteerId(volunteers.findByIdOrThrow(volunteerId).id!!)

	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping("/{id}")
	fun get(@PathVariable volunteerId: UUID, @PathVariable id: UUID): ProfessionalProfile = findProfile(volunteerId, id)

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(
		@PathVariable volunteerId: UUID,
		@Valid @RequestBody input: ProfessionalProfileInput,
	): ProfessionalProfile {
		val profile = ProfessionalProfile(
			volunteerId = volunteers.findByIdOrThrow(volunteerId).id!!,
			employer = input.employer,
			jobTitle = input.jobTitle,
		)
		return profiles.save(profile)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable volunteerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: ProfessionalProfileInput,
	): ProfessionalProfile {
		val profile = findProfile(volunteerId, id).copy(employer = input.employer, jobTitle = input.jobTitle)
		return profiles.save(profile)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable volunteerId: UUID, @PathVariable id: UUID) {
		profiles.delete(findProfile(volunteerId, id))
	}

	private fun findProfile(volunteerId: UUID, id: UUID): ProfessionalProfile =
		profiles.findByIdAndVolunteerId(id, volunteers.findByIdOrThrow(volunteerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No professional profile $id for volunteer $volunteerId")
}
