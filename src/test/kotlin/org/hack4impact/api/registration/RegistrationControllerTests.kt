package org.hack4impact.api.registration

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.ChapterStatus
import org.hack4impact.api.institutions.AcademicTerm
import org.hack4impact.api.institutions.AcademicTermRepository
import org.hack4impact.api.institutions.Season
import org.hack4impact.api.leadership.LeadershipArea
import org.hack4impact.api.volunteers.VolunteerRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.util.UUID

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class RegistrationControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val chapters: ChapterRepository,
	@Autowired private val terms: AcademicTermRepository,
	@Autowired private val volunteers: VolunteerRepository,
) {
	private val today = LocalDate.now()
	private val ada = jwt().jwt { it.subject("1122334455").claim("email", "Ada@hack4impact.org") }
	private val admin = jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN"))

	private lateinit var umd: Chapter
	private lateinit var first: AcademicTerm
	private lateinit var second: AcademicTerm
	private lateinit var current: AcademicTerm
	private lateinit var future: AcademicTerm

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		first = term(umd, 2001, today.minusDays(400), today.minusDays(300))
		second = term(umd, 2002, today.minusDays(299), today.minusDays(200))
		current = term(umd, 2003, today.minusDays(50), today.plusDays(50))
		future = term(umd, 2004, today.plusDays(51), today.plusDays(150))
	}

	private fun term(chapter: Chapter, year: Int, startDate: LocalDate, endDate: LocalDate): AcademicTerm = terms.save(
		AcademicTerm(
			academicInstitutionId = chapter.academicInstitutionId,
			season = Season.fall,
			year = year,
			code = "FA",
			startDate = startDate,
			endDate = endDate,
		),
	)

	private fun stretch(start: AcademicTerm, end: AcademicTerm? = null) =
		"""{"startTermId": "${start.id}", "endTermId": ${end?.let { "\"${it.id}\"" }}}"""

	private fun register(
		type: String = "student",
		graduationTermId: UUID? = future.id,
		memberships: String = stretch(current),
		github: String = "ada",
	) = mvc.post("/api/register") {
		with(ada)
		contentType = MediaType.APPLICATION_JSON
		content = """
			{
				"firstName": "Ada",
				"lastName": "Lovelace",
				"type": "$type",
				"chapterCode": "umd",
				"memberships": [$memberships],
				"academicProfile": {
					"major": "Mathematics",
					"degreeType": "BS",
					"graduationTermId": "$graduationTermId"
				},
				"professionalProfile": {"employer": "Analytical Engines", "jobTitle": "Programmer"},
				"github": "$github",
				"website": "https://ada.example.org"
			}
		"""
	}

	@Test
	fun `registers a volunteer and shows them at me`() {
		mvc.get("/api/me") { with(ada) }.andExpect { status { isNotFound() } }

		register(memberships = "${stretch(first, first)}, ${stretch(current)}").andExpect {
			status { isCreated() }
			jsonPath("$.status") { value("active") }
			jsonPath("$.source") { value("registered") }
		}

		mvc.get("/api/me") { with(ada) }.andExpect {
			status { isOk() }
			jsonPath("$.firstName") { value("Ada") }
			jsonPath("$.chapterCode") { value("umd") }
			jsonPath("$.isAdmin") { value(false) }
			jsonPath("$.leadership.length()") { value(0) }
		}
		mvc.get("/api/chapters/umd/memberships") { with(admin) }.andExpect {
			jsonPath("$.length()") { value(2) }
			jsonPath("$[?(@.startDate == '${first.startDate}' && @.endDate == '${first.endDate}')]") { isNotEmpty() }
			jsonPath("$[?(@.startDate == '${current.startDate}' && @.endDate == null)]") { isNotEmpty() }
		}

		val volunteer = "/api/volunteers/${volunteers.findByDeletedAtIsNull().single().id}"
		mvc.get("$volunteer/emails") { with(ada) }.andExpect {
			jsonPath("$[0].email") { value("ada@hack4impact.org") }
			jsonPath("$[0].type") { value("org") }
		}
		mvc.get("$volunteer/accounts") { with(ada) }.andExpect {
			jsonPath("$.length()") { value(3) }
			jsonPath("$[?(@.provider == 'google' && @.externalId == '1122334455')]") { isNotEmpty() }
		}
		mvc.get("$volunteer/academic-profiles") { with(ada) }.andExpect { jsonPath("$.length()") { value(1) } }
		mvc.get("$volunteer/professional-profiles") { with(ada) }.andExpect { jsonPath("$.length()") { value(1) } }
	}

	@Test
	fun `me lists only current leadership`() {
		register().andExpect { status { isCreated() } }
		val volunteer = volunteers.findByDeletedAtIsNull().single()
		val director = data.leadershipRole("Director", LeadershipArea.volunteers, LeadershipArea.chapter)
		data.leadershipAssignment(umd, volunteer, director)
		data.leadershipAssignment(umd, volunteer, data.leadershipRole("Treasurer"), endDate = today.plusDays(1))
		data.leadershipAssignment(umd, volunteer, data.leadershipRole("Recruiter"), endDate = today.minusDays(1))

		mvc.get("/api/me") { with(ada) }.andExpect {
			jsonPath("$.leadership.length()") { value(2) }
			jsonPath("$.leadership[0].chapterCode") { value("umd") }
			jsonPath("$.leadership[0].role") { value("Director") }
			jsonPath("$.leadership[0].areas[0]") { value("chapter") }
			jsonPath("$.leadership[0].areas[1]") { value("volunteers") }
			jsonPath("$.leadership[1].role") { value("Treasurer") }
		}
	}

	@Test
	fun `a volunteer registers once`() {
		register().andExpect { status { isCreated() } }
		register().andExpect { status { isConflict() } }
		assertEquals(1, volunteers.findByDeletedAtIsNull().size)
	}

	@Test
	fun `the graduation term must match the type`() {
		register(type = "student", graduationTermId = second.id).andExpect { status { isBadRequest() } }
		register(type = "alumni", graduationTermId = future.id).andExpect { status { isBadRequest() } }
		register(type = "community").andExpect { status { isBadRequest() } }
		register(type = "alumni", graduationTermId = second.id).andExpect { status { isCreated() } }
	}

	@Test
	fun `memberships must be valid stretches`() {
		register(memberships = "").andExpect { status { isBadRequest() } }
		register(memberships = stretch(future)).andExpect { status { isBadRequest() } }
		register(memberships = stretch(first, current)).andExpect { status { isBadRequest() } }
		register(memberships = stretch(second, first)).andExpect { status { isBadRequest() } }
		register(memberships = "${stretch(first, second)}, ${stretch(second, second)}").andExpect { status { isBadRequest() } }
		register(memberships = "${stretch(first)}, ${stretch(current)}").andExpect { status { isBadRequest() } }
		assertEquals(0, volunteers.findByDeletedAtIsNull().size)
	}

	@Test
	fun `terms must belong to the chapter's academic institution`() {
		val other = term(data.chapter("gt"), 2003, today.minusDays(50), today.plusDays(50))
		register(memberships = stretch(other)).andExpect { status { isBadRequest() } }
		register(graduationTermId = other.id).andExpect { status { isBadRequest() } }
	}

	@Test
	fun `the chapter must be active or supported`() {
		chapters.save(umd.copy(status = ChapterStatus.inactive))
		register().andExpect { status { isBadRequest() } }
	}

	@Test
	fun `github takes a username, not a link`() {
		register(github = "https://github.com/ada").andExpect { status { isBadRequest() } }
	}
}
