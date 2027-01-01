package de.seuhd.campuscoffee.models.statechart

import de.seuhd.campuscoffee.models.statechart.views.ConsumptionView
import de.seuhd.campuscoffee.models.statechart.views.CorrectionView
import de.seuhd.modeldiagramreview.statechart.ChartView
import de.seuhd.modeldiagramreview.statechart.runStatecharts

/** The view of each chart of the models in `src/main/tla`, by the name of the chart. */
val VIEWS: Map<String, ChartView> = mapOf("Consumption" to ConsumptionView, "Correction" to CorrectionView)

/**
 * Checks each model of [VIEWS] with TLC and writes its report. The command `write-statecharts` writes the chart of each
 * model as PlantUML source and as SVG. The command `check-statecharts` fails when a rule breaks or when a chart differs
 * from its model.
 *
 * @param args the command, the directories of the models, the charts, and the files of TLC, and the options
 */
fun main(args: Array<String>) {
    runStatecharts(args, VIEWS)
}
