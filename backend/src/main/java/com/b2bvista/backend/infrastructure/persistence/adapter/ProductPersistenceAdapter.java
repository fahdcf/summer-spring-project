package com.b2bvista.backend.infrastructure.persistence.adapter;

import com.b2bvista.backend.application.port.out.ProductRepositoryPort;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.persistence.entity.CategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductCategoryEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.ProductLocalizationEntity;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductLocalizationMapper;
import com.b2bvista.backend.infrastructure.persistence.mapper.ProductMapper;
import com.b2bvista.backend.infrastructure.persistence.repository.CategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductCategoryRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductLocalizationRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.ProductRepository;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@Transactional
public class ProductPersistenceAdapter implements ProductRepositoryPort {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final OrganizationJpaRepository organizationRepository;
    private final ProductLocalizationRepository productLocalizationRepository;
    private final ProductLocalizationMapper productLocalizationMapper;
    private final ProductCategoryRepository productCategoryRepository;
    private final CategoryRepository categoryRepository;

    public ProductPersistenceAdapter(ProductRepository productRepository,
                                     ProductMapper productMapper,
                                     OrganizationJpaRepository organizationRepository,
                                     ProductLocalizationRepository productLocalizationRepository,
                                     ProductLocalizationMapper productLocalizationMapper,
                                     ProductCategoryRepository productCategoryRepository,
                                     CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.organizationRepository = organizationRepository;
        this.productLocalizationRepository = productLocalizationRepository;
        this.productLocalizationMapper = productLocalizationMapper;
        this.productCategoryRepository = productCategoryRepository;
        this.categoryRepository = categoryRepository;
    }

