package com.moonligh.consult.framework.runtime.governance;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "com.moonligh.consult.framework.runtime.governance",
        importOptions = ImportOption.DoNotIncludeTests.class)
class PlatformGovernanceArchTest {

    @ArchTest
    static final ArchRule governanceDoesNotDependOnSpring = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.governance..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..")
            .because("platform-governance 零 Spring 依赖");

    @ArchTest
    static final ArchRule governanceDoesNotDependOnDomain = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.governance..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.moonligh.caseanalysis.analysis..",
                    "com.moonligh.caseanalysis.draft..",
                    "com.moonligh.caseanalysis.conversation..",
                    "com.moonligh.caseanalysis.review..",
                    "com.moonligh.caseanalysis.material..")
            .because("platform-governance 不得依赖领域模块");
}
