package com.b2bvista.backend.application.catalogue.marketplace;

import com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort;
import com.b2bvista.backend.application.port.out.OrganizationRepositoryPort;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceApiMapper;
import com.b2bvista.backend.catalogue.api.marketplace.MarketplaceProductResponse;
import com.b2bvista.backend.domain.model.Organization;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class GetMarketplaceProductDetailUseCase {
    private final MarketplaceRepositoryPort marketplaceRepositoryPort;
    private final OrganizationRepositoryPort organizationRepositoryPort;
    private final MarketplaceApiMapper mapper;

    public GetMarketplaceProductDetailUseCase(
            MarketplaceRepositoryPort marketplaceRepositoryPort,
            OrganizationRepositoryPort organizationRepositoryPort,
            MarketplaceApiMapper mapper
    ) {
        this.marketplaceRepositoryPort = marketplaceRepositoryPort;
        this.organizationRepositoryPort = organizationRepositoryPort;
        this.mapper = mapper;
    }

    public MarketplaceProductResponse execute(UUID productId, PreferredLocale preferredLocale) {
        Product product = marketplaceRepositoryPort.findPublishedProductById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        String supplierName = organizationRepositoryPort.findById(product.organizationId())
                .map(Organization::name).orElse(null);

        return mapper.toProductResponse(product, supplierName,
                marketplaceRepositoryPort.findLocalizationsByProductId(productId),
                marketplaceRepositoryPort.findCategoryIdsByProductId(productId),
                preferredLocale);
    }
}
