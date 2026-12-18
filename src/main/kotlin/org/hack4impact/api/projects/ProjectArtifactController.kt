package org.hack4impact.api.projects

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/projects/{projectId}/artifacts")
class ProjectArtifactController(
	private val projects: ProjectRepository,
	private val artifacts: ProjectArtifactRepository,
) {
	@GetMapping
	fun list(@PathVariable projectId: UUID): List<ProjectArtifact> =
		artifacts.findByProjectId(projects.findByIdOrThrow(projectId).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable projectId: UUID, @PathVariable id: UUID): ProjectArtifact = findArtifact(projectId, id)

	@PreAuthorize("@access.canManageProject(#projectId)")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable projectId: UUID, @Valid @RequestBody input: ProjectArtifactInput): ProjectArtifact {
		val artifact = ProjectArtifact(
			projectId = projects.findByIdOrThrow(projectId).id!!,
			type = input.type,
			link = input.link,
		)
		return artifacts.save(artifact)
	}

	@PreAuthorize("@access.canManageProject(#projectId)")
	@PutMapping("/{id}")
	fun update(
		@PathVariable projectId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: ProjectArtifactInput,
	): ProjectArtifact = artifacts.save(findArtifact(projectId, id).copy(type = input.type, link = input.link))

	@PreAuthorize("@access.canManageProject(#projectId)")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable projectId: UUID, @PathVariable id: UUID) {
		artifacts.delete(findArtifact(projectId, id))
	}

	private fun findArtifact(projectId: UUID, id: UUID): ProjectArtifact =
		artifacts.findByIdAndProjectId(id, projects.findByIdOrThrow(projectId).id!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No artifact $id for project $projectId")
}
