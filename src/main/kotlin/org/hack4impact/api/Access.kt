package org.hack4impact.api

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import java.util.UUID

@Component("access")
class Access(private val jdbc: JdbcClient) {
	fun isAdmin(): Boolean = authentication().authorities.any { it.authority == "ROLE_ADMIN" }

	fun canSeeChapter(code: String): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM leadership_assignments a JOIN chapters c ON c.id = a.chapter_id
			WHERE a.volunteer_id = :me AND c.code = :code
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"code" to code,
	)

	fun canManageChapter(code: String, area: String): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM leadership_assignments a
			JOIN chapters c ON c.id = a.chapter_id
			JOIN leadership_role_areas r ON r.leadership_role_id = a.leadership_role_id
			WHERE a.volunteer_id = :me AND c.code = :code AND r.area = :area
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"code" to code,
		"area" to area,
	)

	fun hasArea(area: String): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM leadership_assignments a
			JOIN leadership_role_areas r ON r.leadership_role_id = a.leadership_role_id
			WHERE a.volunteer_id = :me AND r.area = :area
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"area" to area,
	)

	fun canSeeVolunteer(volunteerId: UUID): Boolean = isAdmin() || isSelf(volunteerId) || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM leadership_assignments a
			JOIN volunteer_memberships m ON m.chapter_id = a.chapter_id
			WHERE a.volunteer_id = :me AND m.volunteer_id = :volunteerId AND m.end_date IS NULL
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"volunteerId" to volunteerId,
	)

	fun canManageVolunteer(volunteerId: UUID): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM leadership_assignments a
			JOIN leadership_role_areas r ON r.leadership_role_id = a.leadership_role_id
			JOIN volunteer_memberships m ON m.chapter_id = a.chapter_id
			WHERE a.volunteer_id = :me AND r.area = 'volunteers' AND m.volunteer_id = :volunteerId AND m.end_date IS NULL
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"volunteerId" to volunteerId,
	)

	fun canEditVolunteer(volunteerId: UUID): Boolean = isSelf(volunteerId) || canManageVolunteer(volunteerId)

	fun canManageProject(projectId: UUID): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM project_engagements e
			JOIN leadership_assignments a ON a.chapter_id = e.chapter_id
			JOIN leadership_role_areas r ON r.leadership_role_id = a.leadership_role_id
			WHERE e.project_id = :projectId AND e.end_date IS NULL
				AND a.volunteer_id = :me AND r.area = 'projects'
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		) OR EXISTS (
			SELECT 1 FROM project_assignments a
			JOIN project_roles r ON r.id = a.project_role_id
			JOIN project_engagements e ON e.id = a.project_engagement_id
			WHERE e.project_id = :projectId AND a.volunteer_id = :me AND r.is_lead AND a.end_date IS NULL
		)
		""",
		"projectId" to projectId,
	)

	fun canManageTeam(code: String, engagementId: UUID): Boolean = canManageChapter(code, "projects") || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM project_assignments a
			JOIN project_roles r ON r.id = a.project_role_id
			JOIN project_engagements e ON e.id = a.project_engagement_id
			WHERE e.project_id = (SELECT project_id FROM project_engagements WHERE id = :engagementId)
				AND a.volunteer_id = :me AND r.is_lead AND a.end_date IS NULL
		)
		""",
		"engagementId" to engagementId,
	)

	fun canManagePartner(partnerId: UUID): Boolean = isAdmin() || check(
		"""
		SELECT EXISTS (
			SELECT 1 FROM project_engagements e
			JOIN leadership_assignments a ON a.chapter_id = e.chapter_id
			JOIN leadership_role_areas r ON r.leadership_role_id = a.leadership_role_id
			WHERE e.partner_id = :partnerId AND e.end_date IS NULL
				AND a.volunteer_id = :me AND r.area = 'partners'
				AND a.start_date <= CURRENT_DATE AND (a.end_date IS NULL OR a.end_date >= CURRENT_DATE)
		)
		""",
		"partnerId" to partnerId,
	)

	fun isSelf(volunteerId: UUID): Boolean = currentVolunteerId() == volunteerId

	private fun check(sql: String, vararg params: Pair<String, Any>): Boolean {
		val me = currentVolunteerId() ?: return false
		return jdbc.sql(sql).param("me", me).params(params.toMap()).query(Boolean::class.java).single()
	}

	private fun currentVolunteerId(): UUID? = jdbc.sql(
		"""
		SELECT v.id FROM volunteers v
		JOIN volunteer_accounts a ON a.volunteer_id = v.id
		WHERE a.provider = 'google' AND a.source = 'registered' AND a.external_id = :googleId
			AND v.deleted_at IS NULL AND v.status <> 'suspended'
		""",
	).param("googleId", authentication().name).query(UUID::class.java).optional().orElse(null)

	private fun authentication() = SecurityContextHolder.getContext().authentication!!
}
