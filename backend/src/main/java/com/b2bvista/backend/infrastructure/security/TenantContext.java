package com.b2bvista.backend.infrastructure.security;

public class TenantContext {
    private static final ThreadLocal<TenantData> CONTEXT = new ThreadLocal<>();

    public static void setTenantData(TenantData tenantData) {
        CONTEXT.set(tenantData);
    }

    public static TenantData getTenantData() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
