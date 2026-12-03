package com.b2bvista.backend.catalogue.api;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.b2bvista.backend.application.catalogue.CreateCategoryUseCase;
import com.b2bvista.backend.application.catalogue.DeleteCategoryUseCase;
import com.b2bvista.backend.application.catalogue.ListCategoriesUseCase;
import com.b2bvista.backend.application.catalogue.UpdateCategoryUseCase;
import com.b2bvista.backend.domain.model.Category;
import com.b2bvista.backend.domain.model.enums.OrganizationStatus;
import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.UserRole;
import com.b2bvista.backend.domain.model.enums.UserStatus;
import com.b2bvista.backend.infrastructure.persistence.entity.OrganizationJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.entity.UserJpaEntity;
import com.b2bvista.backend.infrastructure.persistence.repository.OrganizationJpaRepository;
import com.b2bvista.backend.infrastructure.persistence.repository.UserJpaRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({CategoryControllerSecurityTest.TestAuthConfig.class, CategoryControllerSecurityTest.MockDbConfig.class})
class CategoryControllerSecurityTest {

    private static final UUID SUPPLIER_ORG_ID = UUID.randomUUID();
    private static final UUID ESTABLISHMENT_ORG_ID = UUID.randomUUID();
    private static final UUID SUPERADMIN_ORG_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserJpaRepository userRepository;

    @MockitoBean
    private OrganizationJpaRepository organizationRepository;

    @MockitoBean
    private ListCategoriesUseCase listCategoriesUseCase;

    @MockitoBean
    private CreateCategoryUseCase createCategoryUseCase;

    @MockitoBean
    private UpdateCategoryUseCase updateCategoryUseCase;

    @MockitoBean
    private DeleteCategoryUseCase deleteCategoryUseCase;

    private Category sampleCategory;
    private Category createdCategory;

    @BeforeEach
    void setUp() {
        reset(userRepository, organizationRepository, listCategoriesUseCase,
                createCategoryUseCase, updateCategoryUseCase, deleteCategoryUseCase);

        OrganizationJpaEntity supplierOrg = new OrganizationJpaEntity();
        supplierOrg.setId(SUPPLIER_ORG_ID);
        supplierOrg.setType(OrganizationType.SUPPLIER);
        supplierOrg.setName("Acme Supplies");
        supplierOrg.setSlug("acme-supplies");
        supplierOrg.setStatus(OrganizationStatus.ACTIVE);

        OrganizationJpaEntity establishmentOrg = new OrganizationJpaEntity();
        establishmentOrg.setId(ESTABLISHMENT_ORG_ID);
        establishmentOrg.setType(OrganizationType.ESTABLISHMENT);
        establishmentOrg.setName("Grand Hotel");
        establishmentOrg.setSlug("grand-hotel");
        establishmentOrg.setStatus(OrganizationStatus.ACTIVE);

        OrganizationJpaEntity superadminOrg = new OrganizationJpaEntity();
        superadminOrg.setId(SUPERADMIN_ORG_ID);
        superadminOrg.setType(OrganizationType.SUPPLIER);
        superadminOrg.setName("Admin Corp");
        superadminOrg.setSlug("admin-corp");
        superadminOrg.setStatus(OrganizationStatus.ACTIVE);

        UserJpaEntity supplierUser = new UserJpaEntity();
        supplierUser.setClerkUserId("supplier-user-123");
        supplierUser.setOrganization(supplierOrg);
        supplierUser.setRole(UserRole.OWNER);
        supplierUser.setPreferredLocale("en");
        supplierUser.setStatus(UserStatus.ACTIVE);
        supplierUser.setDeleted(false);

        UserJpaEntity establishmentUser = new UserJpaEntity();
        establishmentUser.setClerkUserId("establishment-user-456");
        establishmentUser.setOrganization(establishmentOrg);
        establishmentUser.setRole(UserRole.OWNER);
        establishmentUser.setPreferredLocale("en");
        establishmentUser.setStatus(UserStatus.ACTIVE);
        establishmentUser.setDeleted(false);

        UserJpaEntity superadminUser = new UserJpaEntity();
        superadminUser.setClerkUserId("superadmin-user-789");
        superadminUser.setOrganization(superadminOrg);
        superadminUser.setRole(UserRole.SUPERADMIN);
        superadminUser.setPreferredLocale("en");
        superadminUser.setStatus(UserStatus.ACTIVE);
        superadminUser.setDeleted(false);

        UserJpaEntity ownerRoleUser = new UserJpaEntity();
        ownerRoleUser.setClerkUserId("owner-claims-admin");
        ownerRoleUser.setOrganization(supplierOrg);
        ownerRoleUser.setRole(UserRole.OWNER);
        ownerRoleUser.setPreferredLocale("en");
        ownerRoleUser.setStatus(UserStatus.ACTIVE);
        ownerRoleUser.setDeleted(false);

        when(userRepository.findByClerkUserId("supplier-user-123")).thenReturn(Optional.of(supplierUser));
        when(userRepository.findByClerkUserId("establishment-user-456")).thenReturn(Optional.of(establishmentUser));
        when(userRepository.findByClerkUserId("superadmin-user-789")).thenReturn(Optional.of(superadminUser));
        when(userRepository.findByClerkUserId("owner-claims-admin")).thenReturn(Optional.of(ownerRoleUser));

        UUID catId = UUID.randomUUID();
        sampleCategory = new Category(
                catId,
                null, // parentId
                null, // organizationId
                "Fruits", "فواكه", "Fruits",
                "fruits", "Fresh fruits", "فواكه طازجة", "Fresh fruits",
                1, true, false,
                Instant.parse("2026-07-21T10:00:00Z").atOffset(java.time.ZoneOffset.UTC),
                Instant.parse("2026-07-21T10:00:00Z").atOffset(java.time.ZoneOffset.UTC)
        );

        createdCategory = new Category(
                UUID.randomUUID(),
                null, // parentId
                SUPPLIER_ORG_ID, // organizationId
                "Legumes", "خضروات", "Vegetables",
                "vegetables", "Fresh vegetables", "خضروات طازجة", "Fresh vegetables",
                2, true, false,
                Instant.parse("2026-07-21T11:00:00Z").atOffset(java.time.ZoneOffset.UTC),
                null
        );

        when(listCategoriesUseCase.execute()).thenReturn(List.of(sampleCategory));
        when(createCategoryUseCase.execute(any())).thenReturn(createdCategory);
        when(updateCategoryUseCase.execute(any())).thenReturn(sampleCategory);
    }

