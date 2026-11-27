package io.github.angelomarzocchi.lumen

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density

/**
 * A material for [FloatingNavBar]'s island other than its flat colour: glass, a blur, a texture.
 *
 * The material draws the island's whole body, and the selected tab with it — as a light inside, a
 * stain, whatever it likes: the bar lays no plate of its own over a material. It may also give the
 * marks and labels a render effect, to engrave them in it.
 *
 * Everything is called from the draw and layer phases, every frame the island changes: allocate
 * nothing per call that you can keep.
 *
 * See the README for the recipe that puts the bar in `compose-glass`.
 */
@Stable
public interface IslandMaterial {
    /** Applied to the island where its own bounds are laid out: for a material that has to know where it is. */
    public val modifier: Modifier get() = Modifier

    /**
     * The island's body over [shape], in the island's own pixels: a capsule of [radius], which may
     * reach [overhang] past the island's bounds at either end while its plate pushes it out.
     */
    public fun DrawScope.drawIsland(shape: Rect, radius: Float, overhang: Float, lights: IslandLights)

    /** A render effect for what the island holds — its marks and labels — or null for none. */
    public fun contentEffect(density: Density, shape: Rect, radius: Float, lights: IslandLights): RenderEffect? = null

    /**
     * Draws what the island holds, in its own layer — call `drawContent()` — and whatever the material
     * lays over it: for one that colours the marks in the lights where it has no [contentEffect] to do
     * it with (a device without AGSL, say). While [isolatesContent] is true the layer is drawn off-screen
     * first, so that what is laid over keeps to the marks. By default, the marks as they are.
     */
    public fun ContentDrawScope.drawMarks(shape: Rect, radius: Float, lights: IslandLights) {
        drawContent()
    }

    /** Whether what the island holds is drawn off-screen this frame, for [drawMarks] to keep to the marks. */
    public fun isolatesContent(lights: IslandLights): Boolean = false
}

/**
 * What the island holds, as [material] has it: its render effect and, drawn over it, whatever the material
 * lays on the marks. [frame] gives this frame's island shape, its corner radius and its lights.
 */
internal fun Modifier.islandContent(
    material: IslandMaterial,
    frame: (Size) -> IslandFrame,
): Modifier = this
    .graphicsLayer {
        val (shape, radius, lights) = frame(size)
        renderEffect = material.contentEffect(this, shape, radius, lights)
        compositingStrategy = if (material.isolatesContent(lights)) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        val (shape, radius, lights) = frame(size)
        with(material) { drawMarks(shape, radius, lights) }
    }

/** An island this frame, for its material: its shape, its corners' radius and its lights. */
internal data class IslandFrame(val shape: Rect, val radius: Float, val lights: IslandLights)

/**
 * The lights on an island this frame, in its own pixels: the finger's ([lamp], [lampOn] from 0 to 1)
 * and the selected tab's plate ([selection]), with the colours the bar would use for them.
 */
public class IslandLights internal constructor() {
    public var lamp: Offset = Offset.Zero
        internal set
    public var lampOn: Float = 0f
        internal set
    public var selection: Rect = Rect.Zero
        internal set

    /**
     * Each tab's plate at rest, on the island's own pixels, and how lit it is, 0 to 1: the tab under the
     * finger heads for 1, the one it left fades out. A material that wants the tab to show what is about
     * to be pressed, as the flat island does, lights these. Empty until the island is measured.
     */
    public var tabs: List<Rect> = emptyList()
        internal set
    public var tabLit: FloatArray = FloatArray(0)
        internal set

    /** The accent: what the selection is lit with, and what a mark turns under the finger on a light island. */
    public var accent: Color = Color.Unspecified
        internal set

    /** Whether the island is dark: light adds up on a dark island, and shows as colour on a light one. */
    public var dark: Boolean = false
        internal set
}
