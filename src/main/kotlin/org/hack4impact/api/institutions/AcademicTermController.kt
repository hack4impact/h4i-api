package org.hack4impact.api.institutions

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
@RequestMapping("/api/institutions/{institutionId}/terms")
class AcademicTermController(
	private val institutions: InstitutionRepository,
	private val terms: AcademicTermRepository,
) {
	@GetMapping
	fun list(@PathVariable institutionId: UUID): List<AcademicTerm> =
		terms.findByAcademicInstitutionId(institutions.findByIdOrThrow(institutionId).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable institutionId: UUID, @PathVariable id: UUID): AcademicTerm = findTerm(institutionId, id)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable institutionId: UUID, @Valid @RequestBody input: AcademicTermInput): AcademicTerm {
		val term = AcademicTerm(
			academicInstitutionId = institutions.findByIdOrThrow(institutionId).id!!,
			season = input.season,
			year = input.year,
			code = input.code,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return terms.save(term)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{id}")
	fun update(
		@PathVariable institutionId: UUID,
		@PathVariable id: UUID,
		@Valid @RequestBody input: AcademicTermInput,
	): AcademicTerm {
		val term = findTerm(institutionId, id).copy(
			season = input.season,
			year = input.year,
			code = input.code,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return terms.save(term)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable institutionId: UUID, @PathVariable id: UUID) {
		terms.delete(findTerm(institutionId, id))
	}

	private fun findTerm(institutionId: UUID, id: UUID): AcademicTerm =
		terms.findByIdAndAcademicInstitutionId(id, institutions.findByIdOrThrow(institutionId).id!!)
			?: throw ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"No academic term $id for academic institution $institutionId",
			)
}
