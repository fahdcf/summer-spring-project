package com.b2bvista.backend.infrastructure.persistence.commerce;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderGroupRepository extends JpaRepository<OrderGroupEntity, UUID> {
    Optional<OrderGroupEntity> findByBuyerOrganizationIdAndBuyerUserIdAndCheckoutKey(
            UUID organizationId, UUID userId, UUID checkoutKey
    );
}
