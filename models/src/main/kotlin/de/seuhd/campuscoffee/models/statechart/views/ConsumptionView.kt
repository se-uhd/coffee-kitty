package de.seuhd.campuscoffee.models.statechart.views

import de.seuhd.modeldiagramreview.statechart.ChartView
import de.seuhd.modeldiagramreview.statechart.ModelState
import de.seuhd.modeldiagramreview.statechart.int
import de.seuhd.modeldiagramreview.statechart.items
import de.seuhd.modeldiagramreview.statechart.string

/** The labels of the states and steps in the chart of `Consumption.tla`, the coffee count of a user. */
object ConsumptionView : ChartView {
    override val title = "Coffee count of a user (FR-3, FR-8, FR-9, FR-13)"

    override val rules =
        mapOf(
            "CountNeverNegative" to "The coffee count is never negative.",
            "NoMoreTimesThanCoffees" to "The app never stores more coffee times than the coffee count."
        )

    override val panels =
        mapOf(
            "A user adds and undoes coffees" to setOf("AddCoffee", "Undo", "GracePeriodEnds"),
            "An admin corrects the coffee count of a user" to setOf("Correct")
        )

    override fun state(state: ModelState): List<String> =
        when {
            state["count"].int == 0L -> {
                listOf("The coffee count is 0")
            }

            state["times"].items.lastOrNull()?.string == "recent" -> {
                listOf(
                    "The coffee count is above 0",
                    "A user can undo a coffee"
                )
            }

            else -> {
                listOf("The coffee count is above 0", "A user cannot undo a coffee")
            }
        }

    override fun step(
        action: String,
        from: ModelState,
        to: ModelState
    ): String =
        when (action) {
            "AddCoffee" -> {
                "a user adds a coffee"
            }

            "RefuseCoffee" -> {
                "the app refuses a coffee at a count of 2,147,483,647"
            }

            "Undo" -> {
                "a user undoes their most recent coffee"
            }

            "ReportUndoable" -> {
                "a client requests the undo status, which states the end of the grace period of the most recent coffee"
            }

            "ReportNotUndoable" -> {
                "a client requests the undo status, which states that the user cannot undo a coffee"
            }

            "Correct" -> {
                "an admin corrects the coffee count of a user"
            }

            "RefuseDelta" -> {
                "the app refuses a request with a delta other than +1"
            }

            "RefuseCorrection" -> {
                "the app refuses a correction to a negative count or to a count above 1,000,000, or with a note that " +
                    "is longer than 500 characters or contains the NUL character"
            }

            "RefuseStaleCorrection" -> {
                "the app refuses a correction with an expected count other than the coffee count"
            }

            "RefuseCorrectionByUser" -> {
                "the app refuses a correction by a user who is not an admin"
            }

            "GracePeriodEnds" -> {
                "the grace period of a coffee ends"
            }

            else -> {
                action
            }
        }
}
