package de.seuhd.campuscoffee

import info.solidsoft.gradle.pitest.PitestPluginExtension
import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    id("info.solidsoft.pitest")
}

val libs = the<VersionCatalogsExtension>().named("libs")

configure<PitestPluginExtension> {
    pitestVersion.set(libs.findVersion("pitest-tool").get().requiredVersion)
    junit5PluginVersion.set(libs.findVersion("pitest-junit5").get().requiredVersion)
    targetTests.set(listOf("de.seuhd.campuscoffee.*"))
    outputFormats.set(listOf("HTML", "XML"))
    timestampedReports.set(false)
    failWhenNoMutations.set(false)
    // ADR-010 the classes of the mutation tests, and ADR-028 their minimums for 54 mutants
    targetClasses.set(listOf("de.seuhd.campuscoffee.domain.implementation.*"))
    avoidCallsTo.set(setOf("kotlin.jvm.internal"))
    mutationThreshold.set(94)
    testStrengthThreshold.set(94)
    // ADR-014 class data sharing off for the Mockito agent
    jvmArgs.set(listOf("-XX:+EnableDynamicAgentLoading", "-Xshare:off", "--sun-misc-unsafe-memory-access=allow"))
}
