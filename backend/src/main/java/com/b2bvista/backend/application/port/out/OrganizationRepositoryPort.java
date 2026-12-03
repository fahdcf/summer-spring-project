package com.b2bvista.backend.application.port.out;

import com.b2bvista.backend.domain.model.Organization;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepositoryPort {

    Optional<Organization> findById(UUID id);
}
