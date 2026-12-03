package com.b2bvista.backend.application.catalogue.product;

public record ProductTranslationsCommand(
        ProductLocalizedTextCommand fr,
        ProductLocalizedTextCommand ar,
        ProductLocalizedTextCommand en
) {}
