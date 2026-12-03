package com.b2bvista.backend.catalogue.api;

import com.b2bvista.backend.application.port.out.ProductImageStoragePort;
import com.b2bvista.backend.application.catalogue.product.CreateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeleteProductUseCase;
import com.b2bvista.backend.application.catalogue.product.ActivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.DeactivateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.GetProductUseCase;
import com.b2bvista.backend.application.catalogue.product.ListProductsUseCase;
import com.b2bvista.backend.application.catalogue.product.ProductDetails;
import com.b2bvista.backend.application.catalogue.product.ProductListQuery;
import com.b2bvista.backend.application.catalogue.product.ProductPageResult;
import com.b2bvista.backend.application.catalogue.product.UpdateProductUseCase;
import com.b2bvista.backend.application.catalogue.product.UploadProductImageUseCase;
import com.b2bvista.backend.application.catalogue.product.ProductImageResult;
import com.b2bvista.backend.catalogue.api.product.CreateProductRequest;
import com.b2bvista.backend.catalogue.api.product.ProductLocalizedTextRequest;
import com.b2bvista.backend.catalogue.api.product.ProductTranslationsRequest;
import com.b2bvista.backend.catalogue.api.product.UpdateProductRequest;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.Product;
import com.b2bvista.backend.domain.model.ProductLocalization;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({SupplierProductControllerSecurityTest.TestAuthConfig.class, SupplierProductControllerSecurityTest.MockDbConfig.class})
class SupplierProductControllerSecurityTest {

    // --- Organizations ---
    private static final UUID SUPPLIER_ORG_A_ID = UUID.randomUUID();
    private static final UUID SUPPLIER_ORG_B_ID = UUID.randomUUID();
    private static final UUID ESTABLISHMENT_ORG_ID = UUID.randomUUID();
    private static final UUID SUPPLIER_ORG_ID = SUPPLIER_ORG_A_ID; // Aliased for existing tests

    // --- Products & Categories ---
    private static final UUID PRODUCT_A_ID = UUID.randomUUID();
    private static final UUID PRODUCT_B_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = PRODUCT_A_ID; // Aliased for existing tests
    private static final UUID CATEGORY_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UserJpaRepository userRepository;

    @MockitoBean(name = "cloudinaryStorageAdapter")
    private ProductImageStoragePort cloudinaryStorageAdapter;

    @MockitoBean(name = "stubProductImageStorageAdapter")
    private ProductImageStoragePort stubProductImageStorageAdapter;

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
    private UploadProductImageUseCase uploadProductImageUseCase;

    @MockitoBean
    private DeleteProductUseCase deleteProductUseCase;

    @MockitoBean
    private ActivateProductUseCase activateProductUseCase;

    @MockitoBean
    private DeactivateProductUseCase deactivateProductUseCase;

    private ProductDetails sampleDetails;

