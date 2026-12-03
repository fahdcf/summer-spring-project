package com.b2bvista.backend.application.port.out;

import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {

    Optional<Product> findById(UUID id);

    List<Product> findByOrganizationId(UUID organizationId);

    Product save(Product product);

    void updateImageUrl(UUID productId, String imageUrl);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID productId);

    void deleteById(UUID id);

    /**
     * Marks an accessible product as deleted and inactive. Returns false when
     * the product is missing, belongs to another tenant, or is already deleted.
     */
    boolean softDeleteById(UUID id);

    /**
     * Restores an accessible soft-deleted product. Its publication status and
     * localizations remain unchanged.
     */
    boolean activateById(UUID id);

    boolean deactivateById(UUID id);

    List<ProductLocalization> findLocalizationsByProductId(UUID productId);

    List<UUID> findCategoryIdsByProductId(UUID productId);

    Optional<ProductLocalization> findLocalizationByProductIdAndLanguage(UUID productId, String language);

    ProductLocalization saveLocalization(ProductLocalization localization);

    void deleteLocalization(UUID localizationId);

    void addCategoryToProduct(UUID productId, UUID categoryId);

    void removeCategoryFromProduct(UUID productId, UUID categoryId);

    boolean productCategoryExists(UUID productId, UUID categoryId);
}
