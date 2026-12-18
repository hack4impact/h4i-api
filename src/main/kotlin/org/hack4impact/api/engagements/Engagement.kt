package org.hack4impact.api.engagements

import org.hack4impact.api.Source
import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.partners.PublicPartner
import org.hack4impact.api.projects.PublicProject
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class EngagementStatus { active, paused, completed, inactive, unknown }

@Table("project_engagements")
data class Engagement(
	@Id val id: UUID? = null,
	val chapterId: UUID,
	val projectId: UUID?,
	val partnerId: UUID?,
	val status: EngagementStatus,
	val startDate: LocalDate?,
	val endDate: LocalDate?,
	val source: Source,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface EngagementRepository : ListCrudRepository<Engagement, UUID> {
	fun findByChapterId(chapterId: UUID): List<Engagement>

	fun findByProjectId(projectId: UUID): List<Engagement>

	fun findByIdAndChapterId(id: UUID, chapterId: UUID): Engagement?

	@Query(
		"""
		SELECT EXISTS (
			SELECT 1 FROM project_engagements
			WHERE chapter_id <> :chapterId AND end_date IS NULL
				AND (project_id = :projectId OR partner_id = :partnerId)
		)
		""",
	)
	fun isTakenByAnotherChapter(chapterId: UUID, projectId: UUID?, partnerId: UUID?): Boolean
}

fun EngagementRepository.findInChapterOrThrow(chapter: Chapter, id: UUID): Engagement =
	findByIdAndChapterId(id, chapter.id!!)
		?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No engagement $id in ${chapter.code}")

data class EngagementInput(
	val projectId: UUID,
	val partnerId: UUID,
	val status: EngagementStatus,
	val startDate: LocalDate,
	val endDate: LocalDate? = null,
)

data class EngagementUpdate(
	val projectId: UUID? = null,
	val partnerId: UUID? = null,
	val status: EngagementStatus,
	val startDate: LocalDate? = null,
	val endDate: LocalDate? = null,
)

data class PublicEngagement(
	val chapterCode: String,
	val project: PublicProject?,
	val partner: PublicPartner?,
	val startDate: LocalDate?,
	val endDate: LocalDate?,
)
