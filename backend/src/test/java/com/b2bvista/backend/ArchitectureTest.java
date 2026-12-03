package com.b2bvista.backend;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {

    private static com.tngtech.archunit.core.domain.JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.b2bvista.backend");
    }

    @Test
    void domainShouldNotDependOnApplicationOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAPackage("..application..")
                .orShould().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .because("Domain layer must be independent of application and infrastructure layers");

        rule.check(classes);
    }

    @Test
    void applicationPortsShouldNotDependOnInfrastructureImplementations() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..application.port..")
                .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
                .because("Application ports must not depend on infrastructure implementations");

        rule.check(classes);
    }

    @Test
    void infrastructureShouldImplementApplicationPorts() {
        ArchRule rule = classes()
                .that().resideInAPackage("..infrastructure.persistence.adapter..")
                .should().implement(com.b2bvista.backend.application.port.out.CategoryRepositoryPort.class)
                .orShould().implement(com.b2bvista.backend.application.port.out.ProductRepositoryPort.class)
                .orShould().implement(com.b2bvista.backend.application.port.out.OrganizationRepositoryPort.class)
                .orShould().implement(com.b2bvista.backend.application.port.out.MarketplaceRepositoryPort.class);

        rule.check(classes);
    }

    @Test
    void jpaEntitiesShouldResideInInfrastructure() {
        ArchRule rule = classes()
                .that().haveSimpleNameEndingWith("Entity")
                .and().areAnnotatedWith("jakarta.persistence.Entity")
                .should().resideInAPackage("..infrastructure..")
                .because("JPA entities belong in the infrastructure layer");

        rule.check(classes);
    }

    @Test
    void springDataRepositoriesShouldResideInInfrastructure() {
        ArchRule rule = classes()
                .that().areInterfaces()
                .and().resideInAPackage("..infrastructure.persistence.repository..")
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage(
                        "..infrastructure.persistence.entity..",
                        "java..",
                        "org.springframework..",
                        "com.b2bvista.backend.infrastructure.persistence.repository.."
                )
                .because("Spring Data repositories should only reference their entity types and standard libraries");

        rule.check(classes);
    }
}
