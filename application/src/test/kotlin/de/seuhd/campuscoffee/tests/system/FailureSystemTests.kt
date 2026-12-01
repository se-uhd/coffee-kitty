package de.seuhd.campuscoffee.tests.system

import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.CoffeeConsumptionDataService
import de.seuhd.campuscoffee.domain.ports.data.CountCorrectionDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.whenever
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean

/**
 * The system tests for a request during which a data adapter throws an exception. Because no client can make a data
 * adapter fail through the API, these tests inject the faults and are gray-box tests. Mockito spies wrap four data
 * adapters, and a test makes one of their functions throw. A test thus depends on the data adapter that its request
 * calls, but it checks the outcome only through the API. ADR-002 assigns the check of the rollback to this class. The
 * spies give the class a Spring context of its own.
 */
class FailureSystemTests : AbstractSystemTest() {
    @MockitoSpyBean
    private lateinit var coffeeConsumptionDataService: CoffeeConsumptionDataService

    @MockitoSpyBean
    private lateinit var userDataService: UserDataService

    @MockitoSpyBean
    private lateinit var countCorrectionDataService: CountCorrectionDataService

    @MockitoSpyBean
    private lateinit var balanceDataService: BalanceDataService

    @Test
    fun `creating a user does not store the user when storing the consumption fails`() {
        doThrow(IllegalStateException("The insert failed.")).whenever(coffeeConsumptionDataService).upsert(any())
        val newUser =
            mapOf(
                "loginName" to "new_user",
                "emailAddress" to "new.user@se.uni-heidelberg.de",
                "firstName" to "New",
                "lastName" to "User"
            )

        val response = userRequests.create(newUser)

        assertThat(response.status).isEqualTo(500)
        assertThat(userRequests.retrieveAll().body).hasSize(userFixtures.size)
    }

    @Test
    fun `correcting a coffee count does not change the count when storing the correction fails`() {
        val userId = userFixture("maxmustermann").persistedId
        consumptionRequests.addCoffee(userId).requireStatus(200)
        doThrow(IllegalStateException("The insert failed.")).whenever(countCorrectionDataService).insert(any())

        val response = consumptionRequests.correctCount(userId, 5, "Forgot four coffees")

        assertThat(response.status).isEqualTo(500)
        assertThat(consumptionRequests.retrieveConsumption(userId).body.count).isEqualTo(1)
    }

    @Test
    fun `listing users returns 500 Internal Server Error when looking up the acting user fails`() {
        doThrow(IllegalArgumentException("The lookup failed.")).whenever(userDataService).getByLoginName(any())

        val response = userRequests.retrieveAll(actingUser = "jane_doe")

        assertThat(response.status).isEqualTo(500)
        assertThat(response.error.errorCode).isEqualTo("InternalServerError")
        assertThat(response.error.message).doesNotContain("The lookup failed.")
    }

    @Test
    fun `recording a deposit does not raise the balance of the user when raising the kitty balance fails`() {
        doThrow(IllegalStateException("The update failed.")).whenever(balanceDataService).raiseKittyBalance(any())
        val userId = userFixture("maxmustermann").persistedId

        assertThat(kittyRequests.recordDeposit("jane_doe", userId, 1000)).isEqualTo(500)

        assertThat(kittyRequests.balanceCents(userId)).isZero()
    }

    @Test
    fun `recording a deposit does not raise the kitty balance when raising the balance of the user fails`() {
        doThrow(IllegalStateException("The update failed.")).whenever(balanceDataService).raiseBalance(any(), any())
        val userId = userFixture("maxmustermann").persistedId

        assertThat(kittyRequests.recordDeposit("jane_doe", userId, 1000)).isEqualTo(500)

        assertThat(kittyRequests.kittyBalanceCents()).isZero()
    }

    @Test
    fun `the body of a 500 Internal Server Error holds only the fields of the error response`() {
        doThrow(IllegalStateException("The insert failed.")).whenever(coffeeConsumptionDataService).upsert(any())
        val newUser =
            mapOf(
                "loginName" to "failing_user",
                "emailAddress" to "failing.user@se.uni-heidelberg.de",
                "firstName" to "Failing",
                "lastName" to "User"
            )

        val response = userRequests.create(newUser)

        assertThat(response.status).isEqualTo(500)
        // ADR-007 toResponse reads the body strictly into ErrorJson, so another field, such as a trace, fails the test
        val error = response.error
        assertThat(error.errorCode).isEqualTo("InternalServerError")
        assertThat(error.statusCode).isEqualTo(500)
        assertThat(error.path).isEqualTo("/api/users")
        assertThat(error.message).doesNotContain("The insert failed.", "Exception")
    }
}
