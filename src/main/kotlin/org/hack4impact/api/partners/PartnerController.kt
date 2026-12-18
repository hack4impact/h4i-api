package org.hack4impact.api.partners

import jakarta.validation.Valid
import org.hack4impact.api.Source
import org.hack4impact.api.addresses.AddressRepository
import org.hack4impact.api.addresses.requireExists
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
@RequestMapping("/api/partners")
class PartnerController(
	private val partners: PartnerRepository,
	private val addresses: AddressRepository,
) {
	@GetMapping
	fun list(): List<Partner> = partners.findByDeletedAtIsNull()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): Partner = partners.findByIdOrThrow(id)

	@PreAuthorize("@access.hasArea('partners')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: PartnerInput): Partner {
		addresses.requireExists(input.addressId)
		val partner = Partner(
			name = input.name,
			description = input.description,
			website = input.website,
			email = input.email,
			ein = input.ein,
			addressId = input.addressId,
			status = input.status,
			source = Source.registered,
			notes = input.notes,
		)
		return partners.save(partner)
	}

	@PreAuthorize("@access.canManagePartner(#id)")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: PartnerInput): Partner {
		addresses.requireExists(input.addressId)
		val partner = partners.findByIdOrThrow(id).copy(
			name = input.name,
			description = input.description,
			website = input.website,
			email = input.email,
			ein = input.ein,
			addressId = input.addressId,
			status = input.status,
			notes = input.notes,
		)
		return partners.save(partner)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		val partner = partners.findByIdOrThrow(id)
		if (partners.hasOpenLinks(id)) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Partner $id still has open engagements")
		}
		partners.save(partner.copy(deletedAt = Instant.now()))
	}
}