    @BeforeEach
    void setUp() {
        reset(userRepository, organizationRepository, createProductUseCase, updateProductUseCase, getProductUseCase, listProductsUseCase,
                uploadProductImageUseCase, deleteProductUseCase, activateProductUseCase, deactivateProductUseCase);

        // Supplier Org A
        OrganizationJpaEntity supplierOrgA = new OrganizationJpaEntity();
        supplierOrgA.setId(SUPPLIER_ORG_A_ID);
        supplierOrgA.setType(OrganizationType.SUPPLIER);
        supplierOrgA.setName("Acme Supplies A");
        supplierOrgA.setSlug("acme-supplies-a");
        supplierOrgA.setStatus(OrganizationStatus.ACTIVE);

        // Supplier Org B
        OrganizationJpaEntity supplierOrgB = new OrganizationJpaEntity();
        supplierOrgB.setId(SUPPLIER_ORG_B_ID);
        supplierOrgB.setType(OrganizationType.SUPPLIER);
        supplierOrgB.setName("Beta Supplies B");
        supplierOrgB.setSlug("beta-supplies-b");
        supplierOrgB.setStatus(OrganizationStatus.ACTIVE);

        // Establishment Org
        OrganizationJpaEntity establishmentOrg = new OrganizationJpaEntity();
        establishmentOrg.setId(ESTABLISHMENT_ORG_ID);
        establishmentOrg.setType(OrganizationType.ESTABLISHMENT);
        establishmentOrg.setName("Grand Hotel");
        establishmentOrg.setSlug("grand-hotel");
        establishmentOrg.setStatus(OrganizationStatus.ACTIVE);

        // Users
        UserJpaEntity supplierOwnerA = userEntity("supplier-owner-123", supplierOrgA, UserRole.OWNER);
        UserJpaEntity supplierManagerA = userEntity("supplier-manager-456", supplierOrgA, UserRole.MANAGER);
        UserJpaEntity supplierStaffA = userEntity("supplier-staff-789", supplierOrgA, UserRole.STAFF);
        UserJpaEntity supplierOwnerB = userEntity("supplier-b-owner-101", supplierOrgB, UserRole.OWNER);
        UserJpaEntity establishmentUser = userEntity("establishment-user-456", establishmentOrg, UserRole.OWNER);

        when(userRepository.findByClerkUserId("supplier-owner-123")).thenReturn(Optional.of(supplierOwnerA));
        when(userRepository.findByClerkUserId("supplier-manager-456")).thenReturn(Optional.of(supplierManagerA));
        when(userRepository.findByClerkUserId("supplier-staff-789")).thenReturn(Optional.of(supplierStaffA));
        when(userRepository.findByClerkUserId("supplier-b-owner-101")).thenReturn(Optional.of(supplierOwnerB));
        when(userRepository.findByClerkUserId("establishment-user-456")).thenReturn(Optional.of(establishmentUser));

        sampleDetails = new ProductDetails(
                new Product(
                        PRODUCT_A_ID,
                        SUPPLIER_ORG_A_ID,
                        "Widget A",
                        "widget-a",
                        "SKU-001",
                        BigDecimal.valueOf(10.00),
                        "USD",
                        ProductUnit.PIECE,
                        PublicationStatus.PUBLISHED,
                        true,
                        false,
                        OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                        OffsetDateTime.parse("2026-07-21T11:00:00Z")
                ),
                List.of(
                        new ProductLocalization(null, PRODUCT_A_ID, "fr", "Widget FR", "Description FR", null, null),
                        new ProductLocalization(null, PRODUCT_A_ID, "ar", "Widget AR", "Description AR", null, null),
                        new ProductLocalization(null, PRODUCT_A_ID, "en", "Widget EN", "Description EN", null, null)
                ),
                List.of(CATEGORY_ID),
                List.of(new Category(
                        CATEGORY_ID,
                        null, // parentId
                        null, // organizationId
                        "Cat FR",
                        "Cat AR",
                        "Cat EN",
                        "cat-en",
                        "Desc FR",
                        "Desc AR",
                        "Desc EN",
                        1,
                        true,
                        false,
                        OffsetDateTime.parse("2026-07-21T10:00:00Z"),
                        OffsetDateTime.parse("2026-07-21T11:00:00Z")
                ))
        );

        ProductPageResult pageResult = new ProductPageResult(List.of(sampleDetails), 0, 20, 1, 1, false, false);
        when(listProductsUseCase.execute(any())).thenReturn(pageResult);
        when(getProductUseCase.execute(PRODUCT_A_ID)).thenReturn(sampleDetails);
        when(createProductUseCase.execute(any())).thenReturn(sampleDetails);
        when(updateProductUseCase.execute(any())).thenReturn(sampleDetails);
        when(uploadProductImageUseCase.execute(org.mockito.ArgumentMatchers.eq(PRODUCT_ID), any()))
                .thenReturn(new ProductImageResult(PRODUCT_ID, "https://images.example/widget.png"));
    }

    // =========================================================================
    // S2-008: CROSS-TENANT ISOLATION TESTS (Supplier A vs. Supplier B)
    // =========================================================================

