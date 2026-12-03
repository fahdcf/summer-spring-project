package com.b2bvista.backend.catalogue.api.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ProductTranslationsRequest(
        @NotNull @Valid ProductLocalizedTextRequest fr,
        @NotNull @Valid ProductLocalizedTextRequest ar,
        @NotNull @Valid ProductLocalizedTextRequest en
) {}
