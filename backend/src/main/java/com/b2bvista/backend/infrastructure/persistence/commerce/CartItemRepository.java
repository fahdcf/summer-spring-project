package com.b2bvista.backend.infrastructure.persistence.commerce;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CartItemRepository extends JpaRepository<CartItemEntity, UUID> {

    Optional<CartItemEntity> findByCartIdAndProductId(UUID cartId, UUID productId);

    @Query("""
            SELECT item
            FROM CartItemEntity item
            JOIN FETCH item.cart cart
            WHERE item.id = :itemId
              AND cart.organizationId = :organizationId
              AND cart.ownerUserId = :ownerUserId
            """)
    Optional<CartItemEntity> findOwnedItem(
            @Param("itemId") UUID itemId,
            @Param("organizationId") UUID organizationId,
            @Param("ownerUserId") UUID ownerUserId
    );
}
