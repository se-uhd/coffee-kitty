package de.seuhd.campuscoffee.tests

import de.seuhd.campuscoffee.tests.SystemTestUtils.ACTING_USER_HEADER
import de.seuhd.campuscoffee.tests.SystemTestUtils.ADMIN_LOGIN_NAME
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.client.RestTestClient
import java.util.UUID

/**
 * The requests for deposits and balances, so that a step definition or a system test does not have to build an HTTP
 * request. Each function takes the id of a user, which `ConsumptionRequests.userId` looks up for a login name.
 *
 * Coffee Kitty has no endpoints for the deposits (FR-4) and the balances (FR-15 and FR-16) yet, and every request gets
 * a 404. The functions use the paths and the fields below. They read only the field `balanceCents` of a response, so
 * they do not depend on the other fields that an implementation returns.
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
    ): Int =
        client
            .post()
            .uri("/api/kitty/deposit")
            .header(ACTING_USER_HEADER, actingUser)
            .contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("userId" to userId, "amountCents" to amountCents, "note" to note))
            .exchange()
            .toResponse<Map<String, Any?>>()
            .status

    /**
     * Returns the balance of the user with [userId] in euro cents, the field `balanceCents` of the response to
     * `GET /api/users/{userId}/balance` (FR-15). The balance is 0 for a user without a deposit. The admin
     * [ADMIN_LOGIN_NAME] reads it.
     *
     * @param userId the id of the user
     */
    fun balanceCents(userId: UUID): Long = readBalance("/api/users/$userId/balance")

    /**
     * Returns the kitty balance in euro cents, the field `balanceCents` of the response to `GET /api/kitty/balance`
     * (FR-16). The kitty balance is 0 before the first deposit. The admin [ADMIN_LOGIN_NAME] reads it.
     */
    fun kittyBalanceCents(): Long = readBalance("/api/kitty/balance")

    private fun readBalance(path: String): Long {
        val response =
            client
                .get()
                .uri(path)
                .header(ACTING_USER_HEADER, ADMIN_LOGIN_NAME)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .toResponse<Map<String, Any?>>()
        response.requireStatus(200)
        return (response.body.getValue("balanceCents") as Number).toLong()
    }
}
