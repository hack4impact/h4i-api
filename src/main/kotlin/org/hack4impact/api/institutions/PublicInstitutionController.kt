package org.hack4impact.api.institutions

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/public/institutions")
class PublicInstitutionController(private val institutions: InstitutionRepository) {
	@GetMapping
	fun list(): List<PublicInstitution> = institutions.findAll().map { it.toPublic() }

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): PublicInstitution = institutions.findByIdOrThrow(id).toPublic()
}
