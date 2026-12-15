package org.hack4impact.api

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@Import(TestcontainersConfiguration::class, TestData::class)
@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests(@Autowired private val mvc: MockMvc) {
	private val security = SecurityConfiguration()

	private fun token(domain: String, verified: Boolean) = Jwt.withTokenValue("token")
		.header("alg", "RS256")
		.claim("hd", domain)
		.claim("email_verified", verified)
		.build()

	@Test
	fun `the API needs a token`() {
		mvc.get("/api/volunteers").andExpect { status { isUnauthorized() } }
		mvc.post("/api/public/chapters").andExpect { status { isUnauthorized() } }
		mvc.get("/api/volunteers") { with(jwt()) }.andExpect { status { isOk() } }
	}

	@Test
	fun `public reads need no token`() {
		mvc.get("/api/public/chapters").andExpect { status { isOk() } }
	}

	@Test
	fun `tokens must be for a verified hack4impact org account`() {
		assertFalse(security.workspaceDomain().validate(token("hack4impact.org", true)).hasErrors())
		assertTrue(security.workspaceDomain().validate(token("gmail.com", true)).hasErrors())
		assertTrue(security.workspaceDomain().validate(Jwt.withTokenValue("token").header("alg", "RS256").subject("service").build()).hasErrors())
		assertFalse(security.verifiedEmail().validate(token("hack4impact.org", true)).hasErrors())
		assertTrue(security.verifiedEmail().validate(token("hack4impact.org", false)).hasErrors())
	}
}
