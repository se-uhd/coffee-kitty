package de.seuhd.campuscoffee.tests.system

import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.tests.KittyRequests
import de.seuhd.campuscoffee.tests.SystemTestUtils.ADMIN_LOGIN_NAME
import de.seuhd.campuscoffee.tests.SystemTestUtils.AUTHENTICATION_CHALLENGE
import de.seuhd.campuscoffee.tests.UserBalanceJson
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The system tests for recording a deposit and for reading the balance of a user and the kitty balance (FR-4 and
 * FR-10). The tests send their requests through [KittyRequests]. The admin `jane_doe` records the deposits for the user
 * fixture `maxmustermann`, unless a test sets another acting user or another user.
 */
class DepositSystemTests : AbstractSystemTest() {
    private fun userId(loginName: String = USER_LOGIN_NAME): UUID = userFixture(loginName).persistedId

    private fun balanceCents(): Long = kittyRequests.balanceCents(userId())

    private fun assertBalancesOfZero() {
        assertThat(balanceCents()).isZero()
        assertThat(kittyRequests.kittyBalanceCents()).isZero()
    }

    private fun recordDeposit(
        loginName: String,
        amountCents: Long
    ) {
        val status = kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, userId(loginName), amountCents)
        assertThat(status).isEqualTo(201)
    }

    private fun recordDepositsConcurrently(loginNames: List<String>) {
        val userIds = loginNames.map { userId(it) }
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(userIds.size)
        try {
            val statuses =
                userIds.map {
                    executor.submit<Int> {
                        start.await()
                        kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, it, 100)
                    }
                }
            start.countDown()

            assertThat(statuses.map { it.get(TIMEOUT_SECONDS, TimeUnit.SECONDS) }).containsOnly(201)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `recording a deposit returns 201 Created with the deposit`() {
        val response =
            kittyRequests.postDeposit(mapOf("userId" to userId(), "amountCents" to 1000, "note" to "Cash"))

        assertThat(response.status).isEqualTo(201)
        assertThat(response.body.userLoginName).isEqualTo(USER_LOGIN_NAME)
        assertThat(response.body.amountCents).isEqualTo(1000)
        assertThat(response.body.note).isEqualTo("Cash")
    }

    @Test
    fun `recording two deposits raises the balance of the user to their sum`() {
        recordDeposit(USER_LOGIN_NAME, 1000)
        assertThat(balanceCents()).isEqualTo(1000)

        recordDeposit(USER_LOGIN_NAME, 250)

        assertThat(balanceCents()).isEqualTo(1250)
    }

    @Test
    fun `recording deposits of two users raises the kitty balance to their sum`() {
        recordDeposit(USER_LOGIN_NAME, 1000)
        recordDeposit("student2023", 250)

        assertThat(kittyRequests.kittyBalanceCents()).isEqualTo(1250)
    }

    @ParameterizedTest
    @ValueSource(longs = [1, 100_000])
    fun `recording a deposit of 1 or 100,000 cents raises the balance`(cents: Long) {
        recordDeposit(USER_LOGIN_NAME, cents)

        assertThat(balanceCents()).isEqualTo(cents)
    }

    @ParameterizedTest
    @ValueSource(longs = [0, 100_001])
    fun `recording a deposit of 0 or 100,001 cents returns 400 Bad Request`(cents: Long) {
        val status = kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, userId(), cents)

        assertThat(status).isEqualTo(400)
        assertBalancesOfZero()
    }

    @ParameterizedTest
    @ValueSource(longs = [1000, 0])
    fun `recording a deposit as a user who is not an admin returns 403 Forbidden`(cents: Long) {
        val status = kittyRequests.recordDeposit(USER_LOGIN_NAME, userId(), cents)

        assertThat(status).isEqualTo(403)
        assertBalancesOfZero()
    }

    @Test
    fun `recording a deposit with a note of 500 characters raises the balance`() {
        val note = "x".repeat(500)

        val status = kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, userId(), 1000, note)

        assertThat(status).isEqualTo(201)
        assertThat(balanceCents()).isEqualTo(1000)
    }

    @Test
    fun `recording a deposit with a note of 501 characters returns 400 Bad Request`() {
        val note = "x".repeat(501)

        val status = kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, userId(), 1000, note)

        assertThat(status).isEqualTo(400)
        assertBalancesOfZero()
    }

    @Test
    fun `recording a deposit with an empty note returns 201 Created`() {
        assertThat(kittyRequests.recordDeposit(ADMIN_LOGIN_NAME, userId(), 1000, note = "")).isEqualTo(201)
    }

    @Test
    fun `recording a deposit without the acting user header returns 401 Unauthorized`() {
        val response =
            kittyRequests.postDeposit(mapOf("userId" to userId(), "amountCents" to 1000), actingUser = null)

        assertThat(response.status).isEqualTo(401)
        assertThat(response.headers.getFirst("WWW-Authenticate")).isEqualTo(AUTHENTICATION_CHALLENGE)
        assertBalancesOfZero()
    }

    @Test
    fun `recording a deposit for an unknown user returns 404 Not Found`() {
        val response = kittyRequests.postDeposit(mapOf("userId" to UUID.randomUUID(), "amountCents" to 1000))

        assertThat(response.status).isEqualTo(404)
        assertThat(response.error.errorCode).isEqualTo("NotFoundException")
        assertThat(kittyRequests.kittyBalanceCents()).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["userId", "amountCents"])
    fun `recording a deposit without the user or the amount returns 400 Bad Request`(missingField: String) {
        val body = mapOf("userId" to userId(), "amountCents" to 1000) - missingField

        val response = kittyRequests.postDeposit(body)

        assertThat(response.status).isEqualTo(400)
        assertThat(response.error.message).contains(missingField)
    }

    @Test
    fun `recording deposits of one user concurrently adds every deposit to the balance`() {
        recordDepositsConcurrently(List(CONCURRENT_REQUESTS) { USER_LOGIN_NAME })

        assertThat(balanceCents()).isEqualTo(CONCURRENT_REQUESTS * 100L)
    }

    @Test
    fun `recording deposits of several users concurrently adds every deposit to the kitty balance`() {
        recordDepositsConcurrently(List(CONCURRENT_REQUESTS) { userFixtures[it % userFixtures.size].loginName })

        assertThat(kittyRequests.kittyBalanceCents()).isEqualTo(CONCURRENT_REQUESTS * 100L)
    }

    @Test
    fun `getting the balance of a user without a deposit returns 200 OK with a balance of zero`() {
        val response = kittyRequests.retrieveBalance(userId())

        assertThat(response.status).isEqualTo(200)
        assertThat(response.body).isEqualTo(UserBalanceJson(loginName = USER_LOGIN_NAME, balanceCents = 0))
    }

    @Test
    fun `getting the balance of an unknown user returns 404 Not Found`() {
        val response = kittyRequests.retrieveBalance(UUID.randomUUID())

        assertThat(response.status).isEqualTo(404)
        assertThat(response.error.errorCode).isEqualTo("NotFoundException")
    }

    @Test
    fun `getting the balance of a user without the acting user header returns 401 Unauthorized`() {
        assertThat(kittyRequests.retrieveBalance(userId(), actingUser = null).status).isEqualTo(401)
    }

    @Test
    fun `getting the kitty balance without the acting user header returns 401 Unauthorized`() {
        assertThat(kittyRequests.retrieveKittyBalance(actingUser = null).status).isEqualTo(401)
    }

    private companion object {
        /** The login name of the user fixture without the role ADMIN who pays the deposits. */
        const val USER_LOGIN_NAME = "maxmustermann"

        /**
         * The number of requests that a concurrency test sends at the same time from separate threads. They include the
         * first deposit, before which neither balance has a row. A data adapter without a lock lost most of the 40
         * deposits in every run (ADR-010).
         */
        const val CONCURRENT_REQUESTS = 40

        /** The number of seconds that a concurrency test waits for each request. A whole test took at most 0.13 s. */
        const val TIMEOUT_SECONDS = 30L
    }
}
