package de.seuhd.campuscoffee.tests.system

import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.tests.ConsumptionJson
import de.seuhd.campuscoffee.tests.ErrorJson
import de.seuhd.campuscoffee.tests.Response
import de.seuhd.campuscoffee.tests.SystemTestUtils.ACTING_USER_HEADER
import de.seuhd.campuscoffee.tests.SystemTestUtils.ADMIN_LOGIN_NAME
import de.seuhd.campuscoffee.tests.parseUtc
import de.seuhd.campuscoffee.tests.toResponse
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.assertj.core.data.TemporalUnitOffset
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.client.returnResult
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * The system tests for the [ErrorJson] body. For a domain exception, the error code is the class name of the exception.
 * For an error that Spring MVC or the firewall reports, the error code is the reason phrase of the status without
 * spaces, such as `NotFound`. One test sends a request without an acting user to each endpoint whose controller
 * function has no annotation `OpenEndpoint`, and expects 401 (ADR-011).
 */
class ErrorResponseSystemTests : AbstractSystemTest() {
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private lateinit var handlerMapping: RequestMappingHandlerMapping

    private fun get(path: String): Response<ErrorJson> =
        client
            .get()
            .uri(path)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .toResponse()

    @Test
    fun `getting an unknown user returns 404 Not Found with the error code, the status, the path, and the timestamp`() {
        val response = userRequests.retrieveById(UUID.fromString("00000000-0000-0000-0000-000000000001"))

        assertThat(response.status).isEqualTo(404)
        val error = response.error
        assertThat(error.errorCode).isEqualTo("NotFoundException")
        assertThat(error.statusCode).isEqualTo(404)
        assertThat(error.statusMessage).isEqualTo("Not Found")
        assertThat(error.path).isEqualTo("/api/users/00000000-0000-0000-0000-000000000001")
        assertThat(parseUtc(error.timestamp)).isCloseTo(LocalDateTime.now(ZoneOffset.UTC), byLessThanOneMinute)
    }

    @Test
    fun `requesting an unknown path returns 404 Not Found with the error code NotFound`() {
        val response = get("/api/unknown")

        assertThat(response.status).isEqualTo(404)
        assertThat(response.error.errorCode).isEqualTo("NotFound")
    }

    @Test
    fun `a HEAD request for the corrections without the acting user header returns 401 Unauthorized`() {
        // ADR-011 HEAD needs an acting user wherever GET needs one
        client
            .head()
            .uri("/api/users/{userId}/consumption/corrections", userFixture("maxmustermann").persistedId)
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    // ADR-007 the test names OpenEndpoint and the package of the controllers as text, not as classes of the api module
    private fun endpointsWithoutOpenEndpoint(): List<Pair<HttpMethod, String>> =
        handlerMapping.handlerMethods
            .filterValues { function ->
                function.beanType.packageName.startsWith(CONTROLLER_PACKAGE) &&
                    function.method.annotations.none { it.annotationClass.qualifiedName == OPEN_ENDPOINT }
            }.keys
            .flatMap { mapping ->
                mapping.methodsCondition.methods.flatMap { method ->
                    mapping.patternValues.map { pattern -> HttpMethod.valueOf(method.name) to pattern }
                }
            }

    private fun statusWithoutActingUser(
        method: HttpMethod,
        path: String
    ): Int =
        client
            .method(method)
            .uri(path)
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .returnResult<ByteArray>()
            .status
            .value()

    @Test
    fun `every endpoint without OpenEndpoint returns 401 Unauthorized to a request without the acting user header`() {
        val userId = userFixture("maxmustermann").persistedId.toString()

        val statuses =
            endpointsWithoutOpenEndpoint().associate { (val method = first, val pattern = second) ->
                "$method $pattern" to statusWithoutActingUser(method, pattern.replace(PATH_VARIABLE, userId))
            }

        assertThat(statuses.keys)
            .`as`("endpoints of both controllers")
            .contains("POST /api/users", "PUT /api/users/{userId}/consumption")
        assertThat(statuses.filterValues { it != 401 }).`as`("endpoints without a 401").isEmpty()
    }

    @Test
    fun `a HEAD request for the users without the acting user header returns 200 OK`() {
        client
            .head()
            .uri("/api/users")
            .exchange()
            .expectStatus()
            .isOk
    }

    @Test
    fun `an error response has the content type application json with the charset UTF-8`() {
        val response = get("/api/unknown")

        assertThat(response.headers.contentType)
            .isEqualTo(MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8))
    }

