package org.hack4impact.api.partners

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.validation.constraints.NotBlank
import org.hack4impact.api.Source
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.Repository
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

enum class PartnerStatus { active, inactive, suspended, unknown }

@Table("partners")
data class Partner(
	@Id val id: UUID? = null,
	val name: String,
	val description: String?,
	val website: String?,
	val email: String?,
	val ein: String?,
	val addressId: UUID?,
	val status: PartnerStatus,
	val source: Source,
	val notes: String?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
	@JsonIgnore val deletedAt: Instant? = null,
)

interface PartnerRepository : Repository<Partner, UUID> {
	fun save(partner: Partner): Partner

	fun findByDeletedAtIsNull(): List<Partner>

	fun findByIdAndDeletedAtIsNull(id: UUID): Partner?

	fun existsByIdAndDeletedAtIsNull(id: UUID): Boolean

	@Query(
		"""
		SELECT p.* FROM partners p
		WHERE p.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM project_engagements e
			WHERE e.partner_id = p.id AND e.chapter_id = :chapterId AND e.end_date IS NULL
		)
		""",
	)
	fun findCurrentByChapterId(chapterId: UUID): List<Partner>

	@Query("SELECT EXISTS (SELECT 1 FROM project_engagements WHERE partner_id = :id AND end_date IS NULL)")
	fun hasOpenLinks(id: UUID): Boolean
}

fun PartnerRepository.findByIdOrThrow(id: UUID): Partner =
	findByIdAndDeletedAtIsNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No partner $id")

data class PartnerInput(
	@field:NotBlank val name: String,
	val description: String? = null,
	val website: String? = null,
	val email: String? = null,
	val ein: String? = null,
	val addressId: UUID? = null,
	val status: PartnerStatus,
	val notes: String? = null,
)

data class PublicPartner(
	val id: UUID,
	val name: String,
	val description: String?,
	val website: String?,
)

val Partner.isPublic: Boolean
	get() = status in setOf(PartnerStatus.active, PartnerStatus.inactive, PartnerStatus.unknown)

fun Partner.toPublic() = PublicPartner(id = id!!, name = name, description = description, website = website)
