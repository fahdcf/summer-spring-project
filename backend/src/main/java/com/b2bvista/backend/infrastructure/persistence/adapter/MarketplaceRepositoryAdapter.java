package com.b2bvista.backend.infrastructure.persistence.adapter;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductLocalizationMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductCategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Marketplace repository adapter — public marketplace queries without tenant isolation.
 * All queries return only published, active, non-deleted products.
 * ADR-002: No tenant filtering on marketplace products.
 */
@Component
@Transactional(readOnly = true)
public class MarketplaceRepositoryAdapter implements MarketplaceRepositoryPort {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ProductLocalizationRepository productLocalizationRepository;
    private final ProductLocalizationMapper productLocalizationMapper;
    private final ProductCategoryRepository productCategoryRepository;

    public MarketplaceRepositoryAdapter(
            ProductRepository productRepository,
            ProductMapper productMapper,
            ProductLocalizationRepository productLocalizationRepository,
            ProductLocalizationMapper productLocalizationMapper,
            ProductCategoryRepository productCategoryRepository
    ) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.productLocalizationRepository = productLocalizationRepository;
        this.productLocalizationMapper = productLocalizationMapper;
        this.productCategoryRepository = productCategoryRepository;
    }

    @Override
    public Page<Product> findPublishedProducts(Pageable pageable) {
        Page<ProductEntity> page = productRepository.findPublishedProducts(pageable);
        List<Product> content = page.getContent()
                .stream()
                .map(productMapper::toDomain)
                .collect(Collectors.toList());
        return new PageImpl<>(content, pageable, page.getTotalElements());
    }

    @Override
    public Page<Product> findPublishedProducts(Pageable pageable, UUID supplierId) {
        Page<ProductEntity> page = productRepository.findPublishedProductsByOrganizationId(supplierId, pageable);
        List<Product> content = page.getContent()
                .stream()
                .map(productMapper::toDomain)
                .collect(Collectors.toList());
        return new PageImpl<>(content, pageable, page.getTotalElements());
    }

    @Override
    public List<Product> findProductsOfWeek() {
        OffsetDateTime sevenDaysAgo = OffsetDateTime.now().minusDays(7);
        return productRepository.findProductsOfWeek(sevenDaysAgo)
                .stream()
                .limit(8)
                .map(productMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<UUID> findPopularSupplierIds(int limit) {
        List<Object[]> results = productRepository.findPopularSupplierIdsWithCounts(limit);
        return results.stream()
                .map(row -> (UUID) row[0])
                .collect(Collectors.toList());
    }

    @Override
    public Optional<Product> findPublishedProductById(UUID id) {
        return productRepository.findPublishedProductById(id)
                .map(productMapper::toDomain);
    }

    @Override
    public List<ProductLocalization> findLocalizationsByProductId(UUID productId) {
        return productLocalizationRepository.findByProductId(productId)
                .stream()
                .map(productLocalizationMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<UUID> findCategoryIdsByProductId(UUID productId) {
        return productCategoryRepository.findByProductId(productId)
                .stream()
                .map(pc -> pc.getCategory().getId())
                .collect(Collectors.toList());
    }
}
