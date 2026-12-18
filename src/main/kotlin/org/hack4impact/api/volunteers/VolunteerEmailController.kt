package org.hack4impact.api.volunteers

import jakarta.validation.Valid
import org.hack4impact.api.Access
import org.hack4impact.api.Source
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
@RequestMapping("/api/volunteers/{volunteerId}/emails")
class VolunteerEmailController(
	private val volunteers: VolunteerRepository,
	private val emails: VolunteerEmailRepository,
	private val access: Access,
) {
	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping
	fun list(@PathVariable volunteerId: UUID): List<VolunteerEmail> =
		emails.findByVolunteerId(volunteers.findByIdOrThrow(volunteerId).id!!)

	@PreAuthorize("@access.canSeeVolunteer(#volunteerId)")
	@GetMapping("/{id}")
	fun get(@PathVariable volunteerId: UUID, @PathVariable id: UUID): VolunteerEmail = findEmail(volunteerId, id)

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable volunteerId: UUID, @Valid @RequestBody input: VolunteerEmailInput): VolunteerEmail {
		requireAdminForOrg(input.type)
		val email = VolunteerEmail(
			volunteerId = volunteers.findByIdOrThrow(volunteerId).id!!,
			email = input.email.lowercase(),
			type = input.type,
			isPrimary = input.isPrimary,
			source = Source.registered,
		)
		return emails.save(email)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable volunteerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: VolunteerEmailInput,
	): VolunteerEmail {
		val current = findEmail(volunteerId, id)
		requireAdminForOrg(current.type, input.type)
		val email = current.copy(
			email = input.email.lowercase(),
			type = input.type,
			isPrimary = input.isPrimary,
		)
		return emails.save(email)
	}

	@PreAuthorize("@access.canEditVolunteer(#volunteerId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable volunteerId: UUID, @PathVariable id: UUID) {
		val email = findEmail(volunteerId, id)
		requireAdminForOrg(email.type)
		emails.delete(email)
	}

	private fun findEmail(volunteerId: UUID, id: UUID): VolunteerEmail =
		emails.findByIdAndVolunteerId(id, volunteers.findByIdOrThrow(volunteerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No email $id for volunteer $volunteerId")

	private fun requireAdminForOrg(vararg types: EmailType) {
		if (EmailType.org in types && !access.isAdmin()) {
			throw ResponseStatusException(HttpStatus.FORBIDDEN, "Only a Central Admin can change org emails")
		}
	}
}
