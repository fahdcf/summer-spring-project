package com.b2bvista.backend.infrastructure.persistence.commerce;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    List<OrderEntity> findByOrderGroupIdOrderByOrderNumber(UUID orderGroupId);
    Page<OrderEntity> findByOrderGroupBuyerOrganizationId(UUID organizationId, Pageable page);
    Page<OrderEntity> findBySupplierOrganizationId(UUID organizationId, Pageable page);
    Optional<OrderEntity> findByIdAndOrderGroupBuyerOrganizationId(UUID orderId, UUID organizationId);
    Optional<OrderEntity> findByIdAndSupplierOrganizationId(UUID orderId, UUID organizationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderEntity o WHERE o.id = :orderId AND o.orderGroup.buyerOrganizationId = :organizationId")
    Optional<OrderEntity> lockForBuyer(UUID orderId, UUID organizationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderEntity o WHERE o.id = :orderId AND o.supplierOrganizationId = :organizationId")
    Optional<OrderEntity> lockForSupplier(UUID orderId, UUID organizationId);
}
