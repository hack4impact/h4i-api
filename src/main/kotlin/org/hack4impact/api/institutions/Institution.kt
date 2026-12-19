package org.hack4impact.api.institutions

import jakarta.validation.constraints.NotBlank
import org.hack4impact.api.addresses.Address
import org.hack4impact.api.addresses.AddressRepository
import org.hack4impact.api.addresses.PublicAddress
import org.hack4impact.api.addresses.toPublic
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

@Table("academic_institutions")
data class Institution(
	@Id val id: UUID? = null,
	val name: String,
	val addressId: UUID?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface InstitutionRepository : ListCrudRepository<Institution, UUID>

fun InstitutionRepository.findByIdOrThrow(id: UUID): Institution =
	findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No academic institution $id")

data class InstitutionInput(
	@field:NotBlank val name: String,
	val addressId: UUID? = null,
)

data class PublicInstitution(
	val id: UUID,
	val name: String,
	val address: PublicAddress?,
)

fun Institution.toPublic(address: Address?) = PublicInstitution(id = id!!, name = name, address = address?.toPublic())

fun List<Institution>.toPublic(addresses: AddressRepository): List<PublicInstitution> {
	val byId = addresses.findAllById(mapNotNull { it.addressId }).associateBy { it.id }
	return map { it.toPublic(byId[it.addressId]) }
}
