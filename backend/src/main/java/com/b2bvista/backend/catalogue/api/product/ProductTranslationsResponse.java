package com.b2bvista.backend.catalogue.api.product;

public record ProductTranslationsResponse(
        ProductLocalizedTextResponse fr,
        ProductLocalizedTextResponse ar,
        ProductLocalizedTextResponse en
) {}
