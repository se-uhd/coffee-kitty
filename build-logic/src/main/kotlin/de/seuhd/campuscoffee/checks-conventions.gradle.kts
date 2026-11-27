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

// ADR-013 the checks of the Markdown files come from the command line of code-slop
val codeSlop = the<VersionCatalogsExtension>().named("codeSlop")
val codeSlopCli = configurations.create("codeSlopCli") { isCanBeConsumed = false }
dependencies { codeSlopCli(codeSlop.findLibrary("cli").get()) }
val markdownFiles =
    fileTree(repository) {
        include("**/*.md", ".claude/code-slop/code-slop.toml", "config/markdown/limits.yml")
        exclude(outsideTheRepository + ".idea/**")
    }

val markdownLimits =
    tasks.register<CodeSlopTask>("markdownLimits") {
        group = "verification"
        description = "Fails when a Markdown file breaks a limit of config/markdown/limits.yml or no entry lists it."
        classpath.from(codeSlopCli)
        arguments.set(listOf("check-markdown"))
        header.set("Markdown files break the limits of config/markdown/limits.yml:")
        ignoreViolations.set(false)
        checkedFiles.from(markdownFiles)
        root.set(repository)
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

// ADR-013 the scanner of code-slop tolerates the findings of .claude/code-slop/baseline.tsv, which may only shrink
val scanTests =
    tasks.register<CodeSlopTask>("scanTests") {
        group = "verification"
        description = "Fails when a test breaks a rule of code-slop that .claude/code-slop/baseline.tsv does not list."
        classpath.from(codeSlopCli)
        arguments.set(listOf("scan-tests"))
        header.set("Tests break the rules of .claude/skills/review-tests/SKILL.md:")
        ignoreViolations.set(false)
        checkedFiles.from(
            fileTree(repository) {
                include("*/src/test/**", "*/src/testFixtures/**", ".claude/code-slop/*")
                exclude(outsideTheRepository)
            }
        )
        root.set(repository)
    }

// ADR-013 the copies of code-slop in .claude/, .codex/, and .pi/ match the version of mise.toml
val vendorCheck =
    tasks.register<CodeSlopTask>("vendorCheck") {
        group = "verification"
        description = "Fails when a copy of code-slop differs from the version in mise.toml."
        classpath.from(codeSlopCli)
        arguments.set(listOf("vendor", "--check"))
        header.set("The copies of code-slop differ from the version in mise.toml:")
        ignoreViolations.set(false)
        checkedFiles.from(fileTree(repository) { include(".claude/**", ".codex/**", ".pi/**") })
        root.set(repository)
    }

tasks.register<CodeSlopTask>("ruleIndex") {
    group = "documentation"
    description = "Writes the lists of the rule files in CLAUDE.md and AGENTS.md from the front matter of the rules."
    classpath.from(codeSlopCli)
    arguments.set(listOf("check-markdown", "--fix"))
    header.set("")
    ignoreViolations.set(true)
    checkedFiles.from(markdownFiles)
    root.set(repository)
}

// ADR-013 check-markdown reports a stale list of the rule files with the limits
val ruleIndexCheck =
    tasks.register("ruleIndexCheck") {
        group = "verification"
        description = "Fails when a list of the rule files in CLAUDE.md or AGENTS.md differs from the rules."
        dependsOn(markdownLimits)
    }

tasks.named("check") {
    dependsOn(markdownLimits, detektBuildLogic, ruleIndexCheck, scanTests, vendorCheck)
}
