package com.b2bvista.backend.application.catalogue.product;

import com.b2bvista.backend.domain.model.enums.PublicationStatus;

public record ProductListQuery(
        int page,
        int size,
        String sort,
        PublicationStatus publicationStatus,
        String search
) {
}
