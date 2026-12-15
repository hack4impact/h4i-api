package org.hack4impact.api.leadership

import jakarta.validation.Valid
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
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
@RequestMapping("/api/leadership-roles")
class LeadershipRoleController(
	private val roles: LeadershipRoleRepository,
	private val areas: LeadershipAreaRepository,
) {
	@GetMapping
	fun list(): List<LeadershipRole> = roles.findAll()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): LeadershipRole = findRole(id)

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: LeadershipRoleInput): LeadershipRole =
		roles.save(LeadershipRole(name = input.name, areas = roleAreas(input.areas)))

	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: LeadershipRoleInput): LeadershipRole =
		roles.save(findRole(id).copy(name = input.name, areas = roleAreas(input.areas)))

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		roles.delete(findRole(id))
	}

	private fun findRole(id: UUID): LeadershipRole =
		roles.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No leadership role $id")

	private fun roleAreas(areaIds: Set<UUID>): Set<LeadershipRoleArea> {
		val missing = areaIds - areas.findAllById(areaIds).mapNotNull { it.id }.toSet()
		if (missing.isNotEmpty()) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No leadership area ${missing.joinToString()}")
		}
		return areaIds.map(::LeadershipRoleArea).toSet()
	}
}
