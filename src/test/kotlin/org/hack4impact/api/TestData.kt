package org.hack4impact.api

import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.ChapterStatus
import org.hack4impact.api.chapters.Membership
import org.hack4impact.api.chapters.MembershipKind
import org.hack4impact.api.chapters.MembershipRepository
import org.hack4impact.api.engagements.Assignment
import org.hack4impact.api.engagements.AssignmentRepository
import org.hack4impact.api.engagements.Engagement
import org.hack4impact.api.engagements.EngagementRepository
import org.hack4impact.api.engagements.EngagementStatus
import org.hack4impact.api.institutions.AcademicTerm
import org.hack4impact.api.institutions.AcademicTermRepository
import org.hack4impact.api.institutions.Institution
import org.hack4impact.api.institutions.InstitutionRepository
import org.hack4impact.api.institutions.Season
import org.hack4impact.api.leadership.LeadershipArea
import org.hack4impact.api.leadership.LeadershipAssignment
import org.hack4impact.api.leadership.LeadershipAssignmentRepository
import org.hack4impact.api.leadership.LeadershipRole
import org.hack4impact.api.leadership.LeadershipRoleArea
import org.hack4impact.api.leadership.LeadershipRoleRepository
import org.hack4impact.api.partners.Partner
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.partners.PartnerStatus
import org.hack4impact.api.projects.Project
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.projects.ProjectRole
import org.hack4impact.api.projects.ProjectRoleRepository
import org.hack4impact.api.projects.ProjectStatus
import org.hack4impact.api.volunteers.AccountProvider
import org.hack4impact.api.volunteers.Volunteer
import org.hack4impact.api.volunteers.VolunteerAccount
import org.hack4impact.api.volunteers.VolunteerAccountRepository
import org.hack4impact.api.volunteers.VolunteerRepository
import org.hack4impact.api.volunteers.VolunteerStatus
import org.hack4impact.api.volunteers.VolunteerType
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.LocalDate

@TestComponent
class TestData(
	private val jdbc: JdbcClient,
	private val volunteers: VolunteerRepository,
	private val institutions: InstitutionRepository,
	private val terms: AcademicTermRepository,
	private val chapters: ChapterRepository,
	private val partners: PartnerRepository,
	private val projects: ProjectRepository,
	private val roles: ProjectRoleRepository,
	private val engagements: EngagementRepository,
	private val memberships: MembershipRepository,
	private val assignments: AssignmentRepository,
	private val leadershipRoles: LeadershipRoleRepository,
	private val leadershipAssignments: LeadershipAssignmentRepository,
	private val accounts: VolunteerAccountRepository,
) {
	fun clear() {
		jdbc.sql("TRUNCATE volunteers, addresses, academic_institutions, partners, projects, project_roles, leadership_roles CASCADE").update()
	}

	fun volunteer(firstName: String): Volunteer = volunteers.save(
		Volunteer(
			firstName = firstName,
			lastName = "Test",
			preferredName = null,
			type = VolunteerType.student,
			status = VolunteerStatus.active,
			source = Source.registered,
			notes = null,
		),
	)

	fun googleAccount(volunteer: Volunteer, googleId: String): VolunteerAccount = accounts.save(
		VolunteerAccount(
			volunteerId = volunteer.id!!,
			provider = AccountProvider.google,
			externalId = googleId,
			source = Source.registered,
		),
	)

	fun academicInstitution(name: String): Institution = institutions.save(Institution(name = name, addressId = null))

	fun academicTerm(institution: Institution): AcademicTerm = terms.save(
		AcademicTerm(
			academicInstitutionId = institution.id!!,
			season = Season.spring,
			year = 2027,
			code = "S27",
			startDate = LocalDate.of(2027, 1, 25),
			endDate = LocalDate.of(2027, 5, 15),
		),
	)

	fun chapter(code: String): Chapter = chapters.save(
		Chapter(
			academicInstitutionId = academicInstitution("University $code").id!!,
			name = code.uppercase(),
			code = code,
			status = ChapterStatus.active,
			website = null,
			email = null,
			foundedOn = null,
			notes = null,
		),
	)

	fun membership(chapter: Chapter, volunteer: Volunteer): Membership = memberships.save(
		Membership(
			volunteerId = volunteer.id!!,
			kind = MembershipKind.chapter,
			chapterId = chapter.id,
			startDate = LocalDate.of(2026, 1, 15),
			endDate = null,
			source = Source.registered,
		),
	)

	fun leadershipRole(name: String, vararg areas: LeadershipArea): LeadershipRole =
		leadershipRoles.save(LeadershipRole(name = name, areas = areas.map(::LeadershipRoleArea).toSet()))

	fun leadershipAssignment(
		chapter: Chapter,
		volunteer: Volunteer,
		role: LeadershipRole,
		startDate: LocalDate = LocalDate.of(2026, 1, 15),
		endDate: LocalDate? = null,
	): LeadershipAssignment = leadershipAssignments.save(
		LeadershipAssignment(
			volunteerId = volunteer.id!!,
			chapterId = chapter.id!!,
			leadershipRoleId = role.id!!,
			startDate = startDate,
			endDate = endDate,
		),
	)

	fun partner(name: String): Partner = partners.save(
		Partner(
			name = name,
			description = null,
			website = null,
			email = null,
			ein = null,
			addressId = null,
			status = PartnerStatus.active,
			source = Source.registered,
			notes = null,
		),
	)

	fun project(name: String): Project = projects.save(
		Project(name = name, description = null, status = ProjectStatus.draft, source = Source.registered, notes = null),
	)

	fun projectRole(name: String, isLead: Boolean = false): ProjectRole = roles.save(ProjectRole(name = name, isLead = isLead))

	fun engagement(chapter: Chapter, project: Project, partner: Partner): Engagement = engagements.save(
		Engagement(
			chapterId = chapter.id!!,
			projectId = project.id,
			partnerId = partner.id,
			status = EngagementStatus.active,
			startDate = LocalDate.of(2026, 1, 15),
			endDate = null,
			source = Source.registered,
		),
	)

	fun assignment(engagement: Engagement, volunteer: Volunteer, role: ProjectRole): Assignment = assignments.save(
		Assignment(
			volunteerId = volunteer.id!!,
			projectEngagementId = engagement.id!!,
			projectRoleId = role.id!!,
			startDate = LocalDate.of(2026, 1, 15),
			endDate = null,
		),
	)
}
