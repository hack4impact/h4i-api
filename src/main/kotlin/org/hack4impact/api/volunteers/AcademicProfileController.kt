package org.hack4impact.api.volunteers

import jakarta.validation.Valid
import org.hack4impact.api.institutions.AcademicTermRepository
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
@RequestMapping("/api/volunteers/{volunteerId}/academic-profiles")
class AcademicProfileController(
	private val volunteers: VolunteerRepository,
	private val profiles: AcademicProfileRepository,
	private val terms: AcademicTermRepository,
) {
	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping
	fun list(@PathVariable volunteerId: UUID): List<AcademicProfile> =
		profiles.findByVolunteerId(volunteers.findByIdOrThrow(volunteerId).id!!)

	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping("/{id}")
	fun get(@PathVariable volunteerId: UUID, @PathVariable id: UUID): AcademicProfile = findProfile(volunteerId, id)

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable volunteerId: UUID, @Valid @RequestBody input: AcademicProfileInput): AcademicProfile {
		val volunteer = volunteers.findByIdOrThrow(volunteerId)
		requireTermExists(input.graduationTermId)
		val profile = AcademicProfile(
			volunteerId = volunteer.id!!,
			graduationTermId = input.graduationTermId,
			major = input.major,
			degreeType = input.degreeType,
		)
		return profiles.save(profile)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable volunteerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: AcademicProfileInput,
	): AcademicProfile {
		requireTermExists(input.graduationTermId)
		val profile = findProfile(volunteerId, id).copy(
			graduationTermId = input.graduationTermId,
			major = input.major,
			degreeType = input.degreeType,
		)
		return profiles.save(profile)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable volunteerId: UUID, @PathVariable id: UUID) {
		profiles.delete(findProfile(volunteerId, id))
	}

	private fun findProfile(volunteerId: UUID, id: UUID): AcademicProfile =
		profiles.findByIdAndVolunteerId(id, volunteers.findByIdOrThrow(volunteerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No academic profile $id for volunteer $volunteerId")

	private fun requireTermExists(termId: UUID?) {
		if (termId != null && !terms.existsById(termId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No academic term $termId")
		}
	}
}
