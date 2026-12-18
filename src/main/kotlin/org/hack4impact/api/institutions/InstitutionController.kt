package org.hack4impact.api.institutions

import jakarta.validation.Valid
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
import java.util.UUID

@RestController
@RequestMapping("/api/institutions")
class InstitutionController(
	private val institutions: InstitutionRepository,
	private val addresses: AddressRepository,
) {
	@GetMapping
	fun list(): List<Institution> = institutions.findAll()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): Institution = institutions.findByIdOrThrow(id)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: InstitutionInput): Institution {
		addresses.requireExists(input.addressId)
		return institutions.save(Institution(name = input.name, addressId = input.addressId))
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: InstitutionInput): Institution {
		addresses.requireExists(input.addressId)
		return institutions.save(institutions.findByIdOrThrow(id).copy(name = input.name, addressId = input.addressId))
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		institutions.delete(institutions.findByIdOrThrow(id))
	}
}
