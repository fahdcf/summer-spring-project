package com.b2bvista.backend.establishment.api;

import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.establishment.application.EstablishmentOrganizationService;
import com.b2bvista.backend.infrastructure.security.RequireOrganizationType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/establishment/organization")
@RequireOrganizationType(OrganizationType.ESTABLISHMENT)
@Tag(name = "Establishment Organization")
public class EstablishmentOrganizationController {

    private final EstablishmentOrganizationService service;

    public EstablishmentOrganizationController(EstablishmentOrganizationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Get the current establishment organization and delivery address")
    public OrganizationResponse getOrganization() {
        return service.getOrganization();
    }

    @PatchMapping("/address")
    @Operation(summary = "Update the establishment delivery address")
    public OrganizationResponse updateAddress(@Valid @RequestBody UpdateAddressRequest request) {
        return service.updateAddress(request);
    }
}
