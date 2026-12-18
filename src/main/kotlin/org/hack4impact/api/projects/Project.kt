package org.hack4impact.api.projects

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

enum class ProjectStatus { draft, approved, denied, unknown }

@Table("projects")
data class Project(
	@Id val id: UUID? = null,
	val name: String,
	val description: String?,
	val status: ProjectStatus,
	val source: Source,
	val notes: String?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
	@JsonIgnore val deletedAt: Instant? = null,
)

interface ProjectRepository : Repository<Project, UUID> {
	fun save(project: Project): Project

	fun findByDeletedAtIsNull(): List<Project>

	fun findByIdAndDeletedAtIsNull(id: UUID): Project?

	fun existsByIdAndDeletedAtIsNull(id: UUID): Boolean

	@Query(
		"""
		SELECT p.* FROM projects p
		WHERE p.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM project_engagements e
			WHERE e.project_id = p.id AND e.chapter_id = :chapterId AND e.end_date IS NULL
		)
		""",
	)
	fun findCurrentByChapterId(chapterId: UUID): List<Project>

	@Query(
		"""
		SELECT p.* FROM projects p
		WHERE p.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM project_assignments a
			JOIN project_engagements e ON e.id = a.project_engagement_id
			WHERE e.project_id = p.id AND a.volunteer_id = :volunteerId AND a.end_date IS NULL
		)
		""",
	)
	fun findCurrentByVolunteerId(volunteerId: UUID): List<Project>

	@Query("SELECT EXISTS (SELECT 1 FROM project_engagements WHERE project_id = :id AND end_date IS NULL)")
	fun hasOpenLinks(id: UUID): Boolean
}

fun ProjectRepository.findByIdOrThrow(id: UUID): Project =
	findByIdAndDeletedAtIsNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No project $id")

data class ProjectInput(
	@field:NotBlank val name: String,
	val description: String? = null,
	val status: ProjectStatus,
	val notes: String? = null,
)

data class PublicProject(
	val id: UUID,
	val name: String,
	val description: String?,
	val artifacts: List<PublicProjectArtifact>,
)

val Project.isPublic: Boolean
	get() = status in setOf(ProjectStatus.approved, ProjectStatus.unknown)

fun Project.toPublic(artifacts: List<ProjectArtifact>) =
	PublicProject(id = id!!, name = name, description = description, artifacts = artifacts.map { it.toPublic() })

fun List<Project>.toPublic(artifacts: ProjectArtifactRepository): List<PublicProject> {
	val byProject = artifacts.findByProjectIdIn(map { it.id!! }).groupBy { it.projectId }
	return map { it.toPublic(byProject[it.id].orEmpty()) }
}
