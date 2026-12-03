package com.b2bvista.backend.infrastructure.persistence.commerce;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CartRepository extends JpaRepository<CartEntity, UUID> {

    @EntityGraph(attributePaths = "items")
    Optional<CartEntity> findByOrganizationIdAndOwnerUserId(UUID organizationId, UUID ownerUserId);

    @Modifying
    @Query(value = """
            INSERT INTO carts (organization_id, owner_user_id)
            VALUES (:organizationId, :ownerUserId)
            ON CONFLICT (organization_id, owner_user_id) DO NOTHING
            """, nativeQuery = true)
    void createIfAbsent(UUID organizationId, UUID ownerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT cart FROM CartEntity cart
            WHERE cart.organizationId = :organizationId AND cart.ownerUserId = :ownerUserId
            """)
    Optional<CartEntity> findForUpdate(UUID organizationId, UUID ownerUserId);
}
