package org.hack4impact.api.chapters

import jakarta.validation.Valid
import org.hack4impact.api.Access
import org.hack4impact.api.institutions.InstitutionRepository
import org.hack4impact.api.partners.Partner
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.projects.Project
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.volunteers.Volunteer
import org.hack4impact.api.volunteers.VolunteerRepository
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
@RequestMapping("/api/chapters")
class ChapterController(
	private val chapters: ChapterRepository,
	private val institutions: InstitutionRepository,
	private val volunteers: VolunteerRepository,
	private val projects: ProjectRepository,
	private val partners: PartnerRepository,
	private val access: Access,
) {
	@PreAuthorize("hasRole('ADMIN')")
	@GetMapping
	fun list(): List<Chapter> = chapters.findByDeletedAtIsNull()

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{code}")
	fun get(@PathVariable code: String): Chapter = chapters.findByCodeOrThrow(code)

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{code}/volunteers")
	fun volunteers(@PathVariable code: String): List<Volunteer> =
		hideNotesUnlessManaged(code, volunteers.findCurrentMembers(chapters.findByCodeOrThrow(code).id!!))

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{code}/leaders")
	fun leaders(@PathVariable code: String): List<Volunteer> =
		hideNotesUnlessManaged(code, volunteers.findCurrentLeaders(chapters.findByCodeOrThrow(code).id!!))

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{code}/projects")
	fun projects(@PathVariable code: String): List<Project> =
		projects.findCurrentByChapterId(chapters.findByCodeOrThrow(code).id!!)

	@PreAuthorize("@access.canSeeChapter(#code)")
	@GetMapping("/{code}/partners")
	fun partners(@PathVariable code: String): List<Partner> =
		partners.findCurrentByChapterId(chapters.findByCodeOrThrow(code).id!!)

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@Valid @RequestBody input: ChapterInput): Chapter {
		requireInstitutionExists(input.academicInstitutionId)
		val chapter = Chapter(
			academicInstitutionId = input.academicInstitutionId,
			name = input.name,
			code = input.code,
			status = input.status,
			website = input.website,
			email = input.email,
			foundedOn = input.foundedOn,
			notes = input.notes,
		)
		return chapters.save(chapter)
	}

	@PreAuthorize("@access.canManageChapter(#code, 'chapter')")
	@PutMapping("/{code}")
	fun update(@PathVariable code: String, @Valid @RequestBody input: ChapterInput): Chapter {
		requireInstitutionExists(input.academicInstitutionId)
		val current = chapters.findByCodeOrThrow(code)
		val adminOnly = input.academicInstitutionId != current.academicInstitutionId ||
			input.code != current.code || input.status != current.status
		if (adminOnly && !access.isAdmin()) {
			throw ResponseStatusException(
				HttpStatus.FORBIDDEN,
				"Only a Central Admin can change a chapter's institution, code or status",
			)
		}
		val chapter = current.copy(
			academicInstitutionId = input.academicInstitutionId,
			name = input.name,
			code = input.code,
			status = input.status,
			website = input.website,
			email = input.email,
			foundedOn = input.foundedOn,
			notes = input.notes,
		)
		return chapters.save(chapter)
	}

	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{code}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable code: String) {
		val chapter = chapters.findByCodeOrThrow(code)
		if (chapters.hasOpenLinks(chapter.id!!)) {
			throw ResponseStatusException(HttpStatus.CONFLICT, "Chapter $code still has open memberships or engagements")
		}
		chapters.save(chapter.copy(deletedAt = Instant.now()))
	}

	private fun hideNotesUnlessManaged(code: String, list: List<Volunteer>): List<Volunteer> =
		if (access.canManageChapter(code, "volunteers")) list else list.map { it.copy(notes = null) }

	private fun requireInstitutionExists(institutionId: UUID) {
		if (!institutions.existsById(institutionId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No academic institution $institutionId")
		}
	}
}
