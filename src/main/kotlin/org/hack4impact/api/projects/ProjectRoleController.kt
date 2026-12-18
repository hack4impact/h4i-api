package org.hack4impact.api.projects

import jakarta.validation.Valid
import org.springframework.data.repository.findByIdOrNull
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
@RequestMapping("/api/project-roles")
class ProjectRoleController(private val roles: ProjectRoleRepository) {
	@GetMapping
	fun list(): List<ProjectRole> = roles.findAll()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): ProjectRole = findRole(id)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: ProjectRoleInput): ProjectRole =
		roles.save(ProjectRole(name = input.name, isLead = input.isLead))

	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: ProjectRoleInput): ProjectRole =
		roles.save(findRole(id).copy(name = input.name, isLead = input.isLead))

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		roles.delete(findRole(id))
	}

	private fun findRole(id: UUID): ProjectRole =
		roles.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No project role $id")
}
