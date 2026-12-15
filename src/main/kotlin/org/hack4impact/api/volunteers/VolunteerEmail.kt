package org.hack4impact.api.volunteers

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import org.hack4impact.api.Source
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

enum class EmailType { personal, school, org }

@Table("volunteer_emails")
data class VolunteerEmail(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val email: String,
	val type: EmailType,
	val isPrimary: Boolean,
	val source: Source,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface VolunteerEmailRepository : ListCrudRepository<VolunteerEmail, UUID> {
	fun findByVolunteerId(volunteerId: UUID): List<VolunteerEmail>

	fun findByIdAndVolunteerId(id: UUID, volunteerId: UUID): VolunteerEmail?
}

data class VolunteerEmailInput(
	@field:NotBlank @field:Email val email: String,
	val type: EmailType,
	val isPrimary: Boolean,
)
