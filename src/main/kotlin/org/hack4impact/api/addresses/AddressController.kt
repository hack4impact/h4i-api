package org.hack4impact.api.addresses

import jakarta.validation.Valid
import org.springframework.data.repository.findByIdOrNull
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
@RequestMapping("/api/addresses")
class AddressController(private val addresses: AddressRepository) {
	@GetMapping
	fun list(): List<Address> = addresses.findAll()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): Address = findAddress(id)

	@PreAuthorize("@access.hasArea('partners')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: AddressInput): Address {
		val address = Address(
			name = input.name,
			line1 = input.line1,
			line2 = input.line2,
			city = input.city,
			regionCode = input.regionCode,
			postalCode = input.postalCode,
			countryCode = input.countryCode,
		)
		return addresses.save(address)
	}

	@PreAuthorize("@access.hasArea('partners')")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: AddressInput): Address {
		val address = findAddress(id).copy(
			name = input.name,
			line1 = input.line1,
			line2 = input.line2,
			city = input.city,
			regionCode = input.regionCode,
			postalCode = input.postalCode,
			countryCode = input.countryCode,
		)
		return addresses.save(address)
	}

	@PreAuthorize("@access.hasArea('partners')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		addresses.delete(findAddress(id))
	}

	private fun findAddress(id: UUID): Address =
		addresses.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No address $id")
}
