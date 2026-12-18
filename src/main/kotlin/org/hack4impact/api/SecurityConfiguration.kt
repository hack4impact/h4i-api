package org.hack4impact.api

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtClaimValidator
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableMethodSecurity
class SecurityConfiguration {
	@Bean
	fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
		http {
			authorizeHttpRequests {
				authorize(HttpMethod.GET, "/api/public/**", permitAll)
				authorize(HttpMethod.POST, "/api/public/join-requests", permitAll)
				authorize("/actuator/health/**", permitAll)
				authorize("/actuator/info", permitAll)
				authorize("/error", permitAll)
				authorize("/v3/api-docs/**", permitAll)
				authorize("/swagger-ui/**", permitAll)
				authorize("/swagger-ui.html", permitAll)
				authorize(anyRequest, authenticated)
			}
			oauth2ResourceServer { jwt { } }
			csrf { disable() }
		}
		return http.build()
	}

	@Bean
	fun jwtAuthenticationConverter(@Value("\${api.admins}") admins: Set<String>) = JwtAuthenticationConverter().apply {
		val emails = admins.map { it.lowercase() }
		setJwtGrantedAuthoritiesConverter { jwt ->
			val isAdmin = jwt.getClaimAsString("email")?.lowercase() in emails
			if (isAdmin) listOf(SimpleGrantedAuthority("ROLE_ADMIN")) else emptyList()
		}
	}

	@Bean
	fun workspaceDomain(): OAuth2TokenValidator<Jwt> =
		JwtClaimValidator<String>("hd") { it == "hack4impact.org" }

	@Bean
	fun verifiedEmail(): OAuth2TokenValidator<Jwt> =
		JwtClaimValidator<Boolean>("email_verified") { it == true }
}
