package com.b2bvista.backend.onboarding.api;

import com.b2bvista.backend.infrastructure.cloudinary.CloudinaryImageUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/onboarding/images")
@Tag(name = "Onboarding")
public class OnboardingImageUploadController {

    private final CloudinaryImageUploadService imageUploadService;

    public OnboardingImageUploadController(CloudinaryImageUploadService imageUploadService) {
        this.imageUploadService = imageUploadService;
    }

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Upload an onboarding image", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<UploadedImageResponse> upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file
    ) {
        String secureUrl = imageUploadService.upload(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(new UploadedImageResponse(secureUrl));
    }

    public record UploadedImageResponse(String secureUrl) {
    }
}
