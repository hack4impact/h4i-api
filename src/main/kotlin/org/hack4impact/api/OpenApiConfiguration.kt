package org.hack4impact.api

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfiguration {
	@Bean
	fun openApi(@Value("\${info.app.version}") version: String): OpenAPI =
		OpenAPI()
			.info(Info().title("H4I Data API").version(version))
			.components(Components().addSecuritySchemes("google", SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
			.addSecurityItem(SecurityRequirement().addList("google"))

	@Bean
	fun publicPaths() = OpenApiCustomizer { openApi ->
		openApi.paths
			.filterKeys { it.startsWith("/api/public/") }
			.values
			.flatMap { it.readOperations() }
			.forEach { it.security = emptyList() }
	}
}
