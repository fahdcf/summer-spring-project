package com.b2bvista.backend.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

public class TenantInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (handler instanceof HandlerMethod handlerMethod) {
            RequireOrganizationType requireOrg = handlerMethod.getMethodAnnotation(RequireOrganizationType.class);
            if (requireOrg == null) {
                requireOrg = handlerMethod.getBeanType().getAnnotation(RequireOrganizationType.class);
            }

            if (requireOrg != null) {
                TenantData tenantData = TenantContext.getTenantData();
                if (tenantData == null) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing tenant context metadata");
                    return false;
                }

                boolean isAuthorized = Arrays.asList(requireOrg.value()).contains(tenantData.organizationType());
                if (!isAuthorized) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied for this organization type");
                    return false;
                }
            }
        }

        return true;
    }
}