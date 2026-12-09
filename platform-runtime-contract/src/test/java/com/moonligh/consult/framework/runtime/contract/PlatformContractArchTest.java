package com.moonligh.consult.framework.runtime.contract;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "com.moonligh.consult.framework.runtime.contract",
        importOptions = ImportOption.DoNotIncludeTests.class)
class PlatformContractArchTest {

    @ArchTest
    static final ArchRule contractDoesNotDependOnSpring = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.contract..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..")
            .because("platform-contract 零 Spring 依赖");

    @ArchTest
    static final ArchRule contractDoesNotDependOnDomain = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.contract..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.moonligh.caseanalysis.analysis..",
                    "com.moonligh.caseanalysis.draft..",
                    "com.moonligh.caseanalysis.conversation..",
                    "com.moonligh.caseanalysis.review..",
                    "com.moonligh.caseanalysis.material..",
                    "com.moonligh.caseanalysis.service.caseanalysis..")
            .because("platform-contract 不得依赖领域模块");
}
