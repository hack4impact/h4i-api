package org.hack4impact.api.institutions

import org.hack4impact.api.addresses.AddressRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/public/institutions")
class PublicInstitutionController(
	private val institutions: InstitutionRepository,
	private val addresses: AddressRepository,
) {
	@GetMapping
	fun list(): List<PublicInstitution> = institutions.findAll().toPublic(addresses)

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): PublicInstitution {
		val institution = institutions.findByIdOrThrow(id)
		return institution.toPublic(institution.addressId?.let { addresses.findByIdOrNull(it) })
	}
}
