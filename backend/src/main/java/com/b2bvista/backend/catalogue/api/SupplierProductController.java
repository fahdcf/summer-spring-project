package com.b2bvista.backend.catalogue.api;

import java.util.EnumSet;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.b2bvista.backend.application.catalogue.product.CreateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeleteProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeactivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.ActivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.GetProductUseCase;
import com.b2bvista.backend.application.catalogue.product.ListProductsUseCase;
import com.b2bvista.backend.application.catalogue.product.ProductDetails;
import com.b2bvista.backend.application.catalogue.product.ProductListQuery;
import com.b2bvista.backend.application.catalogue.product.ProductPageResult;
import com.b2bvista.backend.application.catalogue.product.UpdateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.UploadProductImageUseCase;
import com.b2bvista.backend.catalogue.api.product.CreateProductRequest;
import com.b2bvista.backend.catalogue.api.product.ProductApiMapper;
import com.b2bvista.backend.catalogue.api.product.ProductPageResponse;
import com.b2bvista.backend.catalogue.api.product.ProductResponse;
import com.b2bvista.backend.catalogue.api.product.UpdateProductRequest;
import com.b2bvista.backend.catalogue.api.product.ProductImageResponse;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.security.RequireOrganizationType;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.EnumSet;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/supplier/products")
@Tag(name = "Supplier Products", description = "Supplier product management")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Clerk session token"
)
@RequireOrganizationType(OrganizationType.SUPPLIER)
public class SupplierProductController {

    private static final Logger log = LoggerFactory.getLogger(SupplierProductController.class);
    private static final EnumSet<UserRole> WRITABLE_ROLES = EnumSet.of(UserRole.OWNER, UserRole.MANAGER);

    private final CreateProductUseCase createProductUseCase;
    private final UpdateProductUseCase updateProductUseCase;
    private final GetProductUseCase getProductUseCase;
    private final ListProductsUseCase listProductsUseCase;
    private final UploadProductImageUseCase uploadProductImageUseCase;
    private final DeleteProductUseCase deleteProductUseCase;
    private final ActivateProductUseCase activateProductUseCase;
    private final DeactivateProductUseCase deactivateProductUseCase;
    private final ProductApiMapper mapper;

