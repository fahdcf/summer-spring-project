package com.b2bvista.backend.catalogue.api.product;

import com.b2bvista.backend.domain.model.enums.ProductUnit;
import com.b2bvista.backend.domain.model.enums.PublicationStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRequestValidationTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void validCreateRequestHasNoViolations() {
        Set<ConstraintViolation<CreateProductRequest>> violations = validator.validate(validCreateRequest());

        assertThat(violations).isEmpty();
    }

    @Test
    void validUpdateRequestHasNoViolations() {
        Set<ConstraintViolation<UpdateProductRequest>> violations = validator.validate(validUpdateRequest());

        assertThat(violations).isEmpty();
    }

    @Test
    void rejectsBlankFrenchTitle() {
        CreateProductRequest request = new CreateProductRequest(
                new ProductTranslationsRequest(
                        new ProductLocalizedTextRequest("  ", "Description FR"),
                        new ProductLocalizedTextRequest("Titre AR", "Description AR"),
                        new ProductLocalizedTextRequest("Title EN", "Description EN")
                ),
                "SKU-001",
                BigDecimal.TEN,
                "MAD",
                ProductUnit.KG,
                PublicationStatus.DRAFT,
                true,
                List.of(UUID.randomUUID())
        );

        Set<ConstraintViolation<CreateProductRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anySatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).contains("translations.fr.title"));
    }

    @Test
    void rejectsNegativeBasePrice() {
        UpdateProductRequest request = new UpdateProductRequest(
                validTranslations(),
                "SKU-001",
                BigDecimal.valueOf(-1),
                "MAD",
                ProductUnit.KG,
                PublicationStatus.PUBLISHED,
                true,
                List.of(UUID.randomUUID())
        );

        Set<ConstraintViolation<UpdateProductRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anySatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("basePrice"));
    }

    @Test
    void rejectsMissingUnit() {
        CreateProductRequest request = new CreateProductRequest(
                validTranslations(),
                "SKU-001",
                BigDecimal.TEN,
                "MAD",
                null,
                PublicationStatus.DRAFT,
                true,
                List.of(UUID.randomUUID())
        );

        Set<ConstraintViolation<CreateProductRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anySatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("unit"));
    }

    @Test
    void rejectsEmptyCategoryList() {
        UpdateProductRequest request = new UpdateProductRequest(
                validTranslations(),
                "SKU-001",
                BigDecimal.TEN,
                "MAD",
                ProductUnit.BOX,
                PublicationStatus.DRAFT,
                true,
                List.of()
        );

        Set<ConstraintViolation<UpdateProductRequest>> violations = validator.validate(request);

        assertThat(violations)
                .anySatisfy(violation ->
                        assertThat(violation.getPropertyPath().toString()).isEqualTo("categoryIds"));
    }

    private CreateProductRequest validCreateRequest() {
        return new CreateProductRequest(
                validTranslations(),
                "SKU-001",
                BigDecimal.valueOf(24.90),
                "MAD",
                ProductUnit.BAG,
                PublicationStatus.DRAFT,
                true,
                List.of(UUID.randomUUID())
        );
    }

    private UpdateProductRequest validUpdateRequest() {
        return new UpdateProductRequest(
                validTranslations(),
                "SKU-001",
                BigDecimal.valueOf(24.90),
                "MAD",
                ProductUnit.BAG,
                PublicationStatus.PUBLISHED,
                false,
                List.of(UUID.randomUUID())
        );
    }

    private ProductTranslationsRequest validTranslations() {
        return new ProductTranslationsRequest(
                new ProductLocalizedTextRequest("Titre FR", "Description FR"),
                new ProductLocalizedTextRequest("Titre AR", "Description AR"),
                new ProductLocalizedTextRequest("Title EN", "Description EN")
        );
    }
}
