package org.hack4impact.api.registration

import jakarta.validation.Valid
import org.hack4impact.api.Source
import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.Membership
import org.hack4impact.api.chapters.MembershipKind
import org.hack4impact.api.chapters.MembershipRepository
import org.hack4impact.api.chapters.isPublic
import org.hack4impact.api.institutions.AcademicTerm
import org.hack4impact.api.institutions.AcademicTermRepository
import org.hack4impact.api.volunteers.AcademicProfile
import org.hack4impact.api.volunteers.AcademicProfileRepository
import org.hack4impact.api.volunteers.AccountProvider
import org.hack4impact.api.volunteers.EmailType
import org.hack4impact.api.volunteers.ProfessionalProfile
import org.hack4impact.api.volunteers.ProfessionalProfileRepository
import org.hack4impact.api.volunteers.Volunteer
import org.hack4impact.api.volunteers.VolunteerAccount
import org.hack4impact.api.volunteers.VolunteerAccountRepository
import org.hack4impact.api.volunteers.VolunteerEmail
import org.hack4impact.api.volunteers.VolunteerEmailRepository
import org.hack4impact.api.volunteers.VolunteerRepository
import org.hack4impact.api.volunteers.VolunteerStatus
import org.hack4impact.api.volunteers.VolunteerType
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/register")
class RegistrationController(
	private val volunteers: VolunteerRepository,
	private val emails: VolunteerEmailRepository,
	private val accounts: VolunteerAccountRepository,
	private val academicProfiles: AcademicProfileRepository,
	private val professionalProfiles: ProfessionalProfileRepository,
	private val chapters: ChapterRepository,
	private val memberships: MembershipRepository,
	private val terms: AcademicTermRepository,
) {
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	fun create(@AuthenticationPrincipal token: Jwt, @Valid @RequestBody input: RegistrationInput): Volunteer {
		val chapter = findOpenChapter(input.chapterCode)
		requireGraduationMatches(input.type, findTerm(chapter, input.academicProfile.graduationTermId))

		val volunteer = volunteers.save(
			Volunteer(
				firstName = input.firstName,
				lastName = input.lastName,
				preferredName = input.preferredName,
				type = input.type,
				status = VolunteerStatus.active,
				source = Source.registered,
				notes = null,
			),
		)
		saveEmail(volunteer, token)
		saveAccounts(volunteer, token, input)
		saveMemberships(volunteer, chapter, input.memberships)
		saveProfiles(volunteer, input)
		return volunteer
	}

	private fun saveEmail(volunteer: Volunteer, token: Jwt) {
		emails.save(
			VolunteerEmail(
				volunteerId = volunteer.id!!,
				email = token.getClaimAsString("email")!!.lowercase(),
				type = EmailType.org,
				isPrimary = false,
				source = Source.registered,
			),
		)
	}

	private fun saveAccounts(volunteer: Volunteer, token: Jwt, input: RegistrationInput) {
		val externalIds = mapOf(
			AccountProvider.google to token.subject!!,
			AccountProvider.github to input.github,
			AccountProvider.linkedin to input.linkedin,
			AccountProvider.website to input.website,
		)
		for ((provider, externalId) in externalIds) {
			if (externalId != null) {
				accounts.save(
					VolunteerAccount(
						volunteerId = volunteer.id!!,
						provider = provider,
						externalId = externalId,
						source = Source.registered,
					),
				)
			}
		}
	}

	private fun saveMemberships(volunteer: Volunteer, chapter: Chapter, inputs: List<RegistrationMembership>) {
		val stretches = inputs.map {
			Membership(
				volunteerId = volunteer.id!!,
				kind = MembershipKind.chapter,
				chapterId = chapter.id,
				startDate = findStartedTerm(chapter, it.startTermId).startDate,
				endDate = it.endTermId?.let { id -> findEndedTerm(chapter, id).endDate },
				source = Source.registered,
			)
		}
		requireNoOverlaps(stretches)
		memberships.saveAll(stretches)
	}

	private fun saveProfiles(volunteer: Volunteer, input: RegistrationInput) {
		academicProfiles.save(
			AcademicProfile(
				volunteerId = volunteer.id!!,
				graduationTermId = input.academicProfile.graduationTermId,
				major = input.academicProfile.major,
				degreeType = input.academicProfile.degreeType,
			),
		)
		if (input.professionalProfile != null) {
			professionalProfiles.save(
				ProfessionalProfile(
					volunteerId = volunteer.id,
					employer = input.professionalProfile.employer,
					jobTitle = input.professionalProfile.jobTitle,
				),
			)
		}
	}

	private fun findOpenChapter(code: String): Chapter =
		chapters.findByCodeAndDeletedAtIsNull(code)?.takeIf { it.isPublic }
			?: throw badRequest("No active or supported chapter $code")

	private fun findTerm(chapter: Chapter, id: UUID): AcademicTerm =
		terms.findByIdAndAcademicInstitutionId(id, chapter.academicInstitutionId)
			?: throw badRequest("No academic term $id for chapter ${chapter.code}")

	private fun findStartedTerm(chapter: Chapter, id: UUID): AcademicTerm {
		val term = findTerm(chapter, id)
		if (term.startDate > LocalDate.now()) {
			throw badRequest("A membership can't start in a future term")
		}
		return term
	}

	private fun findEndedTerm(chapter: Chapter, id: UUID): AcademicTerm {
		val term = findTerm(chapter, id)
		if (!term.hasEnded()) {
			throw badRequest("A membership's last term must have ended. Leave it out for a current member")
		}
		return term
	}

	private fun requireGraduationMatches(type: VolunteerType, graduation: AcademicTerm) {
		when (type) {
			VolunteerType.student -> if (graduation.hasEnded()) throw badRequest("A student's graduation term can't have ended")
			VolunteerType.alumni -> if (!graduation.hasEnded()) throw badRequest("An alum's graduation term must have ended")
			VolunteerType.community -> throw badRequest("Only students and alumni can register")
		}
	}

	private fun requireNoOverlaps(stretches: List<Membership>) {
		val overlaps = stretches.sortedBy { it.startDate }.zipWithNext().any { (earlier, later) ->
			earlier.endDate == null || earlier.endDate >= later.startDate
		}
		if (overlaps) {
			throw badRequest("Memberships can't overlap")
		}
	}

	private fun AcademicTerm.hasEnded(): Boolean = endDate < LocalDate.now()

	private fun badRequest(message: String) = ResponseStatusException(HttpStatus.BAD_REQUEST, message)
}
