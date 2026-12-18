package org.hack4impact.api.registration

import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.leadership.LeadershipRoleRepository
import org.hack4impact.api.volunteers.VolunteerRepository
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/me")
class MeController(
	private val volunteers: VolunteerRepository,
	private val chapters: ChapterRepository,
	private val leadershipRoles: LeadershipRoleRepository,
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
			leadershipRoles = leadershipRoles.findCurrentByVolunteerId(volunteer.id).map { it.name },
		)
	}
}
