package org.hack4impact.api.projects

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

@Table("project_roles")
data class ProjectRole(
	@Id val id: UUID? = null,
	val name: String,
	val isLead: Boolean,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface ProjectRoleRepository : ListCrudRepository<ProjectRole, UUID>

data class ProjectRoleInput(
	@field:NotBlank val name: String,
	val isLead: Boolean,
)
