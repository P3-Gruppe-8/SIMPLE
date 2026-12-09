package simple;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    // Only production classes; test fakes and Main are not part of the layers
    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("simple");

    @Test
    void layersAreClosedAndDomainIsShared() {
        layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Presentation")
                .definedBy("simple.presentation..")
                .layer("Service")
                .definedBy("simple.service..")
                .layer("DataAccess")
                .definedBy("simple.dataaccess..")
                .layer("Domain")
                .definedBy("simple.domain..")
                .whereLayer("Presentation")
                .mayOnlyAccessLayers("Service", "Domain")
                .whereLayer("Service")
                .mayOnlyAccessLayers("DataAccess", "Domain")
                .whereLayer("DataAccess")
                .mayOnlyAccessLayers("Domain")
                .whereLayer("Domain")
                .mayNotAccessAnyLayer()
                .check(classes);
    }

    @Test
    void servicesOnlyUseDataAccessInterfaces() {
        noClasses()
                .that()
                .resideInAPackage("simple.service..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("simple.dataaccess.jdbc..", "simple.dataaccess.config..")
                .check(classes);
    }

    @Test
    void domainDoesNotUseJavalinOrJdbc() {
        noClasses()
                .that()
                .resideInAPackage("simple.domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("io.javalin..", "java.sql..")
                .check(classes);
    }
}
