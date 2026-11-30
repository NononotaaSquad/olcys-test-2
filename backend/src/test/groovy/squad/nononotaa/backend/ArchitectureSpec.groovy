package squad.nononotaa.backend

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchRule
import spock.lang.Shared
import spock.lang.Specification

// Hexagonal dependency rules (ADR-0005). Features: squad.nononotaa.backend.<feature>.{domain,application,adapter}
class ArchitectureSpec extends Specification {

    static final String BASE = 'squad.nononotaa.backend'

    @Shared
    JavaClasses classes = new ClassFileImporter()
    .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
    .importPackages(BASE)

    def "#rule.description"() {
        when:
        rule.allowEmptyShould(true).check(classes)

        then:
        noExceptionThrown()

        where:
        rule << [
            domainIsPlainKotlin(),
            applicationIsFreeOfAdaptersAndFrameworks(),
            adaptersUseApplicationOnlyThroughPorts(),
            adaptersAreIndependent(),
            sharedIsFreeOfFeatures(),
            featuresAreFreeOfCycles(),
        ]
    }

    private static ArchRule domainIsPlainKotlin() {
        noClasses().that().resideInAPackage('..domain..')
                .should().dependOnClassesThat().resideInAnyPackage(
                '..application..', '..adapter..', BASE + '.shared.web..', BASE + '.shared.config..', BASE + '.shared.util..',
                'org.springframework..', 'jakarta..', 'tools.jackson..', 'com.fasterxml..', 'com.mongodb..', 'org.bson..', 'org.slf4j..')
                .because('the domain is plain Kotlin: no frameworks, no adapters')
    }

    private static ArchRule applicationIsFreeOfAdaptersAndFrameworks() {
        noClasses().that().resideInAPackage('..application..')
                .should().dependOnClassesThat().resideInAnyPackage(
                '..adapter..', BASE + '.shared.web..', BASE + '.shared.config..',
                'org.springframework.web..', 'org.springframework.http..', 'org.springframework.data..',
                'jakarta.validation..', 'tools.jackson..', 'com.mongodb..', 'org.bson..')
                .because('use cases reach the outside world only through outbound ports')
    }

    private static ArchRule adaptersUseApplicationOnlyThroughPorts() {
        noClasses().that().resideInAPackage('..adapter..')
                .should().dependOnClassesThat(DescribedPredicate.describe('reside in application but outside application.port',
                resideInAPackage('..application..').and(resideOutsideOfPackage('..application.port..'))))
                .because('adapters call inbound ports and implement outbound ports, never services directly')
    }

    private static ArchRule adaptersAreIndependent() {
        slices().matching('..adapter.(*)..').should().notDependOnEachOther()
                .because('web, persistence and client adapters talk only through the application')
    }

    private static ArchRule sharedIsFreeOfFeatures() {
        noClasses().that().resideInAPackage(BASE + '.shared..')
                .should().dependOnClassesThat().resideInAnyPackage('..domain..', '..application..', '..adapter..')
                .because('shared code is used by features, not the other way round')
    }

    private static ArchRule featuresAreFreeOfCycles() {
        slices().matching(BASE + '.(*)..').should().beFreeOfCycles()
                .because('features may use each other only in one direction')
    }
}
