package org.hack4impact.api.projects

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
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
class PublicProjectControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val projects: ProjectRepository,
	@Autowired private val artifacts: ProjectArtifactRepository,
) {
	@BeforeEach
	fun setUp() {
		data.clear()
	}

	@Test
	fun `lists approved and unknown projects without private fields`() {
		val rise = projects.save(data.project("Rise").copy(status = ProjectStatus.approved, notes = "Private"))
		projects.save(data.project("Imported").copy(status = ProjectStatus.unknown))
		val pantry = data.project("Pantry")

		mvc.get("/api/public/projects").andExpect {
			jsonPath("$.length()") { value(2) }
			jsonPath("$[0].status") { doesNotExist() }
			jsonPath("$[0].notes") { doesNotExist() }
		}
		mvc.get("/api/public/projects/${rise.id}").andExpect { status { isOk() } }
		mvc.get("/api/public/projects/${pantry.id}").andExpect { status { isNotFound() } }
	}

	@Test
	fun `includes each project's artifacts`() {
		val rise = projects.save(data.project("Rise").copy(status = ProjectStatus.approved))
		projects.save(data.project("Imported").copy(status = ProjectStatus.unknown))
		artifacts.save(ProjectArtifact(projectId = rise.id!!, type = ArtifactType.live, link = "https://rise.org"))

		mvc.get("/api/public/projects").andExpect {
			jsonPath("$[?(@.name == 'Rise')].artifacts[0].link") { value("https://rise.org") }
			jsonPath("$[?(@.name == 'Imported')].artifacts.length()") { value(0) }
		}
		mvc.get("/api/public/projects/${rise.id}").andExpect {
			jsonPath("$.artifacts[0].type") { value("live") }
			jsonPath("$.artifacts[0].id") { doesNotExist() }
		}
	}
}