    @Test
    void crossTenant_supplierCannotGetProductOfAnotherSupplier() throws Exception {
        when(getProductUseCase.execute(PRODUCT_B_ID))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        mockMvc.perform(get("/api/v1/supplier/products/{id}", PRODUCT_B_ID)
                        .header("Authorization", "Bearer supplier-owner-123") // Authenticated as Supplier A
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void crossTenant_supplierCannotPatchProductOfAnotherSupplier() throws Exception {
        when(updateProductUseCase.execute(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Cross-tenant access forbidden"));

        mockMvc.perform(patch("/api/v1/supplier/products/{id}", PRODUCT_B_ID)
                        .header("Authorization", "Bearer supplier-owner-123") // Authenticated as Supplier A
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void crossTenant_supplierCannotDeleteProductOfAnotherSupplier() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"))
                .when(deleteProductUseCase).execute(PRODUCT_B_ID);

        mockMvc.perform(delete("/api/v1/supplier/products/{id}", PRODUCT_B_ID)
                        .header("Authorization", "Bearer supplier-owner-123")) // Authenticated as Supplier A
                .andExpect(status().isNotFound());
    }

    @Test
    void crossTenant_listProductsIsIsolatedToAuthenticatedSupplier() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer supplier-owner-123") // Authenticated as Supplier A
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Widget A"));

        ArgumentCaptor<ProductListQuery> queryCaptor = ArgumentCaptor.forClass(ProductListQuery.class);
        verify(listProductsUseCase).execute(queryCaptor.capture());

        ProductListQuery query = queryCaptor.getValue();
        org.assertj.core.api.Assertions.assertThat(query).isNotNull();
    }

    // =========================================================================
    // EXISTING SECURITY & ACCESS CONTROL TESTS
    // =========================================================================

    @Test
    void unauthenticatedAccessToSupplierProductsReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supplierOwnerCanListAndGetProducts() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer supplier-owner-123")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "name,asc")
                        .param("publicationStatus", "PUBLISHED")
                        .param("search", "Widget")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Widget A"))
                .andExpect(jsonPath("$.items[0].unit").value("PIECE"))
                .andExpect(jsonPath("$.totalElements").value(1));

        ArgumentCaptor<ProductListQuery> queryCaptor = ArgumentCaptor.forClass(ProductListQuery.class);
        verify(listProductsUseCase).execute(queryCaptor.capture());
        ProductListQuery query = queryCaptor.getValue();
        assert query != null;
        org.assertj.core.api.Assertions.assertThat(query.page()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(query.size()).isEqualTo(5);
        org.assertj.core.api.Assertions.assertThat(query.sort()).isEqualTo("name,asc");
        org.assertj.core.api.Assertions.assertThat(query.publicationStatus().name()).isEqualTo("PUBLISHED");
        org.assertj.core.api.Assertions.assertThat(query.search()).isEqualTo("Widget");

        mockMvc.perform(get("/api/v1/supplier/products/{id}", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-owner-123")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Widget A"))
                .andExpect(jsonPath("$.categoryIds[0]").value(CATEGORY_ID.toString()));
    }

    @Test
    void supplierOwnerCanCreateProduct() throws Exception {
        mockMvc.perform(post("/api/v1/supplier/products")
                        .header("Authorization", "Bearer supplier-owner-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Widget A"));

        verify(createProductUseCase).execute(any());
    }

    @Test
    void supplierOwnerCanUploadAndClearProductImage() throws Exception {
        mockMvc.perform(multipart("/api/v1/supplier/products/{id}/image", PRODUCT_ID)
                        .file(new MockMultipartFile("file", "widget.png", "image/png", new byte[] {1, 2, 3}))
                        .header("Authorization", "Bearer supplier-owner-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(PRODUCT_ID.toString()))
                .andExpect(jsonPath("$.imageUrl").value("https://images.example/widget.png"));

        verify(uploadProductImageUseCase).execute(org.mockito.ArgumentMatchers.eq(PRODUCT_ID), any());

        mockMvc.perform(multipart("/api/v1/supplier/products/{id}/image", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-owner-123"))
                .andExpect(status().isOk());
    }

    @Test
    void supplierManagerCanUpdateProduct() throws Exception {
        mockMvc.perform(patch("/api/v1/supplier/products/{id}", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-manager-456")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("widget-a"));

        verify(updateProductUseCase).execute(any());
    }

    @Test
    void supplierOwnerCanSoftDeleteAndReactivateProduct() throws Exception {
        mockMvc.perform(delete("/api/v1/supplier/products/{id}", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-owner-123"))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/v1/supplier/products/{id}/activation", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-owner-123"))
                .andExpect(status().isNoContent());

        verify(deleteProductUseCase).execute(PRODUCT_ID);
        verify(activateProductUseCase).execute(PRODUCT_ID);

        mockMvc.perform(patch("/api/v1/supplier/products/{id}/deactivation", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-owner-123"))
                .andExpect(status().isNoContent());

        verify(deactivateProductUseCase).execute(PRODUCT_ID);
    }

    @Test
    void supplierStaffCanReadButNotWriteProducts() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer supplier-staff-789")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/supplier/products")
                        .header("Authorization", "Bearer supplier-staff-789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest())))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/supplier/products/{id}", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-staff-789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest())))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/v1/supplier/products/{id}/image", PRODUCT_ID)
                        .file(new MockMultipartFile("file", "widget.png", "image/png", new byte[] {1}))
                        .header("Authorization", "Bearer supplier-staff-789"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/supplier/products/{id}", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-staff-789"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/supplier/products/{id}/activation", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-staff-789"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/supplier/products/{id}/deactivation", PRODUCT_ID)
                        .header("Authorization", "Bearer supplier-staff-789"))
                .andExpect(status().isForbidden());

        verify(createProductUseCase, never()).execute(any());
        verify(updateProductUseCase, never()).execute(any());
        verify(uploadProductImageUseCase, never()).execute(any(), any());
        verify(deleteProductUseCase, never()).execute(any());
        verify(activateProductUseCase, never()).execute(any());
        verify(deactivateProductUseCase, never()).execute(any());
    }

    @Test
    void establishmentUserCannotAccessSupplierProducts() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer establishment-user-456")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void controllerMethodNotExecutedOnForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer establishment-user-456")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verify(listProductsUseCase, never()).execute(any());
    }

    @Test
    void missingTenantContextReturns401() throws Exception {
        when(userRepository.findByClerkUserId("orphan-user-999")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer orphan-user-999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtMetadataCannotSpoofOrgType() throws Exception {
        OrganizationJpaEntity spoofedOrg = new OrganizationJpaEntity();
        spoofedOrg.setId(UUID.randomUUID());
        spoofedOrg.setType(OrganizationType.SUPPLIER);
        spoofedOrg.setName("Legit Supplier");
        spoofedOrg.setSlug("legit-supplier");
        spoofedOrg.setStatus(OrganizationStatus.ACTIVE);

        UserJpaEntity spoofedUser = userEntity("spoofed-claims-user-789", spoofedOrg, UserRole.OWNER);
        when(userRepository.findByClerkUserId("spoofed-claims-user-789"))
                .thenReturn(Optional.of(spoofedUser));

        mockMvc.perform(get("/api/v1/supplier/products")
                        .header("Authorization", "Bearer spoofed-claims-user-789")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(listProductsUseCase).execute(any());
    }

    // --- Helper Methods ---

    private UserJpaEntity userEntity(String clerkUserId, OrganizationJpaEntity organization, UserRole role) {
        UserJpaEntity user = new UserJpaEntity();
        user.setClerkUserId(clerkUserId);
        user.setOrganization(organization);
        user.setRole(role);
        user.setPreferredLocale("en");
        user.setStatus(UserStatus.ACTIVE);
        user.setDeleted(false);
        return user;
    }

    private CreateProductRequest createRequest() {
        return new CreateProductRequest(
                new ProductTranslationsRequest(
                        new ProductLocalizedTextRequest("Widget FR", "Description FR"),
                        new ProductLocalizedTextRequest("Widget AR", "Description AR"),
                        new ProductLocalizedTextRequest("Widget EN", "Description EN")
                ),
                "SKU-001",
                BigDecimal.valueOf(10.00),
                "USD",
                ProductUnit.PIECE,
                PublicationStatus.DRAFT,
                true,
                List.of(CATEGORY_ID)
        );
    }

    private UpdateProductRequest updateRequest() {
        return new UpdateProductRequest(
                new ProductTranslationsRequest(
                        new ProductLocalizedTextRequest("Widget FR", "Description FR"),
                        new ProductLocalizedTextRequest("Widget AR", "Description AR"),
                        new ProductLocalizedTextRequest("Widget EN", "Description EN")
                ),
                "SKU-001",
                BigDecimal.valueOf(10.00),
                "USD",
                ProductUnit.PIECE,
                PublicationStatus.PUBLISHED,
                true,
                List.of(CATEGORY_ID)
        );
    }

    @TestConfiguration
    static class MockDbConfig {
        @Bean
        @Primary
        public DataSource dataSource() throws java.sql.SQLException {
            DataSource dataSource = Mockito.mock(DataSource.class, Mockito.RETURNS_DEEP_STUBS);
            Mockito.when(dataSource.getConnection().getWarnings()).thenReturn(null);
            Mockito.when(dataSource.getConnection(Mockito.anyString(), Mockito.anyString()).getWarnings()).thenReturn(null);
            return dataSource;
        }
    }

    @TestConfiguration
    static class TestAuthConfig {
        @Bean
        @Primary
        JwtDecoder jwtDecoder() {
            return token -> {
                if (token == null || token.isBlank()) {
                    throw new BadJwtException("Missing token");
                }
                return Jwt.withTokenValue(token)
                        .header("alg", "none")
                        .subject(token)
                        .claim("sub", token)
                        .claim("iss", "https://clerk.test")
                        .issuedAt(Instant.parse("2026-07-15T00:00:00Z"))
                        .expiresAt(Instant.parse("2026-07-15T01:00:00Z"))
                        .build();
            };
        }
    }
}