    @Test
    fun `posting a text as the delta returns 400 Bad Request without the text in the message`() {
        val userId = userFixture("maxmustermann").persistedId

        val response = consumptionRequests.applyDelta(userId, mapOf("delta" to "one coffee"))

        assertThat(response.status).isEqualTo(400)
        assertThat(response.error.errorCode).isEqualTo("BadRequest")
        assertThat(response.error.message).doesNotContain("one coffee")
    }

    @ParameterizedTest
    @ValueSource(strings = ["{", "[]"])
    fun `posting a body that is not a JSON object returns 400 Bad Request`(body: String) {
        val response: Response<ErrorJson> =
            client
                .post()
                .uri("/api/users/{userId}/consumption", userFixture("maxmustermann").persistedId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .toResponse()

        assertThat(response.status).isEqualTo(400)
        assertThat(response.error.errorCode).isEqualTo("BadRequest")
    }

    @Test
    fun `requesting a path with a semicolon returns 400 Bad Request without the path in the message`() {
        val response = get("/api/users;x=1")

        assertThat(response.status).isEqualTo(400)
        assertThat(response.error.errorCode).isEqualTo("BadRequest")
        assertThat(response.error.path).isEqualTo("/api/users;x=1")
        assertThat(response.error.message).doesNotContain(";")
    }

    @Test
    fun `creating a user with a YAML request body returns 415 Unsupported Media Type`() {
        val usersBefore = userRequests.retrieveAll().body

        val response: Response<ErrorJson> =
            client
                .post()
                .uri("/api/users")
                .contentType(YAML)
                .accept(MediaType.APPLICATION_JSON)
                .header(ACTING_USER_HEADER, ADMIN_LOGIN_NAME)
                .body(
                    """
                    loginName: yaml_user
                    emailAddress: yaml.user@example.com
                    firstName: Yaml
                    lastName: User
                    """.trimIndent()
                ).exchange()
                .toResponse()

        assertThat(response.status).isEqualTo(415)
        assertThat(response.error.errorCode).isEqualTo("UnsupportedMediaType")
        assertThat(userRequests.retrieveAll().body).isEqualTo(usersBefore)
    }

    @Test
    fun `creating a user with a wildcard Content-Type returns 415 Unsupported Media Type`() {
        val usersBefore = userRequests.retrieveAll().body

        for (contentType in listOf("*/*", "application/*", "application/*+json", "*/*;charset=utf-8")) {
            val response: Response<ErrorJson> =
                client
                    .post()
                    .uri("/api/users")
                    .header(HttpHeaders.CONTENT_TYPE, contentType)
                    .accept(MediaType.APPLICATION_JSON)
                    .header(ACTING_USER_HEADER, ADMIN_LOGIN_NAME)
                    .body(WILDCARD_USER)
                    .exchange()
                    .toResponse()

            assertThat(response.status).`as`(contentType).isEqualTo(415)
            assertThat(response.error.errorCode).`as`(contentType).isEqualTo("UnsupportedMediaType")
        }
        assertThat(userRequests.retrieveAll().body).isEqualTo(usersBefore)
    }

    @Test
    fun `getting the users with the Accept header for YAML returns 406 Not Acceptable`() {
        val response: Response<ErrorJson> =
            client
                .get()
                .uri("/api/users")
                .accept(YAML)
                .exchange()
                .toResponse()

        assertThat(response.status).isEqualTo(406)
        assertThat(response.error.errorCode).isEqualTo("NotAcceptable")
    }

    private fun sendAcceptingText(
        method: HttpMethod,
        path: String,
        body: String?
    ): Response<ErrorJson> =
        client
            .method(method)
            .uri(path)
            .accept(MediaType.TEXT_PLAIN)
            .header(ACTING_USER_HEADER, ADMIN_LOGIN_NAME)
            .contentType(MediaType.APPLICATION_JSON)
            .apply { body?.let { body(it) } }
            .exchange()
            .toResponse()

    @Test
    fun `creating a user with the Accept header for text returns 406 Not Acceptable`() {
        val usersBefore = userRequests.retrieveAll().body

        val response = sendAcceptingText(HttpMethod.POST, "/api/users", WILDCARD_USER)

        assertThat(response.status).isEqualTo(406)
        assertThat(userRequests.retrieveAll().body).isEqualTo(usersBefore)
    }

    @Test
    fun `adding a coffee with the Accept header for text returns 406 Not Acceptable`() {
        val userId = userFixture("maxmustermann").persistedId

        val response = sendAcceptingText(HttpMethod.POST, "/api/users/$userId/consumption", """{"delta":1}""")

        assertThat(response.status).isEqualTo(406)
        assertThat(consumptionRequests.retrieveConsumption(userId).body.count).isZero()
    }

    @Test
    fun `undoing a coffee with the Accept header for text returns 406 Not Acceptable`() {
        val userId = userFixture("maxmustermann").persistedId
        consumptionRequests.addCoffee(userId).requireStatus(200)

        val response = sendAcceptingText(HttpMethod.POST, "/api/users/$userId/consumption/undo", null)

        assertThat(response.status).isEqualTo(406)
        assertThat(consumptionRequests.retrieveConsumption(userId).body.count).isEqualTo(1)
    }

    @Test
    fun `correcting a coffee count with the Accept header for text returns 406 Not Acceptable`() {
        val userId = userFixture("maxmustermann").persistedId

        val response =
            sendAcceptingText(HttpMethod.PUT, "/api/users/$userId/consumption", """{"total":2,"note":"Two coffees"}""")

        assertThat(response.status).isEqualTo(406)
        assertThat(consumptionRequests.retrieveConsumption(userId).body.count).isZero()
    }

    private fun sendForm(
        method: HttpMethod,
        userId: UUID,
        actingUser: String?
    ): Response<ErrorJson> =
        client
            .method(method)
            .uri("/api/users/{userId}/consumption", userId)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .headers { headers -> actingUser?.let { headers.set(ACTING_USER_HEADER, it) } }
            .body("a=%ZZ")
            .exchange()
            .toResponse()

    @Test
    fun `posting a form body that the server cannot decode returns 400 Bad Request`() {
        val response = sendForm(HttpMethod.POST, userFixture("maxmustermann").persistedId, ADMIN_LOGIN_NAME)

        assertThat(response.status).isEqualTo(400)
        assertThat(response.error.errorCode).isEqualTo("BadRequest")
    }

    @Test
    fun `correcting a coffee count with a form body and without the acting user header returns 401 Unauthorized`() {
        val response = sendForm(HttpMethod.PUT, userFixture("maxmustermann").persistedId, null)

        assertThat(response.status).isEqualTo(401)
        assertThat(response.error.errorCode).isEqualTo("Unauthorized")
    }

    @Test
    fun `undoing a coffee with a multipart body without a boundary returns 200 OK`() {
        val userId = userFixture("maxmustermann").persistedId
        consumptionRequests.addCoffee(userId).requireStatus(200)

        val response: Response<ConsumptionJson> =
            client
                .post()
                .uri("/api/users/{userId}/consumption/undo", userId)
                .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data")
                .body("x")
                .exchange()
                .toResponse()

        assertThat(response.status).isEqualTo(200)
        assertThat(response.body.count).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["application/json", "text/html,application/xhtml+xml,*/*;q=0.8"])
    fun `a direct request to the error page returns 404 Not Found with the error code NotFound`(accept: String) {
        val response: Response<ErrorJson> =
            client
                .get()
                .uri("/error")
                .header(HttpHeaders.ACCEPT, accept)
                .exchange()
                .toResponse()

        assertThat(response.status).isEqualTo(404)
        assertThat(response.error.errorCode).isEqualTo("NotFound")
    }

    private companion object {
        const val CONTROLLER_PACKAGE = "de.seuhd.campuscoffee.api.controller"
        const val OPEN_ENDPOINT = "de.seuhd.campuscoffee.api.security.OpenEndpoint"

        /** A variable of a path pattern, such as `{userId}`. */
        val PATH_VARIABLE = Regex("\\{[^}]+}")

        const val WILDCARD_USER =
            """{"loginName":"wildcard_user","emailAddress":"w@example.com","firstName":"W","lastName":"U"}"""

        /** The media type of a YAML body, which the API neither reads nor writes. */
        val YAML: MediaType = MediaType.parseMediaType("application/yaml")

        /** The tolerance for comparing the UTC timestamp of an error response with the current UTC time. */
        val byLessThanOneMinute: TemporalUnitOffset = within(1, ChronoUnit.MINUTES)
    }
}
