package org.hack4impact.api.partners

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
@RequestMapping("/api/partners/{partnerId}/contacts")
class PartnerContactController(
	private val partners: PartnerRepository,
	private val contacts: PartnerContactRepository,
) {
	@PreAuthorize("@access.canManagePartner(#partnerId)")
	@GetMapping
	fun list(@PathVariable partnerId: UUID): List<PartnerContact> =
		contacts.findByPartnerId(partners.findByIdOrThrow(partnerId).id!!)

	@PreAuthorize("@access.canManagePartner(#partnerId)")
	@GetMapping("/{id}")
	fun get(@PathVariable partnerId: UUID, @PathVariable id: UUID): PartnerContact = findContact(partnerId, id)

	@PreAuthorize("@access.canManagePartner(#partnerId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable partnerId: UUID, @Valid @RequestBody input: PartnerContactInput): PartnerContact {
		val contact = PartnerContact(
			partnerId = partners.findByIdOrThrow(partnerId).id!!,
			firstName = input.firstName,
			lastName = input.lastName,
			title = input.title,
			email = input.email,
			phone = input.phone,
			isPrimary = input.isPrimary,
		)
		return contacts.save(contact)
	}

	@PreAuthorize("@access.canManagePartner(#partnerId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable partnerId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: PartnerContactInput,
	): PartnerContact {
		val contact = findContact(partnerId, id).copy(
			firstName = input.firstName,
			lastName = input.lastName,
			title = input.title,
			email = input.email,
			phone = input.phone,
			isPrimary = input.isPrimary,
		)
		return contacts.save(contact)
	}

	@PreAuthorize("@access.canManagePartner(#partnerId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable partnerId: UUID, @PathVariable id: UUID) {
		contacts.delete(findContact(partnerId, id))
	}

	private fun findContact(partnerId: UUID, id: UUID): PartnerContact =
		contacts.findByIdAndPartnerId(id, partners.findByIdOrThrow(partnerId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No contact $id for partner $partnerId")
}
