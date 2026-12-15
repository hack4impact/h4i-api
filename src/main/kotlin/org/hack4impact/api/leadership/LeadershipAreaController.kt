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
@RequestMapping("/api/leadership-areas")
class LeadershipAreaController(private val areas: LeadershipAreaRepository) {
	@GetMapping
	fun list(): List<LeadershipArea> = areas.findAll()

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): LeadershipArea = findArea(id)

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: LeadershipAreaInput): LeadershipArea =
		areas.save(LeadershipArea(name = input.name))

	@PutMapping("/{id}")
	fun update(@PathVariable id: UUID, @Valid @RequestBody input: LeadershipAreaInput): LeadershipArea =
		areas.save(findArea(id).copy(name = input.name))

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable id: UUID) {
		areas.delete(findArea(id))
	}

	private fun findArea(id: UUID): LeadershipArea =
		areas.findByIdOrNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No leadership area $id")
}
