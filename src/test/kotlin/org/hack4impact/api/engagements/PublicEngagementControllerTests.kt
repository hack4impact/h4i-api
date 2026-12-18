package org.hack4impact.api.engagements

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.chapters.ChapterRepository
import org.hack4impact.api.chapters.ChapterStatus
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.partners.PartnerStatus
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.projects.ProjectStatus
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class PublicEngagementControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val chapters: ChapterRepository,
	@Autowired private val projects: ProjectRepository,
	@Autowired private val partners: PartnerRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists engagements whose chapter, project and partner are all public`() {
		val umd = data.chapter("umd")
		val rise = projects.save(data.project("Rise").copy(status = ProjectStatus.approved))
		val foodBank = data.partner("Food Bank")
		data.engagement(umd, rise, foodBank)
		data.engagement(chapters.save(data.chapter("gt").copy(status = ChapterStatus.inactive)), rise, foodBank)
		data.engagement(umd, data.project("Draft"), foodBank)
		val garden = projects.save(data.project("Garden").copy(status = ProjectStatus.approved))
		data.engagement(umd, garden, partners.save(data.partner("Closed").copy(status = PartnerStatus.suspended)))

		mvc.get("/api/public/engagements").andExpect {
			status { isOk() }
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].chapterCode") { value("umd") }
			jsonPath("$[0].project.name") { value("Rise") }
			jsonPath("$[0].partner.name") { value("Food Bank") }
			jsonPath("$[0].startDate") { value("2026-01-15") }
			jsonPath("$[0].id") { doesNotExist() }
			jsonPath("$[0].status") { doesNotExist() }
		}
	}

	@Test
	fun `filters by chapter, project and partner`() {
		val umd = data.chapter("umd")
		val rise = projects.save(data.project("Rise").copy(status = ProjectStatus.approved))
		val tutor = projects.save(data.project("Tutor").copy(status = ProjectStatus.unknown))
		val foodBank = data.partner("Food Bank")
		val library = data.partner("Library")
		data.engagement(umd, rise, foodBank)
		data.engagement(umd, tutor, library)
		data.engagement(data.chapter("gt"), rise, library)

		mvc.get("/api/public/engagements?chapter=umd").andExpect { jsonPath("$.length()") { value(2) } }
		mvc.get("/api/public/engagements?project=${rise.id}").andExpect { jsonPath("$.length()") { value(2) } }
		mvc.get("/api/public/engagements?partner=${library.id}").andExpect { jsonPath("$.length()") { value(2) } }
		mvc.get("/api/public/engagements?chapter=gt&partner=${library.id}").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].project.name") { value("Rise") }
		}
	}
}
