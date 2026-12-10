package de.seuhd.campuscoffee.tests

import de.seuhd.campuscoffee.tests.SystemTestUtils.ACTING_USER_HEADER
import de.seuhd.campuscoffee.tests.SystemTestUtils.ADMIN_LOGIN_NAME
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.client.RestTestClient
import java.util.UUID

/**
 * The requests for deposits and balances (FR-4, FR-10, FR-15, and FR-16) of the step definitions and the system tests.
 * Each function takes the id of a user, which `ConsumptionRequests.userId` looks up for a login name.
 *
 * [postDeposit], [retrieveBalance], and [retrieveKittyBalance] return the [Response] with the status code, the headers,
 * and the body or the error response. [recordDeposit], [balanceCents], and [kittyBalanceCents] return only the status
 * code or the balance in euro cents, for a step definition or a test that checks nothing else.
 *
 * Every request body is a map with the JSON field names and never a DTO of the api module (see [ConsumptionRequests]).
 *
 * @param client the client of the server under test (see [SystemTestUtils.clientFor])
 */
class KittyRequests(
    private val client: RestTestClient
) {
    /**
     * Sends `POST /api/kitty/deposit` with `{ "userId", "amountCents", "note" }` to record a deposit and returns the
     * status code (FR-4).
     *
     * @param actingUser  the login name of the acting user, who has to be an admin
     * @param userId      the id of the user who paid the deposit
     * @param amountCents the amount of the deposit in euro cents
     * @param note        the note, or null to record a deposit without a note
     */
    fun recordDeposit(
        actingUser: String,
        userId: UUID,
        amountCents: Long,
        note: String? = null
    ): Int = postDeposit(mapOf("userId" to userId, "amountCents" to amountCents, "note" to note), actingUser).status

    /**
     * Sends [body], which holds the user, the amount, and the note, to record a deposit (FR-4). By default, the admin
     * [ADMIN_LOGIN_NAME] is the acting user.
     *
     * @param body       the request body, such as `mapOf("userId" to userId)` for a body without an amount
     * @param actingUser the login name of the acting user, or null to send the request without an acting user
     */
    fun postDeposit(
        body: Map<String, Any?>,
        actingUser: String? = ADMIN_LOGIN_NAME
    ): Response<PaymentJson> =
        client
            .post()
            .uri("/api/kitty/deposit")
            .contentType(MediaType.APPLICATION_JSON)
            .headers { headers -> actingUser?.let { headers.set(ACTING_USER_HEADER, it) } }
            .body(body)
            .exchange()
            .toResponse()

    /**
     * Returns the balance of the user with [userId] in euro cents, the field `balanceCents` of the response to
     * `GET /api/users/{userId}/balance` (FR-15). The balance is 0 for a user without a deposit. The admin
     * [ADMIN_LOGIN_NAME] reads it.
     *
     * @param userId the id of the user
     */
    fun balanceCents(userId: UUID): Long {
        val response = retrieveBalance(userId)
        response.requireStatus(200)
        return response.body.balanceCents
    }

    /**
     * Reads the balance of the user with [userId]. By default, the admin [ADMIN_LOGIN_NAME] is the acting user.
     *
     * @param userId     the id of the user
     * @param actingUser the login name of the acting user, or null to send the request without an acting user
     */
    fun retrieveBalance(
        userId: UUID,
        actingUser: String? = ADMIN_LOGIN_NAME
    ): Response<UserBalanceJson> =
        client
            .get()
            .uri("/api/users/{userId}/balance", userId)
            .accept(MediaType.APPLICATION_JSON)
            .headers { headers -> actingUser?.let { headers.set(ACTING_USER_HEADER, it) } }
            .exchange()
            .toResponse()

    /**
     * Returns the kitty balance in euro cents, the field `balanceCents` of the response to `GET /api/kitty/balance`
     * (FR-16). The kitty balance is 0 before the first deposit. The admin [ADMIN_LOGIN_NAME] reads it.
     */
    fun kittyBalanceCents(): Long {
        val response = retrieveKittyBalance()
        response.requireStatus(200)
        return response.body.balanceCents
    }

    /**
     * Reads the kitty balance. By default, the admin [ADMIN_LOGIN_NAME] is the acting user.
     *
     * @param actingUser the login name of the acting user, or null to send the request without an acting user
     */
    fun retrieveKittyBalance(actingUser: String? = ADMIN_LOGIN_NAME): Response<KittyBalanceJson> =
        client
            .get()
            .uri("/api/kitty/balance")
            .accept(MediaType.APPLICATION_JSON)
            .headers { headers -> actingUser?.let { headers.set(ACTING_USER_HEADER, it) } }
            .exchange()
            .toResponse()
}
