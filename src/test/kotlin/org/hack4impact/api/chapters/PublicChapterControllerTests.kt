package org.hack4impact.api.chapters

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.hack4impact.api.partners.PartnerRepository
import org.hack4impact.api.partners.PartnerStatus
import org.hack4impact.api.projects.ProjectRepository
import org.hack4impact.api.projects.ProjectStatus
import org.hamcrest.Matchers.containsInAnyOrder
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
class PublicChapterControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val chapters: ChapterRepository,
	@Autowired private val projects: ProjectRepository,
	@Autowired private val partners: PartnerRepository,
) {
	private fun chapter(code: String, status: ChapterStatus) =
		chapters.save(data.chapter(code).copy(status = status, notes = "Private"))

	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists active and supported chapters without private fields`() {
		chapter("gt", ChapterStatus.active)
		chapter("umd", ChapterStatus.supported)
		chapter("uva", ChapterStatus.pending)
		chapter("vt", ChapterStatus.inactive)
		chapter("jhu", ChapterStatus.suspended)

		mvc.get("/api/public/chapters").andExpect {
			jsonPath("$[*].code") { value(containsInAnyOrder("gt", "umd")) }
			jsonPath("$[0].notes") { doesNotExist() }
			jsonPath("$[0].createdAt") { doesNotExist() }
		}
		mvc.get("/api/public/chapters/umd").andExpect { jsonPath("$.name") { value("UMD") } }
		mvc.get("/api/public/chapters/uva").andExpect { status { isNotFound() } }
	}

	@Test
	fun `lists a chapter's current public projects and partners`() {
		val gt = chapter("gt", ChapterStatus.active)
		val rise = projects.save(data.project("Rise").copy(status = ProjectStatus.approved))
		data.engagement(gt, rise, data.partner("Food Bank"))
		val suspended = partners.save(data.partner("Library").copy(status = PartnerStatus.suspended))
		data.engagement(gt, data.project("Pantry"), suspended)

		mvc.get("/api/public/chapters/gt/projects").andExpect {
			jsonPath("$[*].name") { value(containsInAnyOrder("Rise")) }
		}
		mvc.get("/api/public/chapters/gt/partners").andExpect {
			jsonPath("$[*].name") { value(containsInAnyOrder("Food Bank")) }
		}
	}
}
