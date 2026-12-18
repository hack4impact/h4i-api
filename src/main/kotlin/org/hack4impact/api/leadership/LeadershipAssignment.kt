package org.hack4impact.api.leadership

import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Table("leadership_assignments")
data class LeadershipAssignment(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val chapterId: UUID,
	val leadershipRoleId: UUID,
	val startDate: LocalDate,
	val endDate: LocalDate?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface LeadershipAssignmentRepository : ListCrudRepository<LeadershipAssignment, UUID> {
	fun findByChapterId(chapterId: UUID): List<LeadershipAssignment>

	fun findByIdAndChapterId(id: UUID, chapterId: UUID): LeadershipAssignment?

	@Query(
		"""
		SELECT * FROM leadership_assignments
		WHERE volunteer_id = :volunteerId
			AND start_date <= CURRENT_DATE AND (end_date IS NULL OR end_date >= CURRENT_DATE)
		""",
	)
	fun findCurrentByVolunteerId(volunteerId: UUID): List<LeadershipAssignment>
}

data class LeadershipAssignmentInput(
	val volunteerId: UUID,
	val leadershipRoleId: UUID,
	val startDate: LocalDate = LocalDate.now(),
	val endDate: LocalDate? = null,
)

data class LeadershipAssignmentUpdate(
	val leadershipRoleId: UUID,
	val startDate: LocalDate,
	val endDate: LocalDate? = null,
)
