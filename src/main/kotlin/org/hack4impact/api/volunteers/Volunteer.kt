package org.hack4impact.api.volunteers

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.validation.constraints.NotBlank
import org.hack4impact.api.Source
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.Repository
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.UUID

enum class VolunteerType { student, alumni, community }

enum class VolunteerStatus { active, inactive, hiatus, suspended, unknown }

@Table("volunteers")
data class Volunteer(
	@Id val id: UUID? = null,
	val firstName: String,
	val lastName: String,
	val preferredName: String?,
	val type: VolunteerType,
	val status: VolunteerStatus,
	val source: Source,
	val notes: String?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
	@JsonIgnore val deletedAt: Instant? = null,
)

interface VolunteerRepository : Repository<Volunteer, UUID> {
	fun save(volunteer: Volunteer): Volunteer

	fun findByDeletedAtIsNull(): List<Volunteer>

	fun findByIdAndDeletedAtIsNull(id: UUID): Volunteer?

	fun existsByIdAndDeletedAtIsNull(id: UUID): Boolean

	@Query(
		"""
		SELECT v.* FROM volunteers v
		WHERE v.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM volunteer_accounts a
			WHERE a.volunteer_id = v.id AND a.provider = 'google' AND a.source = 'registered'
				AND a.external_id = :googleId
		)
		""",
	)
	fun findRegisteredByGoogleId(googleId: String): Volunteer?

	@Query(
		"""
		SELECT v.* FROM volunteers v
		WHERE v.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM volunteer_memberships m
			WHERE m.volunteer_id = v.id AND m.chapter_id = :chapterId AND m.end_date IS NULL
		)
		""",
	)
	fun findCurrentMembers(chapterId: UUID): List<Volunteer>

	@Query(
		"""
		SELECT v.* FROM volunteers v
		WHERE v.deleted_at IS NULL AND EXISTS (
			SELECT 1 FROM leadership_assignments a
			WHERE a.volunteer_id = v.id AND a.chapter_id = :chapterId
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
	)
	fun findCurrentLeaders(chapterId: UUID): List<Volunteer>

	@Query(
		"""
		SELECT EXISTS (SELECT 1 FROM volunteer_memberships WHERE volunteer_id = :id AND end_date IS NULL)
			OR EXISTS (SELECT 1 FROM leadership_assignments WHERE volunteer_id = :id AND end_date IS NULL)
			OR EXISTS (SELECT 1 FROM project_assignments WHERE volunteer_id = :id AND end_date IS NULL)
		""",
	)
	fun hasOpenLinks(id: UUID): Boolean
}

fun VolunteerRepository.findByIdOrThrow(id: UUID): Volunteer =
	findByIdAndDeletedAtIsNull(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No volunteer $id")

fun VolunteerRepository.requireExists(id: UUID) {
	if (!existsByIdAndDeletedAtIsNull(id)) {
		throw ResponseStatusException(HttpStatus.BAD_REQUEST, "No volunteer $id")
	}
}

data class VolunteerInput(
	@field:NotBlank val firstName: String,
	@field:NotBlank val lastName: String,
	val preferredName: String? = null,
	val type: VolunteerType,
	val status: VolunteerStatus,
	val notes: String? = null,
)
