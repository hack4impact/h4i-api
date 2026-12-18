package org.hack4impact.api.joinrequests

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jdbc.repository.query.Modifying
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

enum class JoinRequestStatus { pending, approved, rejected, completed }

@Table("join_requests")
data class JoinRequest(
	@Id val id: UUID? = null,
	val chapterId: UUID,
	val firstName: String,
	val lastName: String,
	val personalEmail: String,
	val status: JoinRequestStatus,
	val orgEmail: String? = null,
	val decidedBy: String? = null,
	val decidedAt: Instant? = null,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface JoinRequestRepository : ListCrudRepository<JoinRequest, UUID> {
	fun findByChapterIdOrderByCreatedAt(chapterId: UUID): List<JoinRequest>

	fun findByIdAndChapterId(id: UUID, chapterId: UUID): JoinRequest?

	@Modifying
	@Query("DELETE FROM join_requests WHERE status = 'rejected' AND decided_at < now() - interval '30 days'")
	fun deleteOldRejections()
}

data class JoinRequestInput(
	@field:NotBlank val firstName: String,
	@field:NotBlank val lastName: String,
	@field:NotBlank @field:Email val personalEmail: String,
	@field:NotBlank val chapterCode: String,
)

data class JoinRequestApproval(@field:Pattern(regexp = "[^@\\s]+@hack4impact\\.org") val orgEmail: String)

data class JoinRequestApproved(val joinRequestId: UUID)
