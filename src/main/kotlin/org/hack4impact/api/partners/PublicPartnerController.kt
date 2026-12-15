package org.hack4impact.api.partners

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/public/partners")
class PublicPartnerController(private val partners: PartnerRepository) {
	@GetMapping
	fun list(): List<PublicPartner> = partners.findByDeletedAtIsNull().filter { it.isPublic }.map { it.toPublic() }

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): PublicPartner =
		partners.findByIdAndDeletedAtIsNull(id)?.takeIf { it.isPublic }?.toPublic()
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No partner $id")
}
