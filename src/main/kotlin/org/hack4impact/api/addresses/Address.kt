package org.hack4impact.api.addresses

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@Table("addresses")
data class Address(
	@Id val id: UUID? = null,
	val name: String?,
	val line1: String?,
	val line2: String?,
	val city: String?,
	val regionCode: String,
	val postalCode: String,
	val countryCode: String,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface AddressRepository : ListCrudRepository<Address, UUID>

fun AddressRepository.requireExists(id: UUID?) {
	if (id != null && !existsById(id)) {
		throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No address $id")
	}
}

data class AddressInput(
	val name: String? = null,
	val line1: String? = null,
	val line2: String? = null,
	val city: String? = null,
	@field:NotBlank val regionCode: String,
	@field:NotBlank val postalCode: String,
	val countryCode: String,
)

data class PublicAddress(
	val name: String?,
	val line1: String?,
	val line2: String?,
	val city: String?,
	val regionCode: String,
	val postalCode: String,
	val countryCode: String,
)

fun Address.toPublic() = PublicAddress(
	name = name,
	line1 = line1,
	line2 = line2,
	city = city,
	regionCode = regionCode,
	postalCode = postalCode,
	countryCode = countryCode,
)