    // =========================================================================
    // Product operations — tenant-filtered
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(UUID id) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return Optional.empty();
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            return productRepository.findById(id).map(productMapper::toDomain);
        }
        return productRepository.findByIdAndOrganizationId(id, tenant.organizationId())
                .map(productMapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> findByOrganizationId(UUID organizationId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return List.of();
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            return productRepository.findByOrganizationId(organizationId)
                    .stream()
                    .map(productMapper::toDomain)
                    .toList();
        }
        if (!tenant.organizationId().equals(organizationId)) {
            return List.of();
        }
        return productRepository.findByOrganizationId(organizationId)
                .stream()
                .map(productMapper::toDomain)
                .toList();
    }

    @Override
    public Product save(Product product) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new IllegalStateException("No tenant context available");
        }

        UUID resolvedOrgId;
        if (tenant.role() == UserRole.SUPERADMIN) {
            resolvedOrgId = product.organizationId();
        } else {
            resolvedOrgId = tenant.organizationId();

            if (product.id() != null) {
                boolean owned = productRepository
                        .findByIdAndOrganizationId(product.id(), resolvedOrgId)
                        .isPresent();
                if (!owned) {
                    throw new IllegalStateException("Product not found or access denied: " + product.id());
                }
            }
        }

        OrganizationJpaEntity organization = organizationRepository
                .findById(resolvedOrgId)
                .orElseThrow(() -> new IllegalStateException(
                        "Organization not found: " + resolvedOrgId));

        ProductEntity entity = productMapper.toEntity(product, organization);
        entity.setOrganization(organization);
        ProductEntity saved = productRepository.save(entity);
        return productMapper.toDomain(saved);
    }

    @Override
    public void updateImageUrl(UUID productId, String imageUrl) {
        ProductEntity product = resolveProductEntityForWrite(productId);
        product.setImageUrl(imageUrl);
        productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlug(String slug) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return false;
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            return productRepository.findBySlug(slug).isPresent();
        }
        return productRepository.existsBySlugAndOrganizationId(slug, tenant.organizationId());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySlugAndIdNot(String slug, UUID productId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return false;
        }

        return productRepository.findBySlug(slug)
                .filter(product -> !product.getId().equals(productId))
                .filter(product -> tenant.role() == UserRole.SUPERADMIN
                        || product.getOrganization().getId().equals(tenant.organizationId()))
                .isPresent();
    }

    @Override
    public void deleteById(UUID id) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return;
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            productRepository.findById(id).ifPresent(productRepository::delete);
            return;
        }
        productRepository.findByIdAndOrganizationId(id, tenant.organizationId())
                .ifPresent(productRepository::delete);
    }

    @Override
    public boolean softDeleteById(UUID id) {
        TenantData tenant = TenantContext.getTenantData();
        return tenant != null
                && productRepository.softDeleteByIdAndOrganizationId(id, tenant.organizationId()) == 1;
    }

    @Override
    public boolean activateById(UUID id) {
        TenantData tenant = TenantContext.getTenantData();
        return tenant != null
                && productRepository.activateByIdAndOrganizationId(id, tenant.organizationId()) == 1;
    }

    @Override
    public boolean deactivateById(UUID id) {
        TenantData tenant = TenantContext.getTenantData();
        return tenant != null
                && productRepository.deactivateByIdAndOrganizationId(id, tenant.organizationId()) == 1;
    }

    // =========================================================================
    // ProductLocalization operations — isolated through parent Product
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<ProductLocalization> findLocalizationsByProductId(UUID productId) {
        if (!isProductAccessible(productId)) {
            return List.of();
        }
        return productLocalizationRepository.findByProductId(productId)
                .stream()
                .map(productLocalizationMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> findCategoryIdsByProductId(UUID productId) {
        if (!isProductAccessible(productId)) {
            return List.of();
        }
        return productCategoryRepository.findByProductId(productId)
                .stream()
                .map(pc -> pc.getCategory().getId())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductLocalization> findLocalizationByProductIdAndLanguage(
            UUID productId, String language) {
        if (!isProductAccessible(productId)) {
            return Optional.empty();
        }
        return productLocalizationRepository.findByProductIdAndLanguage(productId, language)
                .map(productLocalizationMapper::toDomain);
    }

    @Override
    public ProductLocalization saveLocalization(ProductLocalization localization) {
        UUID productId = localization.productId();
        ProductEntity productEntity = resolveProductEntityForWrite(productId);

        ProductLocalizationEntity entity = productLocalizationMapper.toEntity(localization, productEntity);
        productLocalizationRepository.findByProductIdAndLanguage(productId, localization.language())
                .ifPresent(existing -> {
                    entity.setId(existing.getId());
                    entity.setCreatedAt(existing.getCreatedAt());
                });
        if (localization.id() != null) {
            entity.setId(localization.id());
        }
        ProductLocalizationEntity saved = productLocalizationRepository.save(entity);
        return productLocalizationMapper.toDomain(saved);
    }

    @Override
    public void deleteLocalization(UUID localizationId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return;
        }
        productLocalizationRepository.findById(localizationId).ifPresent(loc -> {
            UUID productOrgId = loc.getProduct().getOrganization().getId();
            if (tenant.role() == UserRole.SUPERADMIN || tenant.organizationId().equals(productOrgId)) {
                productLocalizationRepository.delete(loc);
            }
        });
    }

    // =========================================================================
    // ProductCategory operations — isolated through parent Product
    // =========================================================================

    @Override
    public void addCategoryToProduct(UUID productId, UUID categoryId) {
        ProductEntity productEntity = resolveProductEntityForWrite(productId);

        CategoryEntity categoryEntity = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalStateException("Category not found: " + categoryId));

        boolean exists = productCategoryRepository
                .findByProductIdAndCategoryId(productId, categoryId)
                .isPresent();
        if (!exists) {
            ProductCategoryEntity entity = new ProductCategoryEntity();
            entity.setProduct(productEntity);
            entity.setCategory(categoryEntity);
            productCategoryRepository.save(entity);
        }
    }

    @Override
    public void removeCategoryFromProduct(UUID productId, UUID categoryId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return;
        }

        productCategoryRepository.findByProductIdAndCategoryId(productId, categoryId)
                .ifPresent(pc -> {
                    UUID productOrgId = pc.getProduct().getOrganization().getId();
                    if (tenant.role() == UserRole.SUPERADMIN
                            || tenant.organizationId().equals(productOrgId)) {
                        productCategoryRepository.delete(pc);
                    }
                });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean productCategoryExists(UUID productId, UUID categoryId) {
        if (!isProductAccessible(productId)) {
            return false;
        }
        return productCategoryRepository.findByProductIdAndCategoryId(productId, categoryId).isPresent();
    }

    // =========================================================================
    // Internal helpers
    // =========================================================================

    private boolean isProductAccessible(UUID productId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            return false;
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            return productRepository.findById(productId).isPresent();
        }
        return productRepository.findByIdAndOrganizationId(productId, tenant.organizationId()).isPresent();
    }

    private ProductEntity resolveProductEntityForWrite(UUID productId) {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new IllegalStateException("No tenant context available");
        }
        if (tenant.role() == UserRole.SUPERADMIN) {
            return productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalStateException("Product not found: " + productId));
        }
        return productRepository.findByIdAndOrganizationId(productId, tenant.organizationId())
                .orElseThrow(() -> new IllegalStateException(
                        "Product not found or access denied: " + productId));
    }
}
