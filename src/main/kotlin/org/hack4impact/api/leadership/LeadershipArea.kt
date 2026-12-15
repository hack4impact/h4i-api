package org.hack4impact.api.leadership

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("leadership_areas")
data class LeadershipArea(
	@Id val id: UUID? = null,
	val name: String,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface LeadershipAreaRepository : ListCrudRepository<LeadershipArea, UUID>

data class LeadershipAreaInput(@field:NotBlank val name: String)