    public SupplierProductController(
            CreateProductUseCase createProductUseCase,
            UpdateProductUseCase updateProductUseCase,
            GetProductUseCase getProductUseCase,
            ListProductsUseCase listProductsUseCase,
            UploadProductImageUseCase uploadProductImageUseCase,
            DeleteProductUseCase deleteProductUseCase,
            ActivateProductUseCase activateProductUseCase,
            DeactivateProductUseCase deactivateProductUseCase,
            ProductApiMapper mapper
    ) {
        this.createProductUseCase = createProductUseCase;
        this.updateProductUseCase = updateProductUseCase;
        this.getProductUseCase = getProductUseCase;
        this.listProductsUseCase = listProductsUseCase;
        this.uploadProductImageUseCase = uploadProductImageUseCase;
        this.deleteProductUseCase = deleteProductUseCase;
        this.activateProductUseCase = activateProductUseCase;
        this.deactivateProductUseCase = deactivateProductUseCase;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(
            summary = "List supplier products",
            description = "Returns the paginated products for the authenticated supplier organization.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Paginated list of products",
                    content = @Content(schema = @Schema(implementation = ProductPageResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token")
    })
    public ProductPageResponse listProducts(
            @Parameter(description = "Page number starting at 0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Sort expression, for example updatedAt,desc") @RequestParam(defaultValue = "updatedAt,desc") String sort,
            @Parameter(description = "Filter by publication status") @RequestParam(required = false) PublicationStatus publicationStatus,
            @Parameter(description = "Search by title") @RequestParam(required = false) String search
    ) {
        ProductPageResult result = listProductsUseCase.execute(
                new ProductListQuery(page, size, sort, publicationStatus, search)
        );
        return mapper.toPageResponse(result);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get a supplier product",
            description = "Returns a single product when it belongs to the authenticated supplier organization.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product found",
                    content = @Content(schema = @Schema(implementation = ProductResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "404", description = "Product not found", content = @Content)
    })
    public ProductResponse getProduct(
            @Parameter(description = "Product identifier") @PathVariable UUID id
    ) {
        return mapper.toResponse(getProductUseCase.execute(id));
    }

    @PostMapping
    @Operation(
            summary = "Create a supplier product",
            description = "Creates a new product. OWNER and MANAGER roles may write; STAFF is read-only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Product created",
                    content = @Content(schema = @Schema(implementation = ProductResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "422", description = "Validation error")
    })
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest request) {
        requireWriteRole();
        TenantData tenant = TenantContext.getTenantData();
        if (tenant != null && tenant.organizationId() != null) {
            MDC.put("organizationId", tenant.organizationId().toString());
        }

        ProductDetails created = createProductUseCase.execute(mapper.toCreateCommand(request));
        MDC.put("productId", created.product().id().toString());

        log.info("Product created successfully. productId={}, organizationId={}, sku={}",
                created.product().id(),
                created.product().organizationId(),
                created.product().sku()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(created));
    }

    @PatchMapping("/{id}")
    @Operation(
            summary = "Update a supplier product",
            description = "Updates a product. OWNER and MANAGER roles may write; STAFF is read-only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product updated",
                    content = @Content(schema = @Schema(implementation = ProductResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "404", description = "Product not found", content = @Content),
            @ApiResponse(responseCode = "422", description = "Validation error")
    })
    public ProductResponse updateProduct(
            @Parameter(description = "Product identifier") @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        requireWriteRole();
        TenantData tenant = TenantContext.getTenantData();
        if (tenant != null && tenant.organizationId() != null) {
            MDC.put("organizationId", tenant.organizationId().toString());
        }
        MDC.put("productId", id.toString());

        ProductDetails updated = updateProductUseCase.execute(mapper.toUpdateCommand(id, request));

        if (updated.product().publicationStatus() == PublicationStatus.UNPUBLISHED) {
            log.info("Product soft deleted (unpublished). productId={}, organizationId={}",
                    updated.product().id(),
                    updated.product().organizationId()
            );
        } else {
            log.info("Product updated successfully. productId={}, organizationId={}",
                    updated.product().id(),
                    updated.product().organizationId()
            );
        }

        return mapper.toResponse(updated);
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload or clear a supplier product image",
            description = "Uploads a JPG, PNG or WebP file and replaces the product image. Send no file part to clear the current image.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product image updated", content = @Content(schema = @Schema(implementation = ProductImageResponse.class))),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "404", description = "Product not found or belongs to another supplier"),
            @ApiResponse(responseCode = "422", description = "Unsupported image or invalid image size")
    })
    public ProductImageResponse uploadProductImage(
            @Parameter(description = "Product identifier") @PathVariable UUID id,
            @Parameter(description = "JPG, PNG or WebP image; omit this part to remove the image")
            @RequestPart(value = "file", required = false) MultipartFile file
    ) {
        requireWriteRole();
        var result = uploadProductImageUseCase.execute(id, file);
        return new ProductImageResponse(result.productId(), result.imageUrl());
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Soft-delete a supplier product",
            description = "Marks the product as deleted and inactive while preserving its localizations. OWNER and MANAGER roles may write.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product soft-deleted"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "404", description = "Product not found or belongs to another supplier")
    })
    public ResponseEntity<Void> deleteProduct(
            @Parameter(description = "Product identifier") @PathVariable UUID id
    ) {
        requireWriteRole();
        deleteProductUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/activation")
    @Operation(
            summary = "Reactivate a supplier product",
            description = "Restores a soft-deleted product and makes it active. The publication status and localizations are unchanged. OWNER and MANAGER roles may write.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product reactivated"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "404", description = "Product not found, belongs to another supplier, or is not deleted")
    })
    public ResponseEntity<Void> activateProduct(
            @Parameter(description = "Product identifier") @PathVariable UUID id
    ) {
        requireWriteRole();
        activateProductUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/deactivation")
    @Operation(
            summary = "Deactivate a supplier product",
            description = "Makes a product inactive without deleting it. OWNER and MANAGER roles may write.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product deactivated"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient role"),
            @ApiResponse(responseCode = "404", description = "Product not found, belongs to another supplier, or is already inactive")
    })
    public ResponseEntity<Void> deactivateProduct(
            @Parameter(description = "Product identifier") @PathVariable UUID id
    ) {
        requireWriteRole();
        deactivateProductUseCase.execute(id);
        return ResponseEntity.noContent().build();
    }

    private void requireWriteRole() {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tenant context is required");
        }
        if (!WRITABLE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "OWNER or MANAGER role required");
        }
    }
}