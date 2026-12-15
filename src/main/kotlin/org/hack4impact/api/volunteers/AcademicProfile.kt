package org.hack4impact.api.volunteers

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("academic_profiles")
data class AcademicProfile(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val graduationTermId: UUID?,
	val major: String,
	val degreeType: String,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface AcademicProfileRepository : ListCrudRepository<AcademicProfile, UUID> {
	fun findByVolunteerId(volunteerId: UUID): List<AcademicProfile>

	fun findByIdAndVolunteerId(id: UUID, volunteerId: UUID): AcademicProfile?
}

data class AcademicProfileInput(
	@field:NotBlank val major: String,
	@field:NotBlank val degreeType: String,
	val graduationTermId: UUID? = null,
)
