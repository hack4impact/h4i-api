package org.hack4impact.api.partners

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("partner_contacts")
data class PartnerContact(
	@Id val id: UUID? = null,
	val partnerId: UUID,
	val firstName: String,
	val lastName: String,
	val title: String,
	val email: String?,
	val phone: String?,
	val isPrimary: Boolean,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface PartnerContactRepository : ListCrudRepository<PartnerContact, UUID> {
	fun findByPartnerId(partnerId: UUID): List<PartnerContact>

	fun findByIdAndPartnerId(id: UUID, partnerId: UUID): PartnerContact?
}

data class PartnerContactInput(
	@field:NotBlank val firstName: String,
	@field:NotBlank val lastName: String,
	@field:NotBlank val title: String,
	val email: String? = null,
	val phone: String? = null,
	val isPrimary: Boolean,
)
