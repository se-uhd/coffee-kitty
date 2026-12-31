package de.seuhd.campuscoffee.tests.acceptance

import de.seuhd.campuscoffee.tests.ConsumptionRequests
import de.seuhd.campuscoffee.tests.KittyRequests
import io.cucumber.java.ParameterType
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import org.assertj.core.api.Assertions.assertThat

/**
 * The step definitions for the scenarios of FR-4 and FR-10 in `deposit.feature`. The steps send their requests through
 * [KittyRequests] and name the users by login name. An amount in a step, such as 12.50 €, has the parameter type
 * `{euros}`.
 */
class CucumberDepositSteps(
    private val kittyRequests: KittyRequests,
    private val consumptionRequests: ConsumptionRequests
) {
    /**
     * Converts an amount in a step, such as 12.50 €, into euro cents.
     *
     * @param amount the amount in euros with two decimal places
     */
    @ParameterType("""(\d+\.\d{2}) €""")
    fun euros(amount: String): Long = amount.replace(".", "").toLong()

    /**
     * FR-4 does not specify the status of a recorded deposit. The step accepts every status from 200 to 299.
     *
     * @param actingUser  the login name of the acting user
     * @param amountCents the amount of the deposit in euro cents
     * @param loginName   the login name of the user who paid the deposit
     */
    @When("{string} records a deposit of {euros} for {string}")
    fun recordsADeposit(
        actingUser: String,
        amountCents: Long,
        loginName: String
    ) {
        assertThat(kittyRequests.recordDeposit(actingUser, consumptionRequests.userId(loginName), amountCents))
            .`as`("status of the deposit")
            .isBetween(200, 299)
    }

    @Then("the balance of {string} is {euros}")
    fun theBalanceOfIs(
        loginName: String,
        balanceCents: Long
    ) {
        assertThat(kittyRequests.balanceCents(consumptionRequests.userId(loginName))).isEqualTo(balanceCents)
    }

    @Then("the kitty balance is {euros}")
    fun theKittyBalanceIs(balanceCents: Long) {
        assertThat(kittyRequests.kittyBalanceCents()).isEqualTo(balanceCents)
    }
}
