package de.seuhd.campuscoffee.tests.system

import de.seuhd.campuscoffee.tests.ObservedStatuses
import de.seuhd.campuscoffee.tests.OpenApiDefinition
import de.seuhd.campuscoffee.tests.OpenApiDefinition.Endpoint
import de.seuhd.campuscoffee.tests.OpenApiDefinition.Text
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.springframework.test.context.TestPropertySource

/**
 * Compares the OpenAPI definition with the statuses that the other tests received ([ObservedStatuses]). The class runs
 * after the other test classes of JUnit Jupiter (`junit-platform.properties`), so run it with the other system tests.
 * `ErrorResponsesCustomizer` documents each of [RULE_STATUSES] on every endpoint to which its rule applies, so one test
 * of the status suffices. Every other documented status needs a test of its endpoint or an entry in [NOT_YET_TESTED].
 * The class also checks the texts of the definition against the limits of ADR 018.
 */
@Order(Int.MAX_VALUE)
@TestPropertySource(properties = ["springdoc.api-docs.enabled=true"])
class OpenApiDefinitionSystemTests : AbstractSystemTest() {
    private val definition by lazy { OpenApiDefinition.read(client) }

    private fun observed(): Set<Pair<Endpoint, Int>> =
        ObservedStatuses
            .all()
            .mapNotNull { response ->
                definition.endpointOf(response.method, response.path)?.let { it to response.status }
            }.toSet()

    @Test
    fun `the OpenAPI definition documents every status that the tests observe`() {
        val observed = observed()
        val undocumented =
            observed.filter { (val endpoint = first, val status = second) ->
                status !in definition.statuses.getValue(endpoint)
            }

        assertThat(observed).`as`("statuses of documented endpoints that the tests observed").isNotEmpty()
        assertThat(undocumented).`as`("observed statuses that the OpenAPI definition does not document").isEmpty()
    }

    @Test
    fun `the tests observe every status that the OpenAPI definition documents`() {
        val observed = observed()
        val documented = definition.statuses.flatMap { entry -> entry.value.map { entry.key to it } }

        val untested =
            documented.filterNot { (val endpoint = first, val status = second) ->
                (endpoint to status) in observed ||
                    (endpoint to status) in NOT_YET_TESTED ||
                    (status in RULE_STATUSES && observed.any { it.second == status })
            }

        assertThat(untested).`as`("documented statuses that no test of this run observed").isEmpty()
    }

    @Test
    fun `each summary and each title of the OpenAPI definition has at most 60 characters`() {
        val checked = definition.texts.filter { it.key == "summary" || it.key == "title" }

        assertThat(checked).isNotEmpty.allMatch { it.value.length <= 60 }
    }

    @Test
    fun `each summary of the OpenAPI definition has one sentence`() {
        val checked = definition.texts.filter { it.key == "summary" }

        assertThat(checked).isNotEmpty.noneMatch { Regex("""[.!?]\s+[A-Z]""").containsMatchIn(it.value) }
    }

    @Test
    fun `the description of the API and of each endpoint has at most 360 characters`() {
        val checked = definition.texts.filter { it.key == "description" && it.describesTheApiOrAnEndpoint() }

        assertThat(checked).isNotEmpty.allMatch { it.value.length <= 360 }
    }

    @Test
    fun `each other description of the OpenAPI definition has at most 120 characters`() {
        val checked = definition.texts.filter { it.key == "description" && !it.describesTheApiOrAnEndpoint() }

        assertThat(checked).isNotEmpty.allMatch { it.value.length <= 120 }
    }

    private fun Text.describesTheApiOrAnEndpoint() =
        parent == listOf("info") || (parent.first() == "paths" && parent.size == ENDPOINT_DEPTH)

    private companion object {
        /** The keys around a text of an endpoint: `paths`, the path, and the HTTP method. */
        const val ENDPOINT_DEPTH = 3

        /** The statuses that `ErrorResponsesCustomizer` derives from a rule of the api module, not from the domain. */
        val RULE_STATUSES = setOf(400, 401, 406, 415, 500)

        /** The documented statuses without a test. */
        val NOT_YET_TESTED = emptyList<Pair<Endpoint, Int>>()
    }
}
