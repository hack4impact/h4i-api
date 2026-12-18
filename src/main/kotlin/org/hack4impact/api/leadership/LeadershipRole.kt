package org.hack4impact.api.leadership

import com.fasterxml.jackson.annotation.JsonValue
import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.MappedCollection
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("leadership_roles")
data class LeadershipRole(
	@Id val id: UUID? = null,
	val name: String,
	@MappedCollection(idColumn = "leadership_role_id") val areas: Set<LeadershipRoleArea>,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

enum class LeadershipArea { chapter, volunteers, projects, partners, mentors, finance }

@Table("leadership_role_areas")
data class LeadershipRoleArea(@get:JsonValue val area: LeadershipArea)

interface LeadershipRoleRepository : ListCrudRepository<LeadershipRole, UUID>

data class LeadershipRoleInput(
	@field:NotBlank val name: String,
	val areas: Set<LeadershipArea>,
)
