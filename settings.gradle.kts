pluginManagement {
    includeBuild("build-logic")
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

// ADR-012 the jars of code-slop come from a GitHub release, and Gradle checks their checksums
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        exclusiveContent {
            forRepository {
                ivy {
                    name = "code-slop releases"
                    url =
                        uri(
                            providers
                                .gradleProperty("codeSlopReleases")
                                .getOrElse("https://github.com/se-uhd/code-slop-skill/releases/download")
                        )
                    // ADR-012 the classifier keeps a request of the IDE for a sources jar from getting the jar itself
                    patternLayout { artifact("[revision]/[artifact]-[revision](-[classifier]).[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeGroup("de.seuhd.codeslop") }
        }
    }
}

// ADR-012 one pin of code-slop: the version of http:code-slop-cli in mise.toml, also for its other jars
val codeSlopPin = Regex("""^["']http:code-slop-cli["']\s*=\s*\{\s*version\s*=\s*["']([^"']+)["']""")
val codeSlopVersion =
    file("mise.toml").readLines().firstNotNullOfOrNull { codeSlopPin.find(it)?.groupValues?.get(1) }
        ?: error("mise.toml pins no version of http:code-slop-cli")
dependencyResolutionManagement {
    versionCatalogs {
        create("codeSlop") {
            library("cli", "de.seuhd.codeslop", "code-slop-cli").version(codeSlopVersion)
            library("detekt", "de.seuhd.codeslop", "code-slop-detekt").version(codeSlopVersion)
            library("models", "de.seuhd.codeslop", "code-slop-models").version(codeSlopVersion)
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "coffee-kitty"

include("domain", "api", "data", "application", "coverage")

// ADR-012 The models are optional, and gradle -Pmodels includes them.
if (providers.gradleProperty("models").isPresent) {
    include("models")
}
