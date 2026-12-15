package org.hack4impact.api.engagements

import org.hack4impact.api.Source
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.findByCodeOrThrow
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.projects.ProjectRepository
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
@RequestMapping("/api/chapters/{code}/engagements")
class EngagementController(
	private val chapters: ChapterRepository,
	private val engagements: EngagementRepository,
	private val projects: ProjectRepository,
	private val partners: PartnerRepository,
) {
	@GetMapping
	fun list(@PathVariable code: String): List<Engagement> =
		engagements.findByChapterId(chapters.findByCodeOrThrow(code).id!!)

	@GetMapping("/{id}")
	fun get(@PathVariable code: String, @PathVariable id: UUID): Engagement =
		engagements.findInChapterOrThrow(chapters.findByCodeOrThrow(code), id)

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	fun create(@PathVariable code: String, @RequestBody input: EngagementInput): Engagement {
		val chapter = chapters.findByCodeOrThrow(code)
		requireReferencesExist(input.projectId, input.partnerId)
		val engagement = Engagement(
			chapterId = chapter.id!!,
			projectId = input.projectId,
			partnerId = input.partnerId,
			status = input.status,
			startDate = input.startDate,
			endDate = input.endDate,
			source = Source.registered,
		)
		return engagements.save(engagement)
	}

	@PutMapping("/{id}")
	fun update(@PathVariable code: String, @PathVariable id: UUID, @RequestBody input: EngagementUpdate): Engagement {
		val chapter = chapters.findByCodeOrThrow(code)
		requireReferencesExist(input.projectId, input.partnerId)
		val engagement = engagements.findInChapterOrThrow(chapter, id).copy(
			projectId = input.projectId,
			partnerId = input.partnerId,
			status = input.status,
			startDate = input.startDate,
			endDate = input.endDate,
		)
		return engagements.save(engagement)
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun delete(@PathVariable code: String, @PathVariable id: UUID) {
		engagements.delete(engagements.findInChapterOrThrow(chapters.findByCodeOrThrow(code), id))
	}

	private fun requireReferencesExist(projectId: UUID?, partnerId: UUID?) {
		if (projectId != null && !projects.existsByIdAndDeletedAtIsNull(projectId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No project $projectId")
		}
		if (partnerId != null && !partners.existsByIdAndDeletedAtIsNull(partnerId)) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No partner $partnerId")
		}
	}
}
