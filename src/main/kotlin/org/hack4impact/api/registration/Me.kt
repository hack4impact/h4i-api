package org.hack4impact.api.registration

import org.hack4impact.api.leadership.LeadershipArea
import org.hack4impact.api.volunteers.VolunteerStatus
import org.hack4impact.api.volunteers.VolunteerType
import java.util.UUID

data class Me(
	val id: UUID,
	val firstName: String,
	val lastName: String,
	val preferredName: String?,
	val type: VolunteerType,
	val status: VolunteerStatus,
	val email: String,
	val chapterCode: String?,
	val isAdmin: Boolean,
	val leadership: List<CurrentLeadership>,
)

data class CurrentLeadership(
	val chapterCode: String,
	val role: String,
	val areas: List<LeadershipArea>,
)
