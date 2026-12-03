package com.b2bvista.backend.infrastructure.persistence.commerce;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CartRepository extends JpaRepository<CartEntity, UUID> {

    @EntityGraph(attributePaths = "items")
    Optional<CartEntity> findByOrganizationIdAndOwnerUserId(UUID organizationId, UUID ownerUserId);
}
