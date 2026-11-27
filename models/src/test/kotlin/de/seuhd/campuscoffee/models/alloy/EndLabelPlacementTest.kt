package de.seuhd.campuscoffee.models.alloy

import de.seuhd.codeslop.models.alloy.ClassDiagramOptions
import de.seuhd.codeslop.models.alloy.EndLabelPlacement
import de.seuhd.codeslop.models.alloy.ModelNameIn
import de.seuhd.codeslop.models.alloy.toClassDiagram
import de.seuhd.codeslop.models.renderSvg
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.readText

class EndLabelPlacementTest {
    @Test
    fun `the class diagram of DomainModel has no multiplicity on an edge, an arrowhead, or a class`() {
        val text = Path.of("src/main/alloy/DomainModel.als").readText()
        val source = toClassDiagram("DomainModel", text, ClassDiagramOptions(ModelNameIn.TITLE))

        assertThat(EndLabelPlacement.hasOverlap(EndLabelPlacement.place(renderSvg(source)))).isFalse()
    }
}
