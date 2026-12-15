package org.hack4impact.api.chapters

import org.hack4impact.api.Source
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class MembershipKind { chapter, central, community }

@Table("volunteer_memberships")
data class Membership(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val kind: MembershipKind,
	val chapterId: UUID?,
	val startDate: LocalDate?,
	val endDate: LocalDate?,
	val source: Source,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface MembershipRepository : ListCrudRepository<Membership, UUID> {
	fun findByChapterId(chapterId: UUID): List<Membership>

	fun findByIdAndChapterId(id: UUID, chapterId: UUID): Membership?
}

data class MembershipInput(
	val volunteerId: UUID,
	val startDate: LocalDate = LocalDate.now(),
	val endDate: LocalDate? = null,
)

data class MembershipUpdate(
	val startDate: LocalDate? = null,
	val endDate: LocalDate? = null,
)
