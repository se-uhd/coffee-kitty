package de.seuhd.campuscoffee.models.statechart.views

import de.seuhd.modeldiagramreview.statechart.ChartView
import de.seuhd.modeldiagramreview.statechart.ModelState
import de.seuhd.modeldiagramreview.statechart.TransitionLabel

/** The states of `Consumption.tla` and the transitions of an admin, who corrects the coffee count of a user. */
object CorrectionView : ChartView by ConsumptionView {
    override val model = "Consumption"

    override val title = "Correction of the coffee count of a user (FR-8)"

    override fun step(
        action: String,
        from: ModelState,
        to: ModelState
    ): TransitionLabel? =
        TransitionLabel("correctCount()", branch = ConsumptionView.branch(to)).takeIf { action == "Correct" }
}
