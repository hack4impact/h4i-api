package org.hack4impact.api.engagements

import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.isPublic
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.partners.isPublic
import org.hack4impact.api.partners.toPublic
import org.hack4impact.api.projects.ProjectArtifactRepository
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.projects.isPublic
import org.hack4impact.api.projects.toPublic
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/public/engagements")
class PublicEngagementController(
	private val engagements: EngagementRepository,
	private val chapters: ChapterRepository,
	private val projects: ProjectRepository,
	private val artifacts: ProjectArtifactRepository,
	private val partners: PartnerRepository,
) {
	@GetMapping
	fun list(
		@RequestParam chapter: String?,
		@RequestParam project: UUID?,
		@RequestParam partner: UUID?,
	): List<PublicEngagement> {
		val publicChapters = chapters.findByDeletedAtIsNull().filter { it.isPublic }.associateBy { it.id }
		val publicProjects = projects.findByDeletedAtIsNull().filter { it.isPublic }.toPublic(artifacts).associateBy { it.id }
		val publicPartners = partners.findByDeletedAtIsNull().filter { it.isPublic }.associateBy { it.id }
		return engagements.findAll()
			.mapNotNull { engagement ->
				PublicEngagement(
					chapterCode = publicChapters[engagement.chapterId]?.code ?: return@mapNotNull null,
					project = engagement.projectId?.let { publicProjects[it] ?: return@mapNotNull null },
					partner = engagement.partnerId?.let { publicPartners[it]?.toPublic() ?: return@mapNotNull null },
					startDate = engagement.startDate,
					endDate = engagement.endDate,
				)
			}
			.filter { chapter == null || it.chapterCode == chapter }
			.filter { project == null || it.project?.id == project }
			.filter { partner == null || it.partner?.id == partner }
			.sortedByDescending { it.startDate }
	}
}
