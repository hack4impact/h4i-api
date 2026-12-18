package org.hack4impact.api.registration

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Pattern
import org.hack4impact.api.volunteers.ProfessionalProfileInput
import org.hack4impact.api.volunteers.VolunteerType
import java.util.UUID

data class RegistrationInput(
	@field:NotBlank val firstName: String,
	@field:NotBlank val lastName: String,
	val preferredName: String? = null,
	val type: VolunteerType,
	val chapterCode: String,
	@field:NotEmpty val memberships: List<RegistrationMembership>,
	@field:Valid val academicProfile: RegistrationAcademicProfile,
	@field:Valid val professionalProfile: ProfessionalProfileInput? = null,
	@field:Pattern(regexp = "[A-Za-z0-9-]+", message = "must be a username") val github: String? = null,
	@field:Pattern(regexp = "[^\\s/]+", message = "must be a username") val linkedin: String? = null,
	@field:Pattern(regexp = "https?://\\S+", message = "must be a full link") val website: String? = null,
)

data class RegistrationMembership(
	val startTermId: UUID,
	val endTermId: UUID? = null,
)

data class RegistrationAcademicProfile(
	@field:NotBlank val major: String,
	@field:NotBlank val degreeType: String,
	val graduationTermId: UUID,
)
