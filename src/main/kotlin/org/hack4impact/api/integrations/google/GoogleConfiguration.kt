package org.hack4impact.api.integrations.google

import com.google.auth.oauth2.GoogleCredentials
import org.hack4impact.api.joinrequests.JoinRequestRepository
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import java.io.FileInputStream

@ConfigurationProperties("integrations.google")
data class GoogleProperties(val credentials: String, val admin: String, val sender: String)

@Configuration
@ConditionalOnBooleanProperty("integrations.google.enabled")
@EnableConfigurationProperties(GoogleProperties::class)
class GoogleConfiguration {
	@Bean
	fun googleClient(properties: GoogleProperties): GoogleClient {
		val credentials = FileInputStream(properties.credentials).use { GoogleCredentials.fromStream(it) }
		return GoogleClient(RestClient.create(), credentials, properties.admin, properties.sender)
	}

	@Bean
	fun accountProvisioning(joinRequests: JoinRequestRepository, google: GoogleClient) = AccountProvisioning(joinRequests, google)
}
