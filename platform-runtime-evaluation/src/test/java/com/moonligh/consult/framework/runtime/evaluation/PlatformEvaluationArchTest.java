package com.moonligh.consult.framework.runtime.evaluation;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
        packages = "com.moonligh.consult.framework.runtime.evaluation",
        importOptions = ImportOption.DoNotIncludeTests.class)
class PlatformEvaluationArchTest {

    @ArchTest
    static final ArchRule evaluationDoesNotDependOnSpring = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.evaluation..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..")
            .because("platform-evaluation 零 Spring 依赖");

    @ArchTest
    static final ArchRule evaluationDoesNotDependOnDomain = noClasses()
            .that()
            .resideInAPackage("com.moonligh.consult.framework.runtime.evaluation..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "com.moonligh.caseanalysis.analysis..",
                    "com.moonligh.caseanalysis.draft..",
                    "com.moonligh.caseanalysis.conversation..",
                    "com.moonligh.caseanalysis.review..",
                    "com.moonligh.caseanalysis.material..")
            .because("platform-evaluation 不得依赖领域模块");
}
