package com.b2bvista.backend.onboarding.api;

import com.b2bvista.backend.application.onboarding.CompleteOnboardingUseCase;
import com.b2bvista.backend.domain.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/onboarding")
@Tag(name = "Onboarding")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Clerk session token"
)
public class OnboardingController {

    private final CompleteOnboardingUseCase completeOnboardingUseCase;

    public OnboardingController(CompleteOnboardingUseCase completeOnboardingUseCase) {
        this.completeOnboardingUseCase = completeOnboardingUseCase;
    }

    @PostMapping
    @Operation(
            summary = "Complete supplier onboarding",
            description = "Creates the supplier organization and its owner user for the authenticated Clerk user.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Onboarding completed"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "409", description = "User has already completed onboarding"),
            @ApiResponse(responseCode = "422", description = "Invalid onboarding request")
    })
    public ResponseEntity<User> complete(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody OnboardingRequest request
    ) {
        User user = completeOnboardingUseCase.complete(jwt.getSubject(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
}
