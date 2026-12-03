package com.b2bvista.backend.me.api;

import com.b2bvista.backend.application.user.UpdatePreferredLocaleUseCase;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Me")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Clerk session token"
)
public class MeController {

    private final UserJpaRepository userRepository;
    private final UpdatePreferredLocaleUseCase updatePreferredLocaleUseCase;

    public MeController(
            UserJpaRepository userRepository,
            UpdatePreferredLocaleUseCase updatePreferredLocaleUseCase
    ) {
        this.userRepository = userRepository;
        this.updatePreferredLocaleUseCase = updatePreferredLocaleUseCase;
    }

    @GetMapping
    @Operation(
            summary = "Get current authenticated user profile",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current user profile"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "409", description = "Onboarding required")
    })
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        var userEntity = userRepository.findByClerkUserId(jwt.getSubject())
                .orElse(null);

        if (userEntity == null || userEntity.getOrganization() == null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new MeErrorResponse(
                    "ONBOARDING_REQUIRED",
                    "Onboarding required"
            ));
        }

        return ResponseEntity.ok(new MeResponse(
                userEntity.getRole().name(),
                userEntity.getOrganization().getId(),
                userEntity.getOrganization().getType().name(),
                userEntity.getOrganization().getName(),
                userEntity.getPreferredLocale()
        ));
    }

    @PatchMapping("/locale")
    @Operation(
            summary = "Update the current user's preferred locale",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Locale updated"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "409", description = "Onboarding required"),
            @ApiResponse(responseCode = "422", description = "Locale must be fr, ar or en")
    })
    public ResponseEntity<LocaleResponse> updateLocale(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateLocaleRequest request
    ) {
        var user = updatePreferredLocaleUseCase.update(jwt.getSubject(), request.locale());
        return ResponseEntity.ok(new LocaleResponse(user.getPreferredLocale()));
    }

    public record MeResponse(
            String role,
            UUID organizationId,
            String organizationType,
            String organizationName,
            String preferredLocale
    ) {
    }

    public record LocaleResponse(String preferredLocale) {
    }

    public record MeErrorResponse(
            String code,
            String message
    ) {
    }
}
