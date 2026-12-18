package org.hack4impact.api.chapters

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.validation.constraints.NotBlank
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.Repository
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class ChapterStatus { active, inactive, pending, supported, suspended }

@Table("chapters")
data class Chapter(
	@Id val id: UUID? = null,
	val academicInstitutionId: UUID,
	val name: String,
	val code: String,
	val status: ChapterStatus,
	val website: String?,
	val email: String?,
	val foundedOn: LocalDate?,
	val notes: String?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
	@JsonIgnore val deletedAt: Instant? = null,
)

interface ChapterRepository : Repository<Chapter, UUID> {
	fun save(chapter: Chapter): Chapter

	fun findById(id: UUID): Chapter?

	fun findByDeletedAtIsNull(): List<Chapter>

	fun findByCodeAndDeletedAtIsNull(code: String): Chapter?

	@Query(
		"""
		SELECT c.* FROM chapters c
		WHERE c.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM volunteer_memberships m
			WHERE m.chapter_id = c.id AND m.volunteer_id = :volunteerId AND m.end_date IS NULL
		)
		""",
	)
	fun findCurrentByVolunteerId(volunteerId: UUID): Chapter?

	@Query(
		"""
		SELECT EXISTS (SELECT 1 FROM volunteer_memberships WHERE chapter_id = :id AND end_date IS NULL)
			OR EXISTS (SELECT 1 FROM leadership_assignments WHERE chapter_id = :id AND end_date IS NULL)
			OR EXISTS (SELECT 1 FROM project_engagements WHERE chapter_id = :id AND end_date IS NULL)
		""",
	)
	fun hasOpenLinks(id: UUID): Boolean
}

fun ChapterRepository.findByCodeOrThrow(code: String): Chapter =
	findByCodeAndDeletedAtIsNull(code) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No chapter $code")

data class ChapterInput(
	val academicInstitutionId: UUID,
	@field:NotBlank val name: String,
	@field:NotBlank val code: String,
	val status: ChapterStatus,
	val website: String? = null,
	val email: String? = null,
	val foundedOn: LocalDate? = null,
	val notes: String? = null,
)

data class PublicChapter(
	val id: UUID,
	val code: String,
	val name: String,
	val academicInstitutionId: UUID,
	val status: ChapterStatus,
	val website: String?,
	val email: String?,
	val foundedOn: LocalDate?,
)

val Chapter.isPublic: Boolean
	get() = status in setOf(ChapterStatus.active, ChapterStatus.supported)

fun Chapter.toPublic() = PublicChapter(
	id = id!!,
	code = code,
	name = name,
	academicInstitutionId = academicInstitutionId,
	status = status,
	website = website,
	email = email,
	foundedOn = foundedOn,
)
