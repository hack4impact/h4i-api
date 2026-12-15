package org.hack4impact.api.volunteers

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("professional_profiles")
data class ProfessionalProfile(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val employer: String,
	val jobTitle: String,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface ProfessionalProfileRepository : ListCrudRepository<ProfessionalProfile, UUID> {
	fun findByVolunteerId(volunteerId: UUID): List<ProfessionalProfile>

	fun findByIdAndVolunteerId(id: UUID, volunteerId: UUID): ProfessionalProfile?
}

data class ProfessionalProfileInput(
	@field:NotBlank val employer: String,
	@field:NotBlank val jobTitle: String,
)
