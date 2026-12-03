package com.b2bvista.backend.infrastructure.security;

import com.b2bvista.backend.domain.model.enums.OrganizationType;
import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import com.b2bvista.backend.domain.model.enums.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.method.HandlerMethod;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TenantInterceptorIntegrationTests {

    private TenantInterceptor interceptor;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private HandlerMethod supplierHandlerMethod;
    private HandlerMethod establishmentHandlerMethod;

    @BeforeEach
    void setUp() throws NoSuchMethodException {
        interceptor = new TenantInterceptor();
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        supplierHandlerMethod = new HandlerMethod(new DummySupplierController(), DummySupplierController.class.getMethod("supplierOnly"));
        establishmentHandlerMethod = new HandlerMethod(new DummyEstablishmentController(), DummyEstablishmentController.class.getMethod("estOnly"));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    static class DummySupplierController {
        @RequireOrganizationType(OrganizationType.SUPPLIER)
        public String supplierOnly() {
            return "ok";
        }
    }

    static class DummyEstablishmentController {
        @RequireOrganizationType(OrganizationType.ESTABLISHMENT)
        public String estOnly() {
            return "ok";
        }
    }

    @Test
    void givenSupplier_whenAccessSupplierEndpoint_thenAllowed() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.SUPPLIER, UserRole.OWNER, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, supplierHandlerMethod);
        assertTrue(result);
    }

    @Test
    void givenEstablishment_whenAccessSupplierEndpoint_thenForbidden() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.ESTABLISHMENT, UserRole.OWNER, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, supplierHandlerMethod);
        assertFalse(result);
        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied for this organization type");
    }

    @Test
    void givenEstablishment_whenAccessEstablishmentEndpoint_thenAllowed() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.ESTABLISHMENT, UserRole.MANAGER, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, establishmentHandlerMethod);
        assertTrue(result);
    }

    @Test
    void givenSupplier_whenAccessEstablishmentEndpoint_thenForbidden() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.SUPPLIER, UserRole.MANAGER, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, establishmentHandlerMethod);
        assertFalse(result);
        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied for this organization type");
    }

    @Test
    void givenSuperAdminSupplier_whenAccessSupplierEndpoint_thenAllowed() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.SUPPLIER, UserRole.SUPERADMIN, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, supplierHandlerMethod);
        assertTrue(result);
    }

    @Test
    void givenSuperAdminEstablishment_whenAccessSupplierEndpoint_thenForbidden() throws Exception {
        TenantContext.setTenantData(new TenantData(UUID.randomUUID(), OrganizationType.ESTABLISHMENT, UserRole.SUPERADMIN, PreferredLocale.EN));
        boolean result = interceptor.preHandle(request, response, supplierHandlerMethod);
        assertFalse(result);
        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied for this organization type");
    }

    @Test
    void givenNullTenantContext_whenAccessProtectedEndpoint_thenUnauthorized() throws Exception {
        TenantContext.clear();
        boolean result = interceptor.preHandle(request, response, supplierHandlerMethod);
        assertFalse(result);
        verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing tenant context metadata");
    }

    @Test
    void givenUnannotatedEndpoint_thenAlwaysAllowed() throws Exception {
        HandlerMethod unannotated = new HandlerMethod(new DummyUnannotatedController(), DummyUnannotatedController.class.getMethod("open"));
        boolean result = interceptor.preHandle(request, response, unannotated);
        assertTrue(result);
    }

    static class DummyUnannotatedController {
        public String open() {
            return "ok";
        }
    }
}
