package org.hack4impact.api.projects

import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

enum class ArtifactType { code, design, prd, live, other }

@Table("project_artifacts")
data class ProjectArtifact(
	@Id val id: UUID? = null,
	val projectId: UUID,
	val type: ArtifactType,
	val link: String,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface ProjectArtifactRepository : ListCrudRepository<ProjectArtifact, UUID> {
	fun findByProjectId(projectId: UUID): List<ProjectArtifact>

	fun findByProjectIdIn(projectIds: Collection<UUID>): List<ProjectArtifact>

	fun findByIdAndProjectId(id: UUID, projectId: UUID): ProjectArtifact?
}

data class ProjectArtifactInput(
	val type: ArtifactType,
	@field:NotBlank val link: String,
)

data class PublicProjectArtifact(val type: ArtifactType, val link: String)

fun ProjectArtifact.toPublic() = PublicProjectArtifact(type = type, link = link)