    // ============================================================
    // GET /api/v1/categories
    // ============================================================

    @Test
    void unauthenticatedListReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supplierUserCanListCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nameEn").value("Fruits"))
                .andExpect(jsonPath("$[0].slug").value("fruits"));
    }

    @Test
    void establishmentUserCanListCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer establishment-user-456")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nameEn").value("Fruits"));
    }

    @Test
    void superadminUserCanListCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer superadmin-user-789")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void listCategoriesResponseContainsExpectedFields() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].nameFr").value("Fruits"))
                .andExpect(jsonPath("$[0].nameAr").value("فواكه"))
                .andExpect(jsonPath("$[0].nameEn").value("Fruits"))
                .andExpect(jsonPath("$[0].slug").value("fruits"))
                .andExpect(jsonPath("$[0].descriptionFr").value("Fresh fruits"))
                .andExpect(jsonPath("$[0].descriptionAr").value("فواكه طازجة"))
                .andExpect(jsonPath("$[0].descriptionEn").value("Fresh fruits"))
                .andExpect(jsonPath("$[0].parentId").isEmpty())
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].sortOrder").value(1))
                .andExpect(jsonPath("$[0].createdAt").exists())
                .andExpect(jsonPath("$[0].updatedAt").exists());
    }

    @Test
    void listCategoriesDoesNotExposeDeletedField() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].deleted").doesNotExist());
    }

    @Test
    void missingTenantContextStillAllowsReads() throws Exception {
        when(userRepository.findByClerkUserId("orphan-user-999")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer orphan-user-999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    // ============================================================
    // POST /api/v1/categories
    // ============================================================

    @Test
    void unauthenticatedCreateReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supplierCreateReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated());

        verify(createCategoryUseCase).execute(any());
    }

    @Test
    void establishmentCreateReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer establishment-user-456")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isForbidden());

        verify(createCategoryUseCase, never()).execute(any());
    }

    @Test
    void superadminCreateReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer superadmin-user-789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated());
    }

    @Test
    void createReturnsCategoryWithSlug() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("vegetables"))
                .andExpect(jsonPath("$.nameEn").value("Vegetables"))
                .andExpect(jsonPath("$.parentId").isEmpty())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createWithBlankNameReturns422() throws Exception {
        String invalidBody = """
                {
                    "nameFr": "",
                    "nameAr": "خضروات",
                    "nameEn": "Vegetables",
                    "sortOrder": 1
                }
                """;

        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createWithMissingParentReturns404() throws Exception {
        when(createCategoryUseCase.execute(any()))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Parent category not found"));

        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createWithDeletedParentReturns409() throws Exception {
        when(createCategoryUseCase.execute(any()))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "Parent category is deleted"));

        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isConflict());
    }

    @Test
    void ownerSupplierUserCanCreateCategory() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer owner-claims-admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated());

        verify(createCategoryUseCase).execute(any());
    }

    // ============================================================
    // PUT /api/v1/categories/{categoryId}
    // ============================================================

    @Test
    void unauthenticatedUpdateReturns401() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supplierUpdateReturns200() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk());

        verify(updateCategoryUseCase).execute(any());
    }

    @Test
    void establishmentUpdateReturns403() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer establishment-user-456")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden());

        verify(updateCategoryUseCase, never()).execute(any());
    }

    @Test
    void superadminUpdateReturns200() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer superadmin-user-789")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk());
    }

    @Test
    void updateReturnsUpdatedCategory() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(catId.toString()))
                .andExpect(jsonPath("$.slug").value("fruits"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void updateWithBlankNameReturns422() throws Exception {
        UUID catId = sampleCategory.id();
        String invalidBody = """
                {
                    "nameFr": "",
                    "nameAr": "خضروات",
                    "nameEn": "Vegetables",
                    "sortOrder": 1,
                    "active": true
                }
                """;

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void updateCategoryUseCaseInvokedWithCategoryId() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isOk());

        verify(updateCategoryUseCase).execute(
                Mockito.argThat(cmd -> cmd.categoryId().equals(catId)));
    }

    @Test
    void updateCategoryUseCaseNotInvokedOnForbidden() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer establishment-user-456")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden());

        verify(updateCategoryUseCase, never()).execute(any());
    }

    @Test
    void updateWithMissingCategoryReturns404() throws Exception {
        UUID catId = UUID.randomUUID();
        when(updateCategoryUseCase.execute(any()))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Category not found"));

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateWithCycleReturns409() throws Exception {
        UUID catId = sampleCategory.id();
        when(updateCategoryUseCase.execute(any()))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "Category hierarchy would create a cycle"));

        mockMvc.perform(put("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isConflict());
    }

    // ============================================================
    // DELETE /api/v1/categories/{categoryId}
    // ============================================================

    @Test
    void unauthenticatedDeleteReturns401() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supplierDeleteReturns204() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isNoContent());

        verify(deleteCategoryUseCase).execute(catId);
    }

    @Test
    void establishmentDeleteReturns403() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer establishment-user-456"))
                .andExpect(status().isForbidden());

        verify(deleteCategoryUseCase, never()).execute(any(UUID.class));
    }

    @Test
    void superadminDeleteReturns204() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer superadmin-user-789"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteCategoryUseCaseInvokedExactlyOnce() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isNoContent());

        verify(deleteCategoryUseCase).execute(catId);
    }

    @Test
    void deleteReturnsEmptyBody() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void deleteCategoryUseCaseNotInvokedOnForbidden() throws Exception {
        UUID catId = sampleCategory.id();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer establishment-user-456"))
                .andExpect(status().isForbidden());

        verify(deleteCategoryUseCase, never()).execute(any(UUID.class));
    }

    @Test
    void deleteWithActiveProductReturns409() throws Exception {
        UUID catId = sampleCategory.id();
        doThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Category cannot be deleted while active products are associated"))
                .when(deleteCategoryUseCase).execute(any(UUID.class));

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteWithNonDeletedChildrenReturns409() throws Exception {
        UUID catId = sampleCategory.id();
        doThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Category cannot be deleted while non-deleted child categories exist"))
                .when(deleteCategoryUseCase).execute(any(UUID.class));

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteMissingCategoryReturns404() throws Exception {
        UUID catId = UUID.randomUUID();
        doThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Category not found"))
                .when(deleteCategoryUseCase).execute(any(UUID.class));

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", catId)
                        .header("Authorization", "Bearer supplier-user-123"))
                .andExpect(status().isNotFound());
    }

    // ============================================================
    // Helpers
    // ============================================================

    private String validCreateBody() {
        return """
                {
                    "nameFr": "Légumes",
                    "nameAr": "خضروات",
                    "nameEn": "Vegetables",
                    "descriptionFr": "Légumes frais",
                    "descriptionAr": "خضروات طازجة",
                    "descriptionEn": "Fresh vegetables",
                    "parentId": null,
                    "sortOrder": 2
                }
                """;
    }

    private String validUpdateBody() {
        return """
                {
                    "nameFr": "Fruits et légumes",
                    "nameAr": "الفواكه والخضروات",
                    "nameEn": "Fruits and Vegetables",
                    "descriptionFr": "Description FR",
                    "descriptionAr": "Description AR",
                    "descriptionEn": "Description EN",
                    "parentId": null,
                    "sortOrder": 1,
                    "active": true
                }
                """;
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
                    throw new org.springframework.security.oauth2.jwt.BadJwtException("Missing token");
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