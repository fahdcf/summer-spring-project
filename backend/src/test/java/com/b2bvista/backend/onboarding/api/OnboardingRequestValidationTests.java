package com.b2bvista.backend.onboarding.api;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class OnboardingRequestValidationTests {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void missingOrganizationNameFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setOrganizationName(null);

        assertViolationExists(request, "organizationName");
    }

    @Test
    void blankOrganizationNameFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setOrganizationName("   ");

        assertViolationExists(request, "organizationName");
    }

    @Test
    void invalidOrganizationTypeFailsValidationWhenNull() {
        OnboardingRequest request = validRequest();
        request.setOrganizationType(null);

        assertViolationExists(request, "organizationType");
    }

    @Test
    void missingPhoneFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setPhone(null);

        assertViolationExists(request, "phone");
    }

    @Test
    void missingFirstNameFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setFirstName(null);

        assertViolationExists(request, "firstName");
    }

    @Test
    void missingLastNameFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setLastName(null);

        assertViolationExists(request, "lastName");
    }

    @Test
    void missingProfessionalEmailFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setProfessionalEmail(null);

        assertViolationExists(request, "professionalEmail");
    }

    @Test
    void invalidProfessionalEmailFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setProfessionalEmail("not-an-email");

        assertViolationExists(request, "professionalEmail");
    }

    @Test
    void missingIceFailsValidation() {
        OnboardingRequest request = validRequest();
        request.setIce(null);

        assertViolationExists(request, "ice");
    }

    @Test
    void validRequestPassesBeanValidation() {
        Set<ConstraintViolation<OnboardingRequest>> violations = validator.validate(validRequest());
        assertThat(violations).isEmpty();
    }

    private void assertViolationExists(OnboardingRequest request, String fieldName) {
        Set<ConstraintViolation<OnboardingRequest>> violations = validator.validate(request);

        assertThat(violations)
            .extracting(violation -> violation.getPropertyPath().toString())
            .contains(fieldName);
    }

    private OnboardingRequest validRequest() {
        OnboardingRequest request = new OnboardingRequest();
        request.setOrganizationName("Acme Supplies");
        request.setOrganizationType(OrganizationType.SUPPLIER);
        request.setPhone("+33123456789");
        request.setFirstName("Jane");
        request.setLastName("Doe");
        request.setProfessionalEmail("contact@acme.test");
        request.setIce("001234567890");
        return request;
    }
}
