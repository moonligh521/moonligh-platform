package com.moonligh.consult.framework.runtime.quality;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "com.moonligh.consult.framework.runtime.quality",
        importOptions = ImportOption.DoNotIncludeTests.class)
class PlatformQualityArchTest {

    @ArchTest
    static final ArchRule qualityDoesNotDependOnSpring = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.quality..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..")
            .because("platform-quality 零 Spring 依赖");

    @ArchTest
    static final ArchRule qualityDoesNotDependOnDomain = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.quality..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.moonligh.caseanalysis.analysis..",
                    "com.moonligh.caseanalysis.draft..",
                    "com.moonligh.caseanalysis.conversation..",
                    "com.moonligh.caseanalysis.review..",
                    "com.moonligh.caseanalysis.material..")
            .because("platform-quality 不得依赖领域模块");
}
