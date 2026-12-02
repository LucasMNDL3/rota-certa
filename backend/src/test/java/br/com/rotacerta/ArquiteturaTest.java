package br.com.rotacerta;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Garante a regra de dependência da arquitetura hexagonal (docs/adr/0002).
 * Se alguém fizer o domínio depender do Spring, por exemplo, o build quebra aqui.
 */
@AnalyzeClasses(packages = "br.com.rotacerta", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule dominioSoDependeDeJavaEDeOutrosDominios = classes()
            .that().resideInAPackage("..dominio..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("..dominio..", "java..")
            .because("o domínio deve ser Java puro, sem Spring, JPA ou HTTP");

    @ArchTest
    static final ArchRule aplicacaoNaoConheceAdaptadores = noClasses()
            .that().resideInAPackage("..aplicacao..")
            .should().dependOnClassesThat().resideInAPackage("..adaptador..")
            .because("casos de uso dependem de portas, não de implementações");

    @ArchTest
    static final ArchRule aplicacaoNaoConheceJpa = noClasses()
            .that().resideInAPackage("..aplicacao..")
            .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..", "org.springframework.data..")
            .because("persistência é detalhe de adaptador");

    @ArchTest
    static final ArchRule controllersFicamNoAdaptadorWeb = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..adaptador.web..");

    @ArchTest
    static final ArchRule entidadesJpaFicamNoAdaptadorDePersistencia = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..adaptador.persistencia..");

    @ArchTest
    static final ArchRule webNaoAcessaPersistencia = noClasses()
            .that().resideInAPackage("..adaptador.web..")
            .should().dependOnClassesThat().resideInAPackage("..adaptador.persistencia..");
}
