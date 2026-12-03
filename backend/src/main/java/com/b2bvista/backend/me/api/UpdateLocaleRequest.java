package com.b2bvista.backend.me.api;

import com.b2bvista.backend.domain.model.enums.PreferredLocale;
import jakarta.validation.constraints.NotNull;

public record UpdateLocaleRequest(
        @NotNull PreferredLocale locale
) {
}
