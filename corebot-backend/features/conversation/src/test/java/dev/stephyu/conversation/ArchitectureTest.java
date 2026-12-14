package dev.stephyu.conversation;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Hexagonal boundaries of the conversation feature. The Gradle module gives access to every framework
 * (Javalin, LangChain4j, jOOQ...), so these rules are what keeps the domain and the application framework-free.
 */
@AnalyzeClasses(packages = "dev.stephyu.conversation", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "dev.stephyu.conversation";
    private static final String DOMAIN = ROOT + ".domain..";
    private static final String APPLICATION = ROOT + ".application..";
    private static final String ADAPTER = ROOT + ".adapter..";
    private static final String INBOUND = ROOT + ".adapter.inbound..";
    private static final String OUTBOUND = ROOT + ".adapter.outbound..";
    private static final String USE_CASES = ROOT + ".application.usecase..";
    private static final String OUTBOUND_PORTS = ROOT + ".application.port.outbound..";

    @ArchTest
    static final ArchRule domainOnlyDependsOnTheJdk = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..", "org.jspecify..")
            .because("the domain holds the business rules and must stay free of any framework");

    @ArchTest
    static final ArchRule applicationOnlyDependsOnTheDomain = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(APPLICATION, DOMAIN, "java..", "org.jspecify..", "org.slf4j..")
            .because("use cases reach the outside world only through their outbound ports");

    @ArchTest
    static final ArchRule adaptersUseInterfacesNotServices = noClasses()
            .that().resideInAPackage(ADAPTER)
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".application")
            .because("adapters depend on use case and port interfaces; services are wired in ConversationModule");

    @ArchTest
    static final ArchRule inboundAdaptersDoNotReachOutboundAdapters = noClasses()
            .that().resideInAPackage(INBOUND)
            .should().dependOnClassesThat().resideInAnyPackage(OUTBOUND, OUTBOUND_PORTS)
            .because("an inbound adapter (HTTP, LLM tool) must go through a use case");

    @ArchTest
    static final ArchRule outboundAdaptersDoNotReachInboundSide = noClasses()
            .that().resideInAPackage(OUTBOUND)
            .should().dependOnClassesThat().resideInAnyPackage(INBOUND, USE_CASES)
            .because("an outbound adapter only implements a port; it never drives a use case");

    @ArchTest
    static final ArchRule useCasesAreInterfacesNamedUseCase = classes()
            .that().resideInAPackage(ROOT + ".application.usecase").and().areTopLevelClasses()
            .should().beInterfaces().andShould().haveSimpleNameEndingWith("UseCase")
            .because("CONS-001: the name says the layer");

    @ArchTest
    static final ArchRule outboundPortsAreInterfacesNamedPort = classes()
            .that().resideInAPackage(ROOT + ".application.port.outbound").and().areTopLevelClasses()
            .should().beInterfaces().andShould().haveSimpleNameEndingWith("Port")
            .because("CONS-001: the name says the layer");

    @ArchTest
    static final ArchRule applicationRootHoldsServices = classes()
            .that().resideInAPackage(ROOT + ".application").and().areTopLevelClasses()
            .should().haveSimpleNameEndingWith("Service")
            .because("CONS-001: use case implementations are named XxxService");
}
