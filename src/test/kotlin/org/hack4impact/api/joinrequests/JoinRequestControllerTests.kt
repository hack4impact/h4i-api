package org.hack4impact.api.joinrequests

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.Chapter
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.ChapterStatus
import org.hack4impact.api.leadership.LeadershipArea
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
import org.springframework.test.context.event.ApplicationEvents
import org.springframework.test.context.event.RecordApplicationEvents
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
class JoinRequestControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val chapters: ChapterRepository,
	@Autowired private val joinRequests: JoinRequestRepository,
) {
	@Autowired private lateinit var events: ApplicationEvents

	private val admin = jwt()
		.jwt { it.claim("email", "admin@hack4impact.org") }
		.authorities(SimpleGrantedAuthority("ROLE_ADMIN"))
	private val leader = jwt().jwt { it.subject("grace").claim("email", "grace@hack4impact.org") }
	private lateinit var umd: Chapter

	@BeforeEach
	fun setUp() {
		data.clear()
		umd = data.chapter("umd")
		val grace = data.volunteer("Grace")
		data.googleAccount(grace, "grace")
		data.leadershipAssignment(umd, grace, data.leadershipRole("Volunteers Lead", LeadershipArea.volunteers))
	}

	private fun ask(personalEmail: String = "Ada@Example.com", chapterCode: String = "umd") =
		mvc.post("/api/public/join-requests") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"firstName": "Ada", "lastName": "Lovelace", "personalEmail": "$personalEmail", "chapterCode": "$chapterCode"}"""
		}

	private fun pending(): UUID = joinRequests.findAll().single().id!!

	private fun approve(id: UUID, orgEmail: String = "ada.lovelace@hack4impact.org") =
		mvc.post("/api/chapters/umd/join-requests/$id/approve") {
			with(leader)
			contentType = MediaType.APPLICATION_JSON
			content = """{"orgEmail": "$orgEmail"}"""
		}

	@Test
	fun `anyone can ask for an account in an active chapter`() {
		ask().andExpect { status { isAccepted() } }

		mvc.get("/api/chapters/umd/join-requests") { with(leader) }.andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].personalEmail") { value("ada@example.com") }
			jsonPath("$[0].status") { value("pending") }
		}
	}

	@Test
	fun `requests need an active chapter and one pending request per email`() {
		chapters.save(data.chapter("gt").copy(status = ChapterStatus.inactive))

		ask(chapterCode = "gt").andExpect { status { isBadRequest() } }
		ask().andExpect { status { isAccepted() } }
		ask(personalEmail = "ada@example.com").andExpect { status { isConflict() } }
	}

	@Test
	fun `a leader approves a request with a new address, which starts the account`() {
		ask()
		val id = pending()

		approve(id, orgEmail = "ada@gmail.com").andExpect { status { isBadRequest() } }
		approve(id).andExpect {
			status { isOk() }
			jsonPath("$.status") { value("approved") }
			jsonPath("$.orgEmail") { value("ada.lovelace@hack4impact.org") }
			jsonPath("$.decidedBy") { value("grace@hack4impact.org") }
		}
		approve(id).andExpect { status { isConflict() } }
		assertEquals(listOf(JoinRequestApproved(id)), events.stream(JoinRequestApproved::class.java).toList())
	}

	@Test
	fun `a leader rejects a request`() {
		ask()
		val id = pending()

		mvc.post("/api/chapters/umd/join-requests/$id/reject") { with(leader) }.andExpect {
			jsonPath("$.status") { value("rejected") }
		}
		approve(id).andExpect { status { isConflict() } }
		assertEquals(0, events.stream(JoinRequestApproved::class.java).count())
	}

	@Test
	fun `only admins complete a request by hand`() {
		ask()
		val id = pending()
		approve(id)

		mvc.post("/api/chapters/umd/join-requests/$id/complete") { with(leader) }.andExpect { status { isForbidden() } }
		mvc.post("/api/chapters/umd/join-requests/$id/complete") { with(admin) }.andExpect {
			jsonPath("$.status") { value("completed") }
		}
	}

	@Test
	fun `other chapters' leaders can't see joinRequests`() {
		ask()
		val other = jwt().jwt { it.subject("ada") }
		val ada = data.volunteer("Ada")
		data.googleAccount(ada, "ada")
		data.leadershipAssignment(data.chapter("gt"), ada, data.leadershipRole("Lead", LeadershipArea.volunteers))

		mvc.get("/api/chapters/umd/join-requests") { with(other) }.andExpect { status { isForbidden() } }
	}
}
