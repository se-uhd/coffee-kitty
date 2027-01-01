package de.seuhd.campuscoffee.models.statechart.views

import de.seuhd.modeldiagramreview.statechart.ChartView
import de.seuhd.modeldiagramreview.statechart.ModelState
import de.seuhd.modeldiagramreview.statechart.TransitionLabel
import de.seuhd.modeldiagramreview.statechart.int
import de.seuhd.modeldiagramreview.statechart.items
import de.seuhd.modeldiagramreview.statechart.string

/** The states of `Consumption.tla` and the transitions of a user, who adds and undoes coffees. */
object ConsumptionView : ChartView {
    private const val BELOW_MAXIMUM = "coffee count < Int.MAX_VALUE"
    private const val GRACE_PERIOD_ENDS = "when most recent coffee past grace period"

    override val title = "Coffee count of a user (FR-3, FR-13)"

    override val rules =
        mapOf(
            "CountNeverNegative" to "The coffee count is never negative.",
            "NoMoreTimesThanCoffees" to "The app never stores more coffee times than the coffee count."
        )

    override fun state(state: ModelState): List<String> =
        when {
            state["count"].int == 0L -> listOf("coffee count is 0")
            canUndo(state) -> listOf("coffee count is above 0", "user can undo a coffee")
            else -> listOf("coffee count is above 0", "user cannot undo a coffee")
        }

    override fun step(
        action: String,
        from: ModelState,
        to: ModelState
    ): TransitionLabel? =
        when (action) {
            "AddCoffee" -> TransitionLabel("applyDelta(1)", guard = BELOW_MAXIMUM.takeIf { from["count"].int > 0 })
            "Undo" -> TransitionLabel("undo()", branch = branch(to))
            "GracePeriodEnds" -> TransitionLabel(GRACE_PERIOD_ENDS).takeUnless { canUndo(to) }
            else -> null
        }

    /**
     * Returns the branch of a transition that ends in [state] and whose trigger can lead to several states.
     *
     * @param state the state after the step
     */
    fun branch(state: ModelState): String =
        when {
            state["count"].int == 0L -> "coffee count = 0"
            canUndo(state) -> "most recent coffee in grace period"
            else -> "else"
        }

    private fun canUndo(state: ModelState) = state["times"].items.lastOrNull()?.string == "recent"
}
