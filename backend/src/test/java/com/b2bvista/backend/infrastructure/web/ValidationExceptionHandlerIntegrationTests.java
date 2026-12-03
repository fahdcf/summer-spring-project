package com.b2bvista.backend.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.b2bvista.backend.onboarding.api.OnboardingRequest;
import com.b2bvista.backend.onboarding.api.OrganizationType;

import jakarta.validation.Valid;

@SpringBootTest
@AutoConfigureMockMvc
@Import(ValidationExceptionHandlerIntegrationTests.TestOnboardingController.class)
class ValidationExceptionHandlerIntegrationTests extends com.b2bvista.backend.AbstractIntegrationTest{

	@Autowired
	private org.springframework.test.web.servlet.MockMvc mockMvc;

	@Test
	void invalidOrganizationTypeReturnsUnprocessableEntity() throws Exception {
		mockMvc.perform(post("/api/v1/onboarding-validation")
			.with(jwt())
			.contentType("application/json")
			.content("""
				{
				  "organizationName": "Acme Supplies",
				  "organizationType": "SUPERADMIN",
				  "phone": "+33123456789",
				  "firstName": "Jane",
				  "lastName": "Doe"
				}
				"""))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.status").value(422))
			.andExpect(jsonPath("$.message").value("Validation failed"))
			.andExpect(jsonPath("$.errors.request").exists());
	}

	@Test
	void missingOrganizationNameReturnsUnprocessableEntity() throws Exception {
		mockMvc.perform(post("/api/v1/onboarding-validation")
			.with(jwt())
			.contentType("application/json")
			.content("""
				{
				  "organizationType": "SUPPLIER",
				  "phone": "+33123456789",
				  "firstName": "Jane",
				  "lastName": "Doe"
				}
				"""))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.status").value(422))
			.andExpect(jsonPath("$.errors.organizationName").exists());
	}

	@RestController
	static class TestOnboardingController {

		@PostMapping("/api/v1/onboarding-validation")
		void create(@Valid @RequestBody OnboardingRequest request) {
			if (request.getOrganizationType() == OrganizationType.SUPPLIER) {
				return;
			}
		}
	}
}
