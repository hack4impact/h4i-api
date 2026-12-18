package org.hack4impact.api.leadership

import com.fasterxml.jackson.annotation.JsonValue
import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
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

@Table("leadership_role_areas")
data class LeadershipRoleArea(@get:JsonValue val leadershipAreaId: UUID)

interface LeadershipRoleRepository : ListCrudRepository<LeadershipRole, UUID> {
	@Query(
		"""
		SELECT r.* FROM leadership_roles r
		WHERE EXISTS (
			SELECT 1 FROM leadership_assignments a
			WHERE a.leadership_role_id = r.id AND a.volunteer_id = :volunteerId
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		ORDER BY r.name
		""",
	)
	fun findCurrentByVolunteerId(volunteerId: UUID): List<LeadershipRole>
}

data class LeadershipRoleInput(
	@field:NotBlank val name: String,
	val areas: Set<UUID>,
)
