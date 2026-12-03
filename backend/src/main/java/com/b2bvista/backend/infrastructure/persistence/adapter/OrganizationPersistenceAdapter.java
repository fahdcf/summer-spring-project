package com.b2bvista.backend.infrastructure.persistence.adapter;

import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.infrastructure.persistence.mapper.OrganizationJpaMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@Transactional(readOnly = true)
public class OrganizationPersistenceAdapter implements OrganizationRepositoryPort {

    private final OrganizationJpaRepository organizationJpaRepository;
    private final OrganizationJpaMapper organizationJpaMapper;

    public OrganizationPersistenceAdapter(
            OrganizationJpaRepository organizationJpaRepository,
            OrganizationJpaMapper organizationJpaMapper
    ) {
        this.organizationJpaRepository = organizationJpaRepository;
        this.organizationJpaMapper = organizationJpaMapper;
    }

    @Override
    public Optional<Organization> findById(UUID id) {
        return organizationJpaRepository.findById(id)
                .map(organizationJpaMapper::toDomain);
    }
}
