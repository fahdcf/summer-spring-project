package com.b2bvista.backend.fixtures;

import java.util.UUID;

public class OrganizationFactory {

    public record TestOrganization(
            UUID id,
            String clerkOrgId,
            String name,
            String slug,
            String type
    ) {}

    public static TestOrganization defaultSupplier() {
        return new TestOrganization(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                ClerkJwtTestUtils.DEFAULT_SUPPLIER_ORG_ID,
                "Acme Wholesale Supplier",
                "acme-wholesale",
                "SUPPLIER"
        );
    }

    public static TestOrganization defaultEstablishment() {
        return new TestOrganization(
                UUID.fromString("00000000-0000-0000-0000-000000000002"),
                ClerkJwtTestUtils.DEFAULT_ESTABLISHMENT_ORG_ID,
                "Global Retail Establishment",
                "global-retail",
                "ESTABLISHMENT"
        );
    }
}