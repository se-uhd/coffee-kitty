package de.seuhd.campuscoffee

import dev.detekt.gradle.Detekt
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    base
    id("org.jlleitschuh.gradle.ktlint")
    id("dev.detekt")
}

val libs = the<VersionCatalogsExtension>().named("libs")

configure<KtlintExtension> {
    version.set(libs.findVersion("ktlint-tool").get().requiredVersion)
}

// ADR-014 ktlint runs on the Kotlin of ktlint-kotlin
configurations.matching { it.name.startsWith("ktlint") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion(libs.findVersion("ktlint-kotlin").get().requiredVersion)
        }
    }
}
val repository = layout.projectDirectory
val outsideTheRepository =
    listOf("**/build/**", "**/.gradle/**", ".git/**", ".claude/worktrees/**", "**/node_modules/**")

// ADR-013 the checks of the changelog, the ADRs, and the tests come from the command line of code-slop
val codeSlop = the<VersionCatalogsExtension>().named("codeSlop")
val codeSlopCli = configurations.create("codeSlopCli") { isCanBeConsumed = false }
dependencies { codeSlopCli(codeSlop.findLibrary("cli").get()) }

val markdownStructure =
    tasks.register<CodeSlopTask>("markdownStructure") {
        group = "verification"
        description = "Fails when CHANGELOG.md breaks Keep a Changelog or when an ADR breaks doc/adr/template.md."
        classpath.from(codeSlopCli)
        arguments.set(listOf("check-markdown"))
        header.set("The changelog or an ADR breaks a rule of .claude/code-slop/rules/markdown.toml:")
        checkedFiles.from(fileTree(repository) { include("CHANGELOG.md", "doc/adr/*.md", "code-slop.toml") })
        root.set(repository)
    }

// ADR-031 mise runs both linters in the versions of mise.toml
val markdownLineLength =
    tasks.register<Exec>("markdownLineLength") {
        group = "verification"
        description = "Fails when a line of a Markdown file is longer than .markdownlint-cli2.yaml allows."
        commandLine("mise", "exec", "--", "markdownlint-cli2")
    }
val markdownWordLimits =
    tasks.register<Exec>("markdownWordLimits") {
        group = "verification"
        description = "Fails when a Markdown file has more words than config/markdown/word-limits.ini allows."
        commandLine("mise", "exec", "--", "vale", "--config", "config/markdown/word-limits.ini")
        args("CHANGELOG.md", "CLAUDE.md", "AGENTS.md", "README.md", "GLOSSARY.md", "models/README.md")
        args(".claude/rules", "requirements", "doc/adr")
    }

configurations.matching { it.name.startsWith("detekt") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion(libs.findVersion("detekt-kotlin").get().requiredVersion)
        }
    }
}

val modules = listOf("domain", "api", "data", "application", "models", "coverage")

// ADR-023 the modules check their own sources, and this task checks the rest of the Kotlin files
val detektBuildLogic =
    tasks.register<Detekt>("detektBuildLogic") {
        group = "verification"
        description = "Applies detekt with config/detekt/detekt.yml to build-logic and the Gradle scripts."
        setSource(
            listOf(
                fileTree(repository.dir("build-logic")) {
                    include("**/*.kt", "**/*.kts")
                    exclude("**/build/**", "**/.gradle/**")
                },
                fileTree(repository) { include("*.kts") }
            ) + modules.map { module -> fileTree(repository.dir(module)) { include("*.kts") } }
        )
        config.setFrom(repository.file("config/detekt/detekt.yml"))
        buildUponDefaultConfig.set(true)
        // ADR-023 LineComment looks up the number of each pointer in the file names of doc/adr
        inputs
            .files(fileTree(repository.dir("doc/adr")) { include("*.md") })
            .withPropertyName("adrs")
            .withPathSensitivity(PathSensitivity.NAME_ONLY)
    }

// ADR-013 the scanner of code-slop checks the tests
val scanTests =
    tasks.register<CodeSlopTask>("scanTests") {
        group = "verification"
        description = "Fails when a test breaks a rule of code-slop."
        classpath.from(codeSlopCli)
        arguments.set(listOf("scan-tests"))
        header.set("Tests break rules of code-slop, which .claude/code-slop/rules/tests.toml explains:")
        checkedFiles.from(
            fileTree(repository) {
                include("*/src/test/**", "*/src/testFixtures/**", "code-slop.toml")
                exclude(outsideTheRepository)
            }
        )
        root.set(repository)
    }

val rules = fileTree(repository) { include(".claude/rules/*.md") }

tasks.register<RuleIndexTask>("ruleIndex") {
    group = "documentation"
    description = "Writes the lists of the rule files in CLAUDE.md and AGENTS.md from the front matter of the rules."
    ruleFiles.from(rules)
    root.set(repository)
    verify.set(false)
}

val ruleIndexCheck =
    tasks.register<RuleIndexTask>("ruleIndexCheck") {
        group = "verification"
        description = "Fails when a list of the rule files in CLAUDE.md or AGENTS.md differs from the rules."
        ruleFiles.from(rules)
        root.set(repository)
        verify.set(true)
    }

tasks.named("check") {
    dependsOn(
        markdownStructure,
        markdownLineLength,
        markdownWordLimits,
        detektBuildLogic,
        ruleIndexCheck,
        scanTests
    )
}
