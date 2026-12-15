package org.hack4impact.api.volunteers

import jakarta.validation.constraints.NotBlank
import org.hack4impact.api.Source
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.relational.core.mapping.Table
import org.springframework.data.repository.ListCrudRepository
import java.time.Instant
import java.util.UUID

enum class AccountProvider { slack, google, notion, github, linkedin, website }

@Table("volunteer_accounts")
data class VolunteerAccount(
	@Id val id: UUID? = null,
	val volunteerId: UUID,
	val provider: AccountProvider,
	val externalId: String,
	val source: Source,
	@CreatedDate val createdAt: Instant? = null,
	@LastModifiedDate val updatedAt: Instant? = null,
)

interface VolunteerAccountRepository : ListCrudRepository<VolunteerAccount, UUID> {
	fun findByVolunteerId(volunteerId: UUID): List<VolunteerAccount>

	fun findByIdAndVolunteerId(id: UUID, volunteerId: UUID): VolunteerAccount?
}

data class VolunteerAccountInput(
	val provider: AccountProvider,
	@field:NotBlank val externalId: String,
)
