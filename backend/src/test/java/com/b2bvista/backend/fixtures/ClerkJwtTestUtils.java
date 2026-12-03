package com.b2bvista.backend.fixtures;

import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

public class ClerkJwtTestUtils {

    public static final String DEFAULT_SUPPLIER_ORG_ID = "org_supplier_tnr_001";
    public static final String DEFAULT_ESTABLISHMENT_ORG_ID = "org_establishment_tnr_002";
    public static final String DEFAULT_USER_ID = "user_clerk_tnr_123";
    public static final String DEFAULT_STAFF_USER_ID = "supplier-staff-789";

    public static JwtRequestPostProcessor supplierAdminJwt() {
        return supplierAdminJwt(DEFAULT_SUPPLIER_ORG_ID, DEFAULT_USER_ID);
    }

    public static JwtRequestPostProcessor supplierAdminJwt(String orgId, String userId) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(builder -> builder
                        .subject(userId)
                        .claim("org_id", orgId)
                        .claim("org_role", "org:admin")
                        .claim("org_type", "SUPPLIER")
                        .claim("email", "supplier.admin@b2bvista.test")
                );
    }

    public static JwtRequestPostProcessor supplierStaffJwt() {
        return supplierStaffJwt(DEFAULT_SUPPLIER_ORG_ID, DEFAULT_STAFF_USER_ID);
    }

    public static JwtRequestPostProcessor supplierStaffJwt(String orgId, String userId) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(builder -> builder
                        .subject(userId)
                        .claim("org_id", orgId)
                        .claim("org_role", "org:member")
                        .claim("org_type", "SUPPLIER")
                        .claim("email", "supplier.staff@b2bvista.test")
                );
    }

    public static JwtRequestPostProcessor establishmentAdminJwt() {
        return establishmentAdminJwt(DEFAULT_ESTABLISHMENT_ORG_ID, DEFAULT_USER_ID);
    }

    public static JwtRequestPostProcessor establishmentAdminJwt(String orgId, String userId) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(builder -> builder
                        .subject(userId)
                        .claim("org_id", orgId)
                        .claim("org_role", "org:admin")
                        .claim("org_type", "ESTABLISHMENT")
                        .claim("email", "establishment.admin@b2bvista.test")
                );
    }
}