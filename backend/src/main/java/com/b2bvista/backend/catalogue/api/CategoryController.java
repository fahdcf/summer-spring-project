package com.b2bvista.backend.catalogue.api;

import com.b2bvista.backend.application.catalogue.CreateCategoryUseCase;
import com.b2bvista.backend.application.catalogue.DeleteCategoryUseCase;
import com.b2bvista.backend.application.catalogue.ListCategoriesUseCase;
import com.b2bvista.backend.application.catalogue.UpdateCategoryUseCase;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.infrastructure.security.TenantContext;
import com.b2bvista.backend.infrastructure.security.TenantData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Catalogue Category management")
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Clerk session token"
)
public class CategoryController {

    private final ListCategoriesUseCase listCategoriesUseCase;
    private final CreateCategoryUseCase createCategoryUseCase;
    private final UpdateCategoryUseCase updateCategoryUseCase;
    private final DeleteCategoryUseCase deleteCategoryUseCase;
    private final CategoryApiMapper mapper;

    public CategoryController(
            ListCategoriesUseCase listCategoriesUseCase,
            CreateCategoryUseCase createCategoryUseCase,
            UpdateCategoryUseCase updateCategoryUseCase,
            DeleteCategoryUseCase deleteCategoryUseCase,
            CategoryApiMapper mapper
    ) {
        this.listCategoriesUseCase = listCategoriesUseCase;
        this.createCategoryUseCase = createCategoryUseCase;
        this.updateCategoryUseCase = updateCategoryUseCase;
        this.deleteCategoryUseCase = deleteCategoryUseCase;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(
            summary = "List all Categories",
            description = "Returns all accessible non-deleted Categories.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of Categories"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token")
    })
    public List<CategoryResponse> listCategories() {
        List<Category> categories = listCategoriesUseCase.execute();
        return mapper.toResponseList(categories);
    }

    @PostMapping
    @Operation(
            summary = "Create a Category",
            description = "Creates a new global or supplier-custom Category.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Category created"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions — SUPPLIER or SUPERADMIN required"),
            @ApiResponse(responseCode = "404", description = "Parent Category not found"),
            @ApiResponse(responseCode = "409", description = "Parent Category is deleted"),
            @ApiResponse(responseCode = "422", description = "Validation error")
    })
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        requireCategoryWritePermission();
        TenantData tenant = TenantContext.getTenantData();
        UUID organizationId = tenant != null ? tenant.organizationId() : null;

        Category category = createCategoryUseCase.execute(mapper.toCreateCommand(request, organizationId));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(category));
    }

    @PutMapping("/{categoryId}")
    @Operation(
            summary = "Update a Category",
            description = "Replaces all editable fields of an existing Category.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category updated"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Category or parent Category not found"),
            @ApiResponse(responseCode = "409", description = "Hierarchy cycle, self-parenting, or deleted parent"),
            @ApiResponse(responseCode = "422", description = "Validation error")
    })
    public CategoryResponse updateCategory(
            @Parameter(description = "Category identifier") @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        requireCategoryWritePermission();
        Category category = updateCategoryUseCase.execute(mapper.toUpdateCommand(categoryId, request));
        return mapper.toResponse(category);
    }

    @DeleteMapping("/{categoryId}")
    @Operation(
            summary = "Soft-delete a Category",
            description = "Logically deletes a Category.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Category soft-deleted"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid Clerk token"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Category not found"),
            @ApiResponse(responseCode = "409", description = "Active Products or non-deleted children block deletion")
    })
    public ResponseEntity<Void> deleteCategory(
            @Parameter(description = "Category identifier") @PathVariable UUID categoryId
    ) {
        requireCategoryWritePermission();
        deleteCategoryUseCase.execute(categoryId);
        return ResponseEntity.noContent().build();
    }

    private void requireCategoryWritePermission() {
        TenantData tenant = TenantContext.getTenantData();
        if (tenant == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        
        boolean isSuperAdmin = tenant.role() == UserRole.SUPERADMIN;
        boolean isSupplier = tenant.organizationType() == OrganizationType.SUPPLIER;

        if (!isSuperAdmin && !isSupplier) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Supplier or SuperAdmin permissions required");
        }
    }
}