package org.hack4impact.api.projects

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/public/projects")
class PublicProjectController(
	private val projects: ProjectRepository,
	private val artifacts: ProjectArtifactRepository,
) {
	@GetMapping
	fun list(): List<PublicProject> = projects.findByDeletedAtIsNull().filter { it.isPublic }.map { it.toPublic() }

	@GetMapping("/{id}")
	fun get(@PathVariable id: UUID): PublicProject = findProject(id).toPublic()

	@GetMapping("/{id}/artifacts")
	fun artifacts(@PathVariable id: UUID): List<PublicProjectArtifact> =
		artifacts.findByProjectId(findProject(id).id!!).map { it.toPublic() }

	private fun findProject(id: UUID): Project =
		projects.findByIdAndDeletedAtIsNull(id)?.takeIf { it.isPublic }
			?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No project $id")
}
