package org.hack4impact.api.institutions

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class Season { fall, winter, spring, summer }

@Table("academic_terms")
data class AcademicTerm(
	@Id val id: UUID? = null,
	val academicInstitutionId: UUID,
	val season: Season,
	val year: Int,
	val code: String,
	val startDate: LocalDate,
	val endDate: LocalDate,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface AcademicTermRepository : ListCrudRepository<AcademicTerm, UUID> {
	fun findByAcademicInstitutionId(academicInstitutionId: UUID): List<AcademicTerm>

	fun findByIdAndAcademicInstitutionId(id: UUID, academicInstitutionId: UUID): AcademicTerm?
}

data class AcademicTermInput(
	val season: Season,
	val year: Int,
	@field:NotBlank val code: String,
	val startDate: LocalDate,
	val endDate: LocalDate,
)
