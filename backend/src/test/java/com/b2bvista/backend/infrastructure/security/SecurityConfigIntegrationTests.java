package com.b2bvista.backend.infrastructure.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SecurityConfigIntegrationTests.TestApiController.class)
class SecurityConfigIntegrationTests extends com.b2bvista.backend.AbstractIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void actuatorHealthIsPublic() throws Exception {
		mockMvc.perform(get("/actuator/health"))
			.andExpect(status().isOk());
	}

	@Test
	void apiEndpointWithoutTokenReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/v1/test"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void apiEndpointWithInvalidJwtReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/api/v1/test").header("Authorization", "Bearer invalid-token"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void apiEndpointWithAuthenticatedJwtCanReadSubject() throws Exception {
		mockMvc.perform(get("/api/v1/test").with(jwt().jwt(token -> token.subject("user_123"))))
			.andExpect(status().isOk())
			.andExpect(content().string("user_123"));
	}

	@RestController
	static class TestApiController {

		@GetMapping("/api/v1/test")
		String currentUserId(@AuthenticationPrincipal Jwt jwt) {
			return jwt.getSubject();
		}
	}
}
