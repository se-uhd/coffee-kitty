package de.seuhd.campuscoffee.data

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

/**
 * The tests of the versions of the database libraries. Spring Boot 4.2.0 managed versions with security advisories,
 * and the tests fail when a later version of Spring Boot brings back a version older than the fix.
 */
class LibraryVersionsTest {
    @ParameterizedTest
    @CsvSource("org.postgresql.Driver, 42.7.15", "org.hibernate.Version, 7.4.17")
    fun `a database library has the version that fixes its advisories or a newer one`(
        className: String,
        fixedVersion: String
    ) {
        val version = Class.forName(className).`package`.implementationVersion

        val comparison =
            version
                .numbers()
                .zip(fixedVersion.numbers())
                .map { (actual, fixed) -> actual.compareTo(fixed) }
                .firstOrNull { it != 0 } ?: 0
        assertThat(comparison).`as`("the version $version of $className").isNotNegative()
    }

    private fun String.numbers(): List<Int> = split(".").mapNotNull { it.toIntOrNull() }
}
