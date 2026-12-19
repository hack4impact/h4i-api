package org.hack4impact.api

import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.leadership.LeadershipArea
import org.hack4impact.api.projects.Project
import org.hack4impact.api.volunteers.Volunteer
import org.hack4impact.api.volunteers.VolunteerRepository
import org.hack4impact.api.volunteers.VolunteerStatus
import org.hack4impact.api.volunteers.findByIdOrThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class AccessTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val volunteers: VolunteerRepository,
	@Autowired private val adminRole: JwtAuthenticationConverter,
) {
	private lateinit var umd: Chapter
	private lateinit var gt: Chapter

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		gt = data.chapter("gt")
	}

	private fun member(name: String, chapter: Chapter = umd): Volunteer {
		val volunteer = data.volunteer(name)
		data.googleAccount(volunteer, name)
		data.membership(chapter, volunteer)
		return volunteer
	}

	private fun leader(
		name: String,
		vararg areas: LeadershipArea,
		startDate: LocalDate = LocalDate.of(2026, 1, 15),
		endDate: LocalDate? = null,
	): Volunteer {
		val volunteer = member(name)
		data.leadershipAssignment(umd, volunteer, data.leadershipRole(name, *areas), startDate, endDate)
		return volunteer
	}

	private fun signedInAs(googleId: String) = jwt().jwt { it.subject(googleId) }

	private fun addMember(code: String, googleId: String) = mvc.post("/api/chapters/$code/memberships") {
		with(signedInAs(googleId))
		contentType = MediaType.APPLICATION_JSON
		content = """{"volunteerId": "${data.volunteer("New").id}"}"""
	}

	@Test
	fun `admins are listed by email`() {
		fun isAdmin(email: String): Boolean {
			val token = Jwt.withTokenValue("token").header("alg", "RS256").claim("email", email).build()
			return adminRole.convert(token).authorities.any { it.authority == "ROLE_ADMIN" }
		}

		assertTrue(isAdmin("Admin@hack4impact.org"))
		assertFalse(isAdmin("ada@hack4impact.org"))
	}

	@Test
	fun `leaders manage the areas they cover in their own chapter`() {
		leader("ada", LeadershipArea.volunteers)
		leader("grace", LeadershipArea.finance)

		addMember("umd", "ada").andExpect { status { isCreated() } }
		addMember("gt", "ada").andExpect { status { isForbidden() } }
		addMember("umd", "grace").andExpect { status { isForbidden() } }
		mvc.get("/api/chapters/umd/memberships") { with(signedInAs("grace")) }.andExpect { status { isOk() } }
		mvc.get("/api/chapters/gt/memberships") { with(signedInAs("grace")) }.andExpect { status { isForbidden() } }
	}

	@Test
	fun `leadership counts only between its dates`() {
		val today = LocalDate.now()
		leader("ended", LeadershipArea.volunteers, endDate = today.minusDays(1))
		leader("future", LeadershipArea.volunteers, startDate = today.plusDays(1))
		leader("ending", LeadershipArea.volunteers, endDate = today.plusDays(1))

		addMember("umd", "ended").andExpect { status { isForbidden() } }
		addMember("umd", "future").andExpect { status { isForbidden() } }
		addMember("umd", "ending").andExpect { status { isCreated() } }
	}

	@Test
	fun `suspended volunteers lose access`() {
		val ada = leader("ada", LeadershipArea.volunteers)
		volunteers.save(ada.copy(status = VolunteerStatus.suspended))

		addMember("umd", "ada").andExpect { status { isForbidden() } }
	}

	@Test
	fun `volunteers see and edit themselves, and leaders of their chapter can too`() {
		val bob = member("bob")
		member("carol")
		leader("ada", LeadershipArea.volunteers)
		fun edit(googleId: String, status: String) = mvc.put("/api/volunteers/${bob.id}") {
			with(signedInAs(googleId))
			contentType = MediaType.APPLICATION_JSON
			content = """{"firstName": "Robert", "lastName": "Test", "type": "student", "status": "$status"}"""
		}

		mvc.get("/api/volunteers/${bob.id}") { with(signedInAs("bob")) }.andExpect { status { isOk() } }
		mvc.get("/api/volunteers/${bob.id}") { with(signedInAs("carol")) }.andExpect { status { isForbidden() } }
		mvc.get("/api/volunteers") { with(signedInAs("ada")) }.andExpect { status { isForbidden() } }

		edit("bob", "active").andExpect { status { isOk() } }
		edit("bob", "hiatus").andExpect { status { isForbidden() } }
		edit("ada", "hiatus").andExpect { status { isOk() } }
		assertEquals(VolunteerStatus.hiatus, volunteers.findByIdOrThrow(bob.id!!).status)
	}

	@Test
	fun `only those who manage a volunteer see their notes`() {
		val bob = volunteers.save(member("bob").copy(notes = "Prefers evenings"))
		leader("ada", LeadershipArea.volunteers)
		leader("grace", LeadershipArea.finance)

		mvc.get("/api/volunteers/${bob.id}") { with(signedInAs("ada")) }.andExpect { jsonPath("$.notes") { value("Prefers evenings") } }
		mvc.get("/api/volunteers/${bob.id}") { with(signedInAs("grace")) }.andExpect { jsonPath("$.notes") { doesNotExist() } }
		mvc.get("/api/chapters/umd/volunteers") { with(signedInAs("grace")) }.andExpect { jsonPath("$[0].notes") { doesNotExist() } }
		mvc.put("/api/volunteers/${bob.id}") {
			with(signedInAs("bob"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"firstName": "Robert", "lastName": "Test", "type": "student", "status": "active"}"""
		}.andExpect { jsonPath("$.notes") { doesNotExist() } }
		assertEquals("Prefers evenings", volunteers.findByIdOrThrow(bob.id!!).notes)
	}

	@Test
	fun `only admins change leadership, org emails, addresses and a chapter's status`() {
		val bob = member("bob")
		leader("ada", LeadershipArea.chapter, LeadershipArea.volunteers, LeadershipArea.partners)
		fun addEmail(type: String) = mvc.post("/api/volunteers/${bob.id}/emails") {
			with(signedInAs("bob"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"email": "bob.$type@example.com", "type": "$type", "isPrimary": false}"""
		}
		fun editChapter(status: String) = mvc.put("/api/chapters/umd") {
			with(signedInAs("ada"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"academicInstitutionId": "${umd.academicInstitutionId}", "code": "umd", "name": "Maryland", "status": "$status"}"""
		}

		addEmail("personal").andExpect { status { isCreated() } }
		addEmail("org").andExpect { status { isForbidden() } }
		editChapter("active").andExpect { status { isOk() } }
		editChapter("inactive").andExpect { status { isForbidden() } }
		mvc.post("/api/chapters/umd/leadership-assignments") {
			with(signedInAs("ada"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"volunteerId": "${bob.id}", "leadershipRoleId": "${data.leadershipRole("Director").id}"}"""
		}.andExpect { status { isForbidden() } }
		mvc.post("/api/addresses") {
			with(signedInAs("ada"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"regionCode": "MD", "postalCode": "20742", "countryCode": "US"}"""
		}.andExpect { status { isForbidden() } }
	}

	@Test
	fun `projects are managed by their chapter's leaders and their project leads`() {
		val partner = data.partner("Food Bank")
		val ours = data.project("Pantry")
		val theirs = data.project("Tutoring")
		val engagement = data.engagement(umd, ours, partner)
		data.engagement(gt, theirs, data.partner("School"))
		leader("ada", LeadershipArea.projects)
		data.assignment(engagement, member("lead"), data.projectRole("Tech Lead", isLead = true))
		fun edit(project: Project, googleId: String) = mvc.put("/api/projects/${project.id}") {
			with(signedInAs(googleId))
			contentType = MediaType.APPLICATION_JSON
			content = """{"name": "${project.name} 2", "status": "draft"}"""
		}

		edit(ours, "ada").andExpect { status { isOk() } }
		edit(theirs, "ada").andExpect { status { isForbidden() } }
		edit(ours, "lead").andExpect { status { isOk() } }
		mvc.post("/api/chapters/umd/engagements/${engagement.id}/assignments") {
			with(signedInAs("lead"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"volunteerId": "${member("dev").id}", "projectRoleId": "${data.projectRole("Developer").id}"}"""
		}.andExpect { status { isCreated() } }
	}

	@Test
	fun `leaders link their chapter only to projects no other chapter works on`() {
		val partner = data.partner("Food Bank")
		val theirs = data.project("Tutoring")
		data.engagement(gt, theirs, data.partner("School"))
		leader("ada", LeadershipArea.projects)
		fun link(project: Project) = mvc.post("/api/chapters/umd/engagements") {
			with(signedInAs("ada"))
			contentType = MediaType.APPLICATION_JSON
			content = """{"projectId": "${project.id}", "partnerId": "${partner.id}", "status": "active", "startDate": "2026-09-01"}"""
		}

		link(theirs).andExpect { status { isForbidden() } }
		link(data.project("Pantry")).andExpect { status { isCreated() } }
	}
}
