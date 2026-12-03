package com.b2bvista.backend.catalogue.api.marketplace;

import com.b2bvista.backend.application.catalogue.marketplace.GetMarketplaceProductDetailUseCase;
import com.b2bvista.backend.application.catalogue.marketplace.GetMarketplaceProductsOfWeekUseCase;
import com.b2bvista.backend.application.catalogue.marketplace.GetPopularSuppliersUseCase;
import com.b2bvista.backend.application.catalogue.marketplace.ListMarketplaceProductsUseCase;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Marketplace public API endpoints — no authentication required.
 * ADR-002: No tenant filtering. Returns all published products from all suppliers.
 *
 * GET /api/v1/marketplace/products — paginated list (16 per page)
 * GET /api/v1/marketplace/products-of-week — dedicated section (max 8)
 * GET /api/v1/marketplace/popular-suppliers — dedicated section (max 6)
 * GET /api/v1/marketplace/products/{id} — detailed product
 */
@RestController
@RequestMapping("/api/v1/marketplace")
@Tag(name = "Marketplace", description = "Public marketplace API for products, weekly picks, and suppliers")
public class MarketplaceController {

    private static final Logger log = LoggerFactory.getLogger(MarketplaceController.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final ListMarketplaceProductsUseCase listMarketplaceProductsUseCase;
    private final GetMarketplaceProductsOfWeekUseCase getMarketplaceProductsOfWeekUseCase;
    private final GetPopularSuppliersUseCase getPopularSuppliersUseCase;
    private final GetMarketplaceProductDetailUseCase getMarketplaceProductDetailUseCase;

    public MarketplaceController(
            ListMarketplaceProductsUseCase listMarketplaceProductsUseCase,
            GetMarketplaceProductsOfWeekUseCase getMarketplaceProductsOfWeekUseCase,
            GetPopularSuppliersUseCase getPopularSuppliersUseCase,
            GetMarketplaceProductDetailUseCase getMarketplaceProductDetailUseCase
    ) {
        this.listMarketplaceProductsUseCase = listMarketplaceProductsUseCase;
        this.getMarketplaceProductsOfWeekUseCase = getMarketplaceProductsOfWeekUseCase;
        this.getPopularSuppliersUseCase = getPopularSuppliersUseCase;
        this.getMarketplaceProductDetailUseCase = getMarketplaceProductDetailUseCase;
    }

    @GetMapping("/products")
    @Operation(
            summary = "List marketplace products",
            description = "Returns a paginated list of published products from all suppliers. 16 per page by default. No authentication required."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated list of marketplace products",
                    content = @Content(schema = @Schema(implementation = MarketplaceProductsPageResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    })
    public MarketplaceProductsPageResponse listProducts(
            @Parameter(description = "Page number (0-indexed)")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (default 16, max 100)")
            @RequestParam(defaultValue = "16") @Min(1) @Max(MAX_PAGE_SIZE) int size,
            @Parameter(description = "Optional supplier filter")
            @RequestParam(required = false) UUID supplierId,
            @Parameter(description = "Requested locale (fr, ar, en)")
            @RequestParam(required = false) String locale
    ) {
        if (size > MAX_PAGE_SIZE) {
            size = MAX_PAGE_SIZE;
        }
        PreferredLocale preferredLocale = resolvePreferredLocale(locale);
        return listMarketplaceProductsUseCase.execute(page, size, preferredLocale, supplierId);
    }

    @GetMapping("/products-of-week")
    @Operation(
            summary = "Get products of the week",
            description = "Returns up to 8 published products from the last 7 days, sorted by most recently updated first. No authentication required."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "List of products updated in the last week",
                    content = @Content(schema = @Schema(implementation = MarketplaceProductsOfWeekResponse.class))
            )
    })
    public MarketplaceProductsOfWeekResponse getProductsOfWeek(
            @Parameter(description = "Requested locale (fr, ar, en)")
            @RequestParam(required = false) String locale
    ) {
        PreferredLocale preferredLocale = resolvePreferredLocale(locale);
        return getMarketplaceProductsOfWeekUseCase.execute(preferredLocale);
    }

    @GetMapping("/popular-suppliers")
    @Operation(
            summary = "Get popular suppliers",
            description = "Returns up to 6 suppliers with the most published products. No authentication required."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "List of popular suppliers",
                    content = @Content(schema = @Schema(implementation = MarketplacePopularSuppliersResponse.class))
            )
    })
    public MarketplacePopularSuppliersResponse getPopularSuppliers() {
        return getPopularSuppliersUseCase.execute();
    }

    @GetMapping("/products/{id}")
    @Operation(
            summary = "Get marketplace product details",
            description = "Returns a single published product with all details. No authentication required."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product details",
                    content = @Content(schema = @Schema(implementation = MarketplaceProductResponse.class))
            ),
            @ApiResponse(responseCode = "404", description = "Product not found", content = @Content)
    })
    public MarketplaceProductResponse getProduct(
            @Parameter(description = "Product ID") @PathVariable UUID id,
            @Parameter(description = "Requested locale (fr, ar, en)")
            @RequestParam(required = false) String locale
    ) {
        PreferredLocale preferredLocale = resolvePreferredLocale(locale);
        return getMarketplaceProductDetailUseCase.execute(id, preferredLocale);
    }

    private PreferredLocale resolvePreferredLocale(String locale) {
        if (locale != null && !locale.isBlank()) {
            try {
                return PreferredLocale.fromCode(locale);
            }
            catch (IllegalArgumentException ignored) {
                log.debug("Ignoring unsupported locale parameter: {}", locale);
            }
        }

        TenantData tenant = TenantContext.getTenantData();
        if (tenant != null) {
            return tenant.preferredLocaleOrDefault();
        }
        return PreferredLocale.FR;  // Default fallback
    }
}
