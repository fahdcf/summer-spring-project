package com.b2bvista.backend.onboarding.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class OnboardingRequest {

        @NotBlank(message = "requiredOrganizationName")
        @Size(max = 100, message = "organizationNameTooLong")
        private String organizationName;

        @NotNull(message = "requiredOrganizationType")
        private OrganizationType organizationType;

        @NotBlank(message = "requiredPhone")
        @Size(max = 20, message = "invalidPhone")
        @Pattern(
                regexp = "^\\+?[0-9][0-9\\s().-]{5,18}[0-9]$",
                message = "invalidPhone"
        )
        private String phone;

        @NotBlank(message = "requiredFirstName")
        @Size(max = 50, message = "firstNameTooLong")
        private String firstName;

        @NotBlank(message = "requiredLastName")
        @Size(max = 50, message = "lastNameTooLong")
        private String lastName;

        @Email(message = "professionalEmail must be a valid email address")
        @NotBlank(message = "professionalEmail is required")
        @Size(max = 254, message = "professionalEmail must be at most 254 characters")
        private String professionalEmail;

        @NotBlank(message = "ice is required")
        @Size(max = 50, message = "ice must be at most 50 characters")
        private String ice;

        @Size(max = 500, message = "logoUrl must be at most 500 characters")
        private String logoUrl;

        @Size(max = 500, message = "bannerUrl must be at most 500 characters")
        private String bannerUrl;

        // Getters and Setters

        public String getOrganizationName() {
                return organizationName;
        }

        public void setOrganizationName(String organizationName) {
                this.organizationName = organizationName;
        }

        public OrganizationType getOrganizationType() {
                return organizationType;
        }

        public void setOrganizationType(OrganizationType organizationType) {
                this.organizationType = organizationType;
        }

        public String getPhone() {
                return phone;
        }

        public void setPhone(String phone) {
                this.phone = phone;
        }

        public String getFirstName() {
                return firstName;
        }

        public void setFirstName(String firstName) {
                this.firstName = firstName;
        }

        public String getLastName() {
                return lastName;
        }

        public void setLastName(String lastName) {
                this.lastName = lastName;
        }

        public String getProfessionalEmail() {
                return professionalEmail;
        }

        public void setProfessionalEmail(String professionalEmail) {
                this.professionalEmail = professionalEmail;
        }

        public String getIce() {
                return ice;
        }

        public void setIce(String ice) {
                this.ice = ice;
        }

        public String getLogoUrl() {
                return logoUrl;
        }

        public void setLogoUrl(String logoUrl) {
                this.logoUrl = logoUrl;
        }

        public String getBannerUrl() {
                return bannerUrl;
        }

        public void setBannerUrl(String bannerUrl) {
                this.bannerUrl = bannerUrl;
        }
}
