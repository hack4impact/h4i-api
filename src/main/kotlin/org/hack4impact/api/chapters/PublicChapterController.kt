package org.hack4impact.api.chapters

import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.partners.PublicPartner
import org.hack4impact.api.partners.isPublic
import org.hack4impact.api.partners.toPublic
import org.hack4impact.api.projects.ProjectArtifactRepository
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.projects.PublicProject
import org.hack4impact.api.projects.isPublic
import org.hack4impact.api.projects.toPublic
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/public/chapters")
class PublicChapterController(
	private val chapters: ChapterRepository,
	private val projects: ProjectRepository,
	private val artifacts: ProjectArtifactRepository,
	private val partners: PartnerRepository,
) {
	@GetMapping
	fun list(): List<PublicChapter> = chapters.findByDeletedAtIsNull().filter { it.isPublic }.map { it.toPublic() }

	@GetMapping("/{code}")
	fun get(@PathVariable code: String): PublicChapter = findChapter(code).toPublic()

	@GetMapping("/{code}/projects")
	fun projects(@PathVariable code: String): List<PublicProject> =
		projects.findCurrentByChapterId(findChapter(code).id!!).filter { it.isPublic }.toPublic(artifacts)

	@GetMapping("/{code}/partners")
	fun partners(@PathVariable code: String): List<PublicPartner> =
		partners.findCurrentByChapterId(findChapter(code).id!!).filter { it.isPublic }.map { it.toPublic() }

	private fun findChapter(code: String): Chapter =
		chapters.findByCodeAndDeletedAtIsNull(code)?.takeIf { it.isPublic }
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No chapter $code")
}
