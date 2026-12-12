package io.github.angelomarzocchi.lumen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.angelomarzocchi.glass.GlassStretchAxes
import io.github.angelomarzocchi.glass.lean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The menu stretches with compose-glass now: it must still feel as it did when it did the sums itself —
 * up and down only, 6dp at an edge, on to 16dp past it, half the finger's way at first — and still let go
 * when the finger slides off a side. The curve itself is compose-glass's to test.
 */
class MenuStretchTest {
    private val menu = Size(240f, 260f)
    private val density = Density(1f)
    private val stretch = LightMenuDefaults.stretch

    private fun at(y: Float, x: Float = menu.width / 2f) = stretch.lean(Offset(x, y), menu, density)

    @Test
    fun itIsTheMenuItAlwaysWas() {
        assertEquals(GlassStretchAxes.Vertical, stretch.axes)
        assertEquals(6.dp, stretch.inside)
        assertEquals(16.dp, stretch.most)
        assertEquals(0.5f, stretch.give, 0f)
        assertEquals(0.12f, stretch.narrowing, 0f)
        assertEquals(48.dp, stretch.letGo)
    }

    @Test
    fun noneAtTheMiddleInsideAtTheEdgesAndNeverSideways() {
        assertEquals(Offset.Zero, at(menu.height / 2f))
        assertEquals(-6f, at(0f).y, 1e-4f)
        assertEquals(6f, at(menu.height).y, 1e-4f)
        assertEquals(0f, at(menu.height, x = 0f).x, 0f)
    }

    @Test
    fun pastTheEdgeItGivesHalfTheFingersWayAtFirstNeverPastTheMost() {
        assertEquals(6.5f, at(menu.height + 1f).y, 0.02f)
        assertTrue(at(menu.height + 2_000f).y <= 16f + 1e-4f)
    }

    @Test
    fun slidOffTheSideItLetsGo() {
        assertEquals(Offset.Zero, at(menu.height, x = menu.width + 100f))
    }
}
