package de.seuhd.campuscoffee.tests

import org.assertj.core.api.Assertions.assertThat
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.test.web.servlet.client.returnResult
import tools.jackson.databind.JsonNode

/**
 * The statuses that the OpenAPI definition of the server documents for each endpoint, and its texts. [read] fetches the
 * definition from `/v3/api-docs`, which the app serves only with `springdoc.api-docs.enabled=true`.
 *
 * @param statuses the documented statuses of each endpoint, such as 200 and 404 for `GET /api/users/{id}`
 * @param texts    each value of the definition that is a text, such as the summary of an endpoint
 */
class OpenApiDefinition(
    val statuses: Map<Endpoint, Set<Int>>,
    val texts: List<Text>
) {
    /** An endpoint of the definition: an HTTP method, such as `GET`, and a path template, such as `/api/users/{id}`. */
    data class Endpoint(
        val method: String,
        val path: String
    ) {
        private val pattern = Regex(path.split(PATH_VARIABLE).joinToString("[^/]+") { Regex.escape(it) })

        fun matches(
            method: String,
            path: String
        ): Boolean = method == this.method && pattern.matches(path)

        override fun toString() = "$method $path"
    }

    /**
     * A text of the definition.
     *
     * @param parent the keys of the objects around the text, such as `paths`, `/api/users`, and `get`
     * @param key    the key of the text, such as `summary`
     */
    data class Text(
        val parent: List<String>,
        val key: String,
        val value: String
    )

    /**
     * Returns the endpoint that serves a request with [method] and [path], or null if the definition has none.
     *
     * @param method the HTTP method of the request, such as `GET`
     * @param path   the path of the request, such as `/api/users/not-a-uuid`
     */
    fun endpointOf(
        method: String,
        path: String
    ): Endpoint? =
        statuses.keys.filter { it.matches(method, path) }.minByOrNull { PATH_VARIABLE.findAll(it.path).count() }

    companion object {
        private val PATH_VARIABLE = Regex("\\{[^/]+}")

        /**
         * Fetches the OpenAPI definition of the server of [client]. Fails the test unless the server returns 200 OK
         * with at least one endpoint, because the error body of a 404 has no paths and reads as an empty definition.
         *
         * @param client the client of the server under test (see [SystemTestUtils.clientFor])
         */
        fun read(client: RestTestClient): OpenApiDefinition {
            val bytes =
                client
                    .get()
                    .uri("/v3/api-docs")
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus()
                    .isOk
                    .returnResult<ByteArray>()
                    .responseBody
            val definition = STRICT_JSON_MAPPER.readTree(checkNotNull(bytes))
            val statuses =
                definition
                    .path("paths")
                    .properties()
                    .flatMap { (path, operations) ->
                        operations.properties().map { (method, operation) ->
                            Endpoint(method.uppercase(), path) to
                                operation
                                    .path("responses")
                                    .propertyNames()
                                    .mapNotNull { it.toIntOrNull() }
                                    .toSet()
                        }
                    }.toMap()
            assertThat(statuses).`as`("the endpoints of the OpenAPI definition").isNotEmpty()
            return OpenApiDefinition(statuses, textsOf(definition, emptyList()))
        }

        private fun textsOf(
            node: JsonNode,
            parent: List<String>
        ): List<Text> =
            node.properties().flatMap { (key, value) ->
                if (value.isString) listOf(Text(parent, key, value.stringValue())) else textsOf(value, parent + key)
            } + if (node.isArray) node.values().flatMap { textsOf(it, parent) } else emptyList()
    }
}
