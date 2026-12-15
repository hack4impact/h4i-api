package org.hack4impact.api.volunteers

import jakarta.validation.Valid
import org.hack4impact.api.Source
import org.springframework.http.HttpStatus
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
) {
	@GetMapping
	fun list(@PathVariable volunteerId: UUID): List<VolunteerEmail> =
		emails.findByVolunteerId(volunteers.findByIdOrThrow(volunteerId).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable volunteerId: UUID, @PathVariable id: UUID): VolunteerEmail = findEmail(volunteerId, id)

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable volunteerId: UUID, @Valid @RequestBody input: VolunteerEmailInput): VolunteerEmail {
		val email = VolunteerEmail(
			volunteerId = volunteers.findByIdOrThrow(volunteerId).id!!,
			email = input.email.lowercase(),
			type = input.type,
			isPrimary = input.isPrimary,
			source = Source.registered,
		)
		return emails.save(email)
	}

	@PutMapping("/{id}")
	fun update(
		@PathVariable volunteerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: VolunteerEmailInput,
	): VolunteerEmail {
		val email = findEmail(volunteerId, id).copy(
			email = input.email.lowercase(),
			type = input.type,
			isPrimary = input.isPrimary,
		)
		return emails.save(email)
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable volunteerId: UUID, @PathVariable id: UUID) {
		emails.delete(findEmail(volunteerId, id))
	}

	private fun findEmail(volunteerId: UUID, id: UUID): VolunteerEmail =
		emails.findByIdAndVolunteerId(id, volunteers.findByIdOrThrow(volunteerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No email $id for volunteer $volunteerId")
}
