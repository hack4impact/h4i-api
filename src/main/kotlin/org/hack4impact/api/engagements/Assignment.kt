package org.hack4impact.api.engagements

import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Table("project_assignments")
data class Assignment(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val projectEngagementId: UUID,
	val projectRoleId: UUID,
	val startDate: LocalDate,
	val endDate: LocalDate?,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface AssignmentRepository : ListCrudRepository<Assignment, UUID> {
	fun findByProjectEngagementId(projectEngagementId: UUID): List<Assignment>

	fun findByIdAndProjectEngagementId(id: UUID, projectEngagementId: UUID): Assignment?
}

data class AssignmentInput(
	val volunteerId: UUID,
	val projectRoleId: UUID,
	val startDate: LocalDate = LocalDate.now(),
	val endDate: LocalDate? = null,
)

data class AssignmentUpdate(
	val projectRoleId: UUID,
	val startDate: LocalDate,
	val endDate: LocalDate? = null,
)
