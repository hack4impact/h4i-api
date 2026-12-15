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
@RequestMapping("/api/volunteers/{volunteerId}/accounts")
class VolunteerAccountController(
	private val volunteers: VolunteerRepository,
	private val accounts: VolunteerAccountRepository,
) {
	@GetMapping
	fun list(@PathVariable volunteerId: UUID): List<VolunteerAccount> =
		accounts.findByVolunteerId(volunteers.findByIdOrThrow(volunteerId).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable volunteerId: UUID, @PathVariable id: UUID): VolunteerAccount = findAccount(volunteerId, id)

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable volunteerId: UUID, @Valid @RequestBody input: VolunteerAccountInput): VolunteerAccount {
		val account = VolunteerAccount(
			volunteerId = volunteers.findByIdOrThrow(volunteerId).id!!,
			provider = input.provider,
			externalId = input.externalId,
			source = Source.registered,
		)
		return accounts.save(account)
	}

	@PutMapping("/{id}")
	fun update(
		@PathVariable volunteerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: VolunteerAccountInput,
	): VolunteerAccount {
		val account = findAccount(volunteerId, id).copy(provider = input.provider, externalId = input.externalId)
		return accounts.save(account)
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable volunteerId: UUID, @PathVariable id: UUID) {
		accounts.delete(findAccount(volunteerId, id))
	}

	private fun findAccount(volunteerId: UUID, id: UUID): VolunteerAccount =
		accounts.findByIdAndVolunteerId(id, volunteers.findByIdOrThrow(volunteerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No account $id for volunteer $volunteerId")
}
