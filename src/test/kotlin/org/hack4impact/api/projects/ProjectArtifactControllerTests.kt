package org.hack4impact.api.projects

import org.hack4impact.api.TestData
import org.hack4impact.api.TestcontainersConfiguration
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = ["ADMIN"])
class ProjectArtifactControllerTests(
	@Autowired private val mvc: MockMvc,
	@Autowired private val data: TestData,
	@Autowired private val artifacts: ProjectArtifactRepository,
) {
	private lateinit var rise: Project
	private lateinit var path: String

	@BeforeEach
	fun setUp() {
		data.clear()
		rise = data.project("Rise")
		path = "/api/projects/${rise.id}/artifacts"
	}

	private fun add(body: String) = mvc.post(path) {
		contentType = MediaType.APPLICATION_JSON
		content = body
	}

	@Test
	fun `creates, reads, updates and deletes an artifact`() {
		add("""{"type": "code", "link": "https://github.com/hack4impact/rise"}""").andExpect {
			status { isCreated() }
			jsonPath("$.type") { value("code") }
		}
		val artifact = artifacts.save(
			ProjectArtifact(projectId = rise.id!!, type = ArtifactType.live, link = "https://rise.example"),
		)

		mvc.get(path).andExpect { jsonPath("$.length()") { value(2) } }

		mvc.put("$path/${artifact.id}") {
			contentType = MediaType.APPLICATION_JSON
			content = """{"type": "live", "link": "https://rise.org"}"""
		}.andExpect { jsonPath("$.link") { value("https://rise.org") } }

		mvc.delete("$path/${artifact.id}").andExpect { status { isNoContent() } }
		mvc.get("$path/${artifact.id}").andExpect { status { isNotFound() } }
	}
}
