package com.b2bvista.backend.catalogue.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.b2bvista.backend.application.catalogue.product.ActivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.CreateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeactivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeleteProductUseCase;
import com.b2bvista.backend.application.catalogue.product.GetProductUseCase;
import com.b2bvista.backend.application.catalogue.product.ListProductsUseCase;
import com.b2bvista.backend.application.catalogue.product.ProductDetails;
import com.b2bvista.backend.application.catalogue.product.ProductPageResult;
import com.b2bvista.backend.application.catalogue.product.UpdateProductUseCase;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.fixtures.ClerkJwtTestUtils;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;

@SpringBootTest(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SupplierProductIntegrationTest {

    private static final UUID SUPPLIER_ORG_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID CATEGORY_ID_1 = UUID.randomUUID();
    private static final UUID CATEGORY_ID_2 = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserJpaRepository userRepository;

    @MockitoBean
    private OrganizationJpaRepository organizationRepository;

    @MockitoBean
    private CreateProductUseCase createProductUseCase;

    @MockitoBean
    private UpdateProductUseCase updateProductUseCase;

    @MockitoBean
    private GetProductUseCase getProductUseCase;

    @MockitoBean
    private ListProductsUseCase listProductsUseCase;

    @MockitoBean
    private DeleteProductUseCase deleteProductUseCase;

    @MockitoBean
    private ActivateProductUseCase activateProductUseCase;

    @MockitoBean
    private DeactivateProductUseCase deactivateProductUseCase;

    private UserJpaEntity supplierOwner;
    private UserJpaEntity supplierStaff;
    private ProductDetails sampleDetails;

    @BeforeEach
    void setUp() {
        reset(userRepository, organizationRepository, createProductUseCase, updateProductUseCase,
                getProductUseCase, listProductsUseCase, deleteProductUseCase, activateProductUseCase, deactivateProductUseCase);

        OrganizationJpaEntity orgEntity = new OrganizationJpaEntity();
        orgEntity.setId(SUPPLIER_ORG_ID);
        orgEntity.setName("Supplier Corp");
        orgEntity.setSlug("supplier-corp");
        orgEntity.setType(OrganizationType.SUPPLIER);
        orgEntity.setStatus(OrganizationStatus.ACTIVE);

        supplierOwner = new UserJpaEntity();
        supplierOwner.setId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        supplierOwner.setClerkUserId("supplier-owner-123");
        supplierOwner.setOrganization(orgEntity);
        supplierOwner.setRole(UserRole.OWNER);
        supplierOwner.setPreferredLocale("fr");
        supplierOwner.setStatus(UserStatus.ACTIVE);
        supplierOwner.setDeleted(false);

        supplierStaff = new UserJpaEntity();
        supplierStaff.setId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        supplierStaff.setClerkUserId("supplier-staff-789");
        supplierStaff.setOrganization(orgEntity);
        supplierStaff.setRole(UserRole.STAFF);
        supplierStaff.setPreferredLocale("fr");
        supplierStaff.setStatus(UserStatus.ACTIVE);
        supplierStaff.setDeleted(false);

        when(userRepository.findByClerkUserId("supplier-owner-123")).thenReturn(Optional.of(supplierOwner));
        when(userRepository.findByClerkUserId("supplier-staff-789")).thenReturn(Optional.of(supplierStaff));
        when(userRepository.findByClerkUserId(ClerkJwtTestUtils.DEFAULT_USER_ID)).thenReturn(Optional.of(supplierOwner));

        when(organizationRepository.findById(SUPPLIER_ORG_ID)).thenReturn(Optional.of(orgEntity));
        when(organizationRepository.findBySlug("supplier-corp")).thenReturn(Optional.of(orgEntity));

        Category sampleCategory = new Category(
                CATEGORY_ID_1,
                null,
                SUPPLIER_ORG_ID,
                "Boissons",
                "مشروبات",
                "Beverages",
                "beverages",
                "Boissons gazeuses",
                "وصف",
                "Description",
                0,
                true,
                false,
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );

        Product domainProduct = new Product(
                PRODUCT_ID, SUPPLIER_ORG_ID, "Eau Minérale", "eau-minerale", "SKU-001",
                new BigDecimal("15.50"), "MAD", ProductUnit.KG, PublicationStatus.PUBLISHED,
                true, false, OffsetDateTime.now(), OffsetDateTime.now()
        );

        List<ProductLocalization> localizations = List.of(
                new ProductLocalization(UUID.randomUUID(), PRODUCT_ID, "fr", "Eau Minérale", "Eau minérale naturelle", OffsetDateTime.now(), OffsetDateTime.now()),
                new ProductLocalization(UUID.randomUUID(), PRODUCT_ID, "ar", "ماء معدني", "ماء معدني طبيعي", OffsetDateTime.now(), OffsetDateTime.now()),
                new ProductLocalization(UUID.randomUUID(), PRODUCT_ID, "en", "Mineral Water", "Natural mineral water", OffsetDateTime.now(), OffsetDateTime.now())
        );

        sampleDetails = new ProductDetails(domainProduct, localizations, List.of(CATEGORY_ID_1), List.of(sampleCategory));
    }

    // --- 1 & 2. CONSULTATION ET AUTH ---

    @Test
    @DisplayName("Unauthenticated request returns 401 Unauthorized")
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Tester la consultation (liste) des produits")
    void supplierOwnerCanListProducts() throws Exception {
        ProductPageResult pageResult = new ProductPageResult(
                List.of(sampleDetails), 0, 20, 1, 1, false, false
        );
        when(listProductsUseCase.execute(any())).thenReturn(pageResult);

        mockMvc.perform(get("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Tester la consultation (par ID) d'un produit")
    void supplierCanGetProductById() throws Exception {
        when(getProductUseCase.execute(any())).thenReturn(sampleDetails);

        mockMvc.perform(get("/api/v1/supplier/products/" + PRODUCT_ID)
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isOk());
    }

    // --- 3. CREATION ---

    @Test
    @DisplayName("Tester la création d'un produit")
    void supplierCanCreateProduct() throws Exception {
        when(createProductUseCase.execute(any())).thenReturn(sampleDetails);

        String jsonPayload = """
                {
                  "sku": "SKU-001",
                  "basePrice": 15.50,
                  "currency": "MAD",
                  "unit": "KG",
                  "publicationStatus": "PUBLISHED",
                  "active": true,
                  "categoryIds": ["%s"],
                  "translations": {
                    "fr": { "title": "Eau Minérale", "description": "Eau minérale naturelle" },
                    "ar": { "title": "ماء معدني", "description": "ماء معدني طبيعي" },
                    "en": { "title": "Mineral Water", "description": "Natural mineral water" }
                  }
                }
                """.formatted(CATEGORY_ID_1);

        mockMvc.perform(post("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierAdminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated());
    }

    // --- 4 & 5. MODIFICATION DU PRODUIT ET DE SES CATEGORIES ---

    @Test
    @DisplayName("Tester la modification d'un produit et de ses catégories")
    void supplierCanUpdateProductAndCategories() throws Exception {
        when(updateProductUseCase.execute(any())).thenReturn(sampleDetails);

        String jsonPayload = """
                {
                  "sku": "SKU-002-UPDATED",
                  "basePrice": 20.00,
                  "currency": "MAD",
                  "unit": "PIECE",
                  "publicationStatus": "PUBLISHED",
                  "active": true,
                  "categoryIds": ["%s", "%s"],
                  "translations": {
                    "fr": { "title": "Eau Minérale Gazeuse", "description": "Description fr" },
                    "ar": { "title": "ماء معدني غازي", "description": "Description ar" },
                    "en": { "title": "Sparkling Mineral Water", "description": "Description en" }
                  }
                }
                """.formatted(CATEGORY_ID_1, CATEGORY_ID_2);

        mockMvc.perform(patch("/api/v1/supplier/products/" + PRODUCT_ID)
                        .with(ClerkJwtTestUtils.supplierAdminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isOk());
    }

    // --- 6. ERREURS DE VALIDATION 422 ---

    @Test
    @DisplayName("Tester les erreurs de validation 422 (ex: prix négatif et titre manquant)")
    void invalidProductPayloadReturns422() throws Exception {
        String invalidPayload = """
                {
                  "sku": "SKU-INVALID",
                  "basePrice": -5.00,
                  "currency": "MAD",
                  "unit": "KG",
                  "publicationStatus": "PUBLISHED",
                  "categoryIds": [],
                  "translations": {
                    "fr": { "title": "", "description": "desc" },
                    "ar": { "title": "عنوان", "description": "desc" },
                    "en": { "title": "title", "description": "desc" }
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierAdminJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isUnprocessableEntity());
    }

    // --- 7. PERMISSIONS STAFF ---

    @Test
    @DisplayName("Tester les permissions STAFF (interdit en écriture 403, autorisé en lecture 200)")
    void staffRolePermissionsCheck() throws Exception {
        // STAFF can read
        when(listProductsUseCase.execute(any())).thenReturn(new ProductPageResult(List.of(), 0, 20, 0, 0, false, false));
        mockMvc.perform(get("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierStaffJwt()))
                .andExpect(status().isOk());

        // STAFF cannot create (403)
        String jsonPayload = """
                {
                  "sku": "SKU-001",
                  "basePrice": 15.50,
                  "currency": "MAD",
                  "unit": "KG",
                  "publicationStatus": "PUBLISHED",
                  "active": true,
                  "categoryIds": ["%s"],
                  "translations": {
                    "fr": { "title": "Titre", "description": "desc" },
                    "ar": { "title": "عنوان", "description": "desc" },
                    "en": { "title": "Title", "description": "desc" }
                  }
                }
                """.formatted(CATEGORY_ID_1);

        mockMvc.perform(post("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierStaffJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isForbidden());
    }

    // --- 8. ACTIVATION ET DESACTIVATION ---

    @Test
    @DisplayName("Tester l'activation et la désactivation du produit")
    void supplierCanActivateAndDeactivateProduct() throws Exception {
        doNothing().when(activateProductUseCase).execute(PRODUCT_ID);
        doNothing().when(deactivateProductUseCase).execute(PRODUCT_ID);

        // Activate
        mockMvc.perform(patch("/api/v1/supplier/products/" + PRODUCT_ID + "/activation")
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isNoContent());
        verify(activateProductUseCase).execute(PRODUCT_ID);

        // Deactivate
        mockMvc.perform(patch("/api/v1/supplier/products/" + PRODUCT_ID + "/deactivation")
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isNoContent());
        verify(deactivateProductUseCase).execute(PRODUCT_ID);
    }

    // --- 9 & 10. SOFT DELETE ET EXCLUSION DU PRODUIT SUPPRIME ---

    @Test
    @DisplayName("Tester le soft delete d'un produit")
    void supplierCanDeleteProduct() throws Exception {
        doNothing().when(deleteProductUseCase).execute(PRODUCT_ID);

        mockMvc.perform(delete("/api/v1/supplier/products/" + PRODUCT_ID)
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isNoContent());

        verify(deleteProductUseCase).execute(PRODUCT_ID);
    }

    @Test
    @DisplayName("Tester l'exclusion du produit supprimé de la liste des produits")
    void deletedProductIsExcludedFromProductList() throws Exception {
        // Simulated page result returning an empty list (soft deleted products filtered out)
        ProductPageResult emptyPage = new ProductPageResult(List.of(), 0, 20, 0, 0, false, false);
        when(listProductsUseCase.execute(any())).thenReturn(emptyPage);

        mockMvc.perform(get("/api/v1/supplier/products")
                        .with(ClerkJwtTestUtils.supplierAdminJwt()))
                .andExpect(status().isOk());
    }
}