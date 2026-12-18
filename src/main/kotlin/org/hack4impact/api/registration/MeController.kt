package org.hack4impact.api.registration

import org.hack4impact.api.Access
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.leadership.LeadershipAssignmentRepository
import org.hack4impact.api.leadership.LeadershipRoleRepository
import org.hack4impact.api.volunteers.VolunteerRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/me")
class MeController(
	private val volunteers: VolunteerRepository,
	private val chapters: ChapterRepository,
	private val leadershipAssignments: LeadershipAssignmentRepository,
	private val leadershipRoles: LeadershipRoleRepository,
	private val access: Access,
) {
	@GetMapping
	fun get(@AuthenticationPrincipal token: Jwt): Me {
		val volunteer = volunteers.findRegisteredByGoogleId(token.subject!!)
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "You haven't registered yet")
		return Me(
			id = volunteer.id!!,
			firstName = volunteer.firstName,
			lastName = volunteer.lastName,
			preferredName = volunteer.preferredName,
			type = volunteer.type,
			status = volunteer.status,
			email = token.getClaimAsString("email")!!,
			chapterCode = chapters.findCurrentByVolunteerId(volunteer.id)?.code,
			isAdmin = access.isAdmin(),
			leadership = currentLeadership(volunteer.id),
		)
	}

	private fun currentLeadership(volunteerId: UUID): List<CurrentLeadership> =
		leadershipAssignments.findCurrentByVolunteerId(volunteerId).map { assignment ->
			val role = leadershipRoles.findByIdOrNull(assignment.leadershipRoleId)!!
			CurrentLeadership(
				chapterCode = chapters.findById(assignment.chapterId)!!.code,
				role = role.name,
				areas = role.areas.map { it.area }.sorted(),
			)
		}.sortedWith(compareBy({ it.chapterCode }, { it.role }))
}
