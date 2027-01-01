package de.seuhd.campuscoffee.models.alloy

import de.seuhd.modeldiagramreview.alloy.EndLabelPlacement
import de.seuhd.modeldiagramreview.alloy.toClassDiagram
import de.seuhd.modeldiagramreview.renderSvg
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.readText

class EndLabelPlacementTest {
    @Test
    fun `the class diagram of DomainModel has no label of an association end on an edge, an arrowhead, or a class`() {
        val text = Path.of("src/main/alloy/DomainModel.als").readText()
        val source = toClassDiagram("DomainModel", text)

        assertThat(EndLabelPlacement.hasOverlap(EndLabelPlacement.place(renderSvg(source)))).isFalse()
    }
}
