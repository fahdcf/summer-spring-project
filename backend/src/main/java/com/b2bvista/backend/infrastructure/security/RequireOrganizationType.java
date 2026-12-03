package com.b2bvista.backend.infrastructure.security;

import com.b2bvista.backend.domain.model.enums.OrganizationType;
import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireOrganizationType {
    OrganizationType[] value();
}
