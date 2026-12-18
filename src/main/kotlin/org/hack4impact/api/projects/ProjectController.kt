package org.hack4impact.api.projects

import jakarta.validation.Valid
import org.hack4impact.api.Source
import org.hack4impact.api.engagements.Engagement
import org.hack4impact.api.engagements.EngagementRepository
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
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/projects")
class ProjectController(
	private val projects: ProjectRepository,
	private val engagements: EngagementRepository,
) {
	@GetMapping
	fun list(): List<Project> = projects.findByDeletedAtIsNull()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): Project = projects.findByIdOrThrow(id)

	@GetMapping("/{id}/engagements")
	fun engagements(@PathVariable id: UUID): List<Engagement> =
		engagements.findByProjectId(projects.findByIdOrThrow(id).id!!)

	@PreAuthorize("@access.hasArea('projects')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: ProjectInput): Project {
		val project = Project(
			name = input.name,
			description = input.description,
			status = input.status,
			source = Source.registered,
			notes = input.notes,
		)
		return projects.save(project)
	}

	@PreAuthorize("@access.canManageProject(#id)")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: ProjectInput): Project {
		val project = projects.findByIdOrThrow(id).copy(
			name = input.name,
			description = input.description,
			status = input.status,
			notes = input.notes,
		)
		return projects.save(project)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		val project = projects.findByIdOrThrow(id)
		if (projects.hasOpenLinks(id)) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Project $id still has open engagements")
		}
		projects.save(project.copy(deletedAt = Instant.now()))
	}
}
