package com.b2bvista.backend.application.port.out;

import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Marketplace repository port — public marketplace queries without tenant isolation.
 * All products returned must be: is_deleted = false, publication_status = PUBLISHED, is_active = true.
 * ADR-002: No tenant filtering on marketplace products.
 */
public interface MarketplaceRepositoryPort {

    /**
     * Get paginated published products. 16 products per page by default.
     * Filters: is_deleted = false, publication_status = PUBLISHED, is_active = true
     */
    Page<Product> findPublishedProducts(Pageable pageable);

    /**
     * Get paginated published products for one supplier.
     * Filters: is_deleted = false, publication_status = PUBLISHED, is_active = true, organizationId = supplierId.
     */
    Page<Product> findPublishedProducts(Pageable pageable, UUID supplierId);

    /**
     * Get published products updated/published within last 7 days, sorted by updated_at DESC, max 8.
     */
    List<Product> findProductsOfWeek();

    /**
     * Get suppliers (organizations) with the most published products, max 6.
     * Returns a list of supplier UUIDs ordered by product count DESC.
     */
    List<UUID> findPopularSupplierIds(int limit);

    /**
     * Get published product by ID (detailed view).
     * Returns empty if product is deleted, draft, or inactive.
     */
    Optional<Product> findPublishedProductById(UUID id);

    /**
     * Get localizations for a published product.
     */
    List<ProductLocalization> findLocalizationsByProductId(UUID productId);

    /**
     * Get categories for a published product.
     */
    List<UUID> findCategoryIdsByProductId(UUID productId);
}
