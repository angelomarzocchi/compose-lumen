package io.github.angelomarzocchi.lumen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the menu lights is one selector that travels: never two items at once, never a jump, and it does
 * not blink on a divider. Seen as a material sees it, frame by frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LightMenuSelectorTest {

    @get:Rule
    val rule = createComposeRule()

    private class Frame(val plates: List<Rect>, val lit: List<Float>)

    private val frames = mutableListOf<Frame>()
    private val done = mutableListOf<String>()

    private val spy = object : IslandMaterial {
        override fun DrawScope.drawIsland(shape: Rect, radius: Float, overhang: Float, lights: IslandLights) {
            frames += Frame(lights.tabs.toList(), lights.tabLit.toList())
        }
    }

    private fun item(label: String) = LightMenuItem(label, onClick = { done += label }, testTag = label)

    @Before
    fun showMenu() {
        val entries = listOf(LightMenuHeader("Recipe"), item("One"), item("Two"), item("Three"), LightMenuDivider, item("Four"))
        rule.setContent {
            MaterialTheme {
                Box(Modifier.size(400.dp, 800.dp)) {
                    LightMenu(entries, Modifier.offset(80.dp, 200.dp).width(236.dp).testTag("menu"), material = spy, haptics = false, stretch = null)
                }
            }
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    /** Row [tag] at rest, in the menu's own pixels, as the plates are. */
    private fun row(tag: String): Rect {
        val menu = rule.onNodeWithTag("menu").fetchSemanticsNode().boundsInRoot
        return rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.translate(-menu.topLeft)
    }

    private fun down(at: Offset) = rule.onNodeWithTag("menu").performTouchInput { down(at) }

    private fun moveTo(at: Offset) = rule.onNodeWithTag("menu").performTouchInput { moveTo(at) }

    /** Lets [count] frames go by, each of them drawn: Robolectric draws only what is captured. */
    private fun play(count: Int) = repeat(count) {
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("menu").captureToImage()
    }

    @Test
    fun oneSelectorTravelsFromItemToItemWithoutJumping() {
        val from = row("One")
        val to = row("Two")
        down(from.center)
        play(30)
        assertEquals(from.center.y, frames.last().plates.single().center.y, 0.5f)
        frames.clear()
        moveTo(to.center)
        play(40)

        assertTrue("a single plate, always", frames.all { it.plates.size == 1 && it.lit.size == 1 })
        assertTrue("lit all the way", frames.all { it.lit.single() == 1f })
        val path = frames.map { it.plates.single().center.y }
        val steps = path.zipWithNext { a, b -> b - a }
        assertTrue("it is seen on the way: $path", path.count { it > from.center.y + 4f && it < to.center.y - 4f } >= 3)
        assertTrue("never a jump: $steps", steps.all { it < from.height / 2f })
        assertEquals(to.center.y, path.last(), 0.5f)
        assertEquals(to.height, frames.last().plates.single().height, 0.5f)
    }

    @Test
    fun itLeansAfterTheFingerButNeverPastTheRows() {
        val one = row("One")
        down(one.center + Offset(0f, one.height * 0.4f))
        play(40)
        val leant = frames.last().plates.single().center.y
        assertTrue("towards the next item: $leant", leant > one.center.y + 2f && leant < one.center.y + one.height / 4f)
        // Above the first item there is only the header: nothing to lean towards.
        moveTo(one.center - Offset(0f, one.height * 0.4f))
        play(40)
        assertEquals(one.center.y, frames.last().plates.single().center.y, 0.5f)
        assertTrue(frames.all { it.plates.single().top >= one.top - 0.5f })
    }

    @Test
    fun onADividerItStaysLitOnTheNearerItem() {
        val three = row("Three")
        val four = row("Four")
        down(three.center)
        play(30)
        frames.clear()
        moveTo(Offset(three.center.x, four.top - 1f))
        play(40)
        assertTrue("never out", frames.all { it.lit.single() == 1f })
        // Near the fourth item, and leaning back to where the finger is.
        assertTrue(frames.last().plates.single().center.y > four.center.y - four.height / 4f)
        rule.onNodeWithTag("menu").performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf("Four"), done) }
    }

    @Test
    fun offTheSideItGoesOutWhereItIs() {
        val two = row("Two")
        down(two.center)
        play(30)
        moveTo(two.center - Offset(two.width, 0f))
        frames.clear()
        play(40)
        assertEquals(0f, frames.last().lit.single(), 0f)
        assertTrue(frames.all { kotlin.math.abs(it.plates.single().center.y - two.center.y) < 0.5f })
    }
}
