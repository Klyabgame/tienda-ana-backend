package com.tiendaana.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

@AnalyzeClasses(packages = "com.tiendaana", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String DOMAIN = "com.tiendaana.domain..";
    private static final String APPLICATION = "com.tiendaana.application..";
    private static final String INFRASTRUCTURE = "com.tiendaana.infrastructure..";
    private static final String WEB_ADAPTER = "com.tiendaana.infrastructure.adapter.in.web..";
    private static final String PERSISTENCE_ADAPTER = "com.tiendaana.infrastructure.adapter.out.persistence..";
    private static final String CONFIG = "com.tiendaana.infrastructure.config..";

    private static final String[] FRAMEWORK_PACKAGES = {
        "org.springframework..", "jakarta.persistence..", "com.fasterxml..", "tools.jackson..",
        "java.awt..", "javax.imageio.."
    };

    @ArchTest
    static final ArchRule domain_is_free_of_frameworks = noClasses()
            .that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORK_PACKAGES)
            .because("el dominio es Java puro (regla 1)");

    @ArchTest
    static final ArchRule application_is_free_of_frameworks = noClasses()
            .that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORK_PACKAGES)
            .because("la aplicación solo depende del dominio (regla 1)");

    @ArchTest
    static final ArchRule domain_does_not_depend_on_outer_layers = noClasses()
            .that().resideInAPackage(DOMAIN)
            .should().dependOnClassesThat().resideInAnyPackage(APPLICATION, INFRASTRUCTURE);

    @ArchTest
    static final ArchRule application_does_not_depend_on_infrastructure = noClasses()
            .that().resideInAPackage(APPLICATION)
            .should().dependOnClassesThat().resideInAnyPackage(INFRASTRUCTURE);

    @ArchTest
    static final ArchRule controllers_depend_only_on_input_ports = noClasses()
            .that().haveSimpleNameEndingWith("Controller")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.tiendaana.application.port.out..",
                    "com.tiendaana.application.service..",
                    PERSISTENCE_ADAPTER,
                    "jakarta.persistence..",
                    "org.springframework.data..")
            .because("los controllers solo conocen los puertos de entrada (regla 2)");

    @ArchTest
    static final ArchRule controllers_do_not_expose_domain_or_entities = methods()
            .that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Controller")
            .and().arePublic()
            .should(notReturnTypesFrom("com.tiendaana.domain", "com.tiendaana.infrastructure.adapter.out"))
            .because("los controllers devuelven DTOs, no dominio ni entidades (regla 3)");

    @ArchTest
    static final ArchRule jpa_entities_stay_inside_persistence_adapter = noClasses()
            .that().resideOutsideOfPackage(PERSISTENCE_ADAPTER)
            .should().dependOnClassesThat().areAnnotatedWith(jakarta.persistence.Entity.class)
            .because("las entidades JPA no salen de adapter/out/persistence (regla 3)");

    @ArchTest
    static final ArchRule web_and_persistence_adapters_are_independent = noClasses()
            .that().resideInAPackage(WEB_ADAPTER)
            .should().dependOnClassesThat().resideInAPackage("com.tiendaana.infrastructure.adapter.out..");

    @ArchTest
    static final ArchRule persistence_adapter_does_not_depend_on_web = noClasses()
            .that().resideInAPackage(PERSISTENCE_ADAPTER)
            .should().dependOnClassesThat().resideInAPackage("com.tiendaana.infrastructure.adapter.in..");

    @ArchTest
    static final ArchRule only_config_wires_use_cases = classes()
            .that().resideInAPackage("com.tiendaana.application.service..")
            .should().onlyBeAccessed().byClassesThat().resideInAnyPackage(CONFIG, "com.tiendaana.application.service..")
            .because("el ensamblado de beans vive en infrastructure/config (regla 4)");

    @ArchTest
    static final ArchRule only_the_storage_adapter_uses_the_stone_storage_client = noClasses()
            .that().resideOutsideOfPackage("com.tiendaana.infrastructure.adapter.out.storage..")
            .should().dependOnClassesThat().haveSimpleName("StoneStorageClient")
            .because("el servicio externo de imágenes se usa solo a través de ImageStoragePort");

    @ArchTest
    static final ArchRule no_field_injection = noClasses()
            .should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.beans.factory.annotation.Autowired")
            .because("solo inyección por constructor");

    private static ArchCondition<JavaMethod> notReturnTypesFrom(String... forbiddenPackagePrefixes) {
        return new ArchCondition<>("no devolver tipos de " + String.join(", ", forbiddenPackagePrefixes)) {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                for (JavaClass type : method.getReturnType().getAllInvolvedRawTypes()) {
                    for (String prefix : forbiddenPackagePrefixes) {
                        if (type.getPackageName().startsWith(prefix)) {
                            events.add(SimpleConditionEvent.violated(method,
                                    "%s devuelve %s".formatted(method.getFullName(), type.getName())));
                        }
                    }
                }
            }
        };
    }
}
