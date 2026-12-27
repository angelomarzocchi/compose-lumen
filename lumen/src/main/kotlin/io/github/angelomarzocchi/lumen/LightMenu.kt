package io.github.angelomarzocchi.lumen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.angelomarzocchi.glass.GlassStretch
import io.github.angelomarzocchi.glass.GlassStretchAxes
import io.github.angelomarzocchi.glass.GlassStretchState
import io.github.angelomarzocchi.glass.lean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** One line of a [LightMenu]: an [LightMenuItem] to choose, a [LightMenuHeader] or a [LightMenuDivider]. */
public sealed interface LightMenuEntry

/**
 * Something to do from a [LightMenu]: its [label], after its [icon] if it has one, drawn in the colour
 * the menu hands it.
 *
 * @param trailing a short word at the far end, in the accent: where the thing is now ("Travel").
 * @param checked a dot of the accent at the far end: the choice already made, in a list of choices.
 * @param destructive in [LightMenuColors.destructive]: deleting, leaving.
 * @param enabled dimmed and doing nothing when false.
 */
@Immutable
public class LightMenuItem(
    public val label: String,
    public val onClick: () -> Unit,
    public val icon: Painter? = null,
    public val trailing: String? = null,
    public val checked: Boolean = false,
    public val destructive: Boolean = false,
    public val enabled: Boolean = true,
    public val testTag: String? = null,
) : LightMenuEntry

/** What the menu is about, at its top: a [title], and a quieter [subtitle] at the far end. Not touchable. */
@Immutable
public class LightMenuHeader(public val title: String, public val subtitle: String? = null) : LightMenuEntry

/** A hairline between two groups of items. */
public data object LightMenuDivider : LightMenuEntry

/**
 * The colours of a [LightMenu].
 *
 * @param island the menu's body, when it has no material.
 * @param content an item's icon and label; [lit] the same under the finger.
 * @param accent an item's [LightMenuItem.trailing] word and its [LightMenuItem.checked] dot.
 * @param destructive a [LightMenuItem.destructive] item, lit or not.
 * @param secondary the header's title; its subtitle is this at a lower alpha.
 * @param divider the hairline of a [LightMenuDivider].
 * @param light how strong the finger's light is: see [FingerLight].
 */
@Immutable
public class LightMenuColors(
    public val island: Color,
    public val content: Color,
    public val lit: Color,
    public val accent: Color,
    public val destructive: Color,
    public val secondary: Color,
    public val divider: Color,
    public val light: FingerLight = FingerLight.forSurface(island),
) {
    override fun equals(other: Any?): Boolean =
        other is LightMenuColors && island == other.island && content == other.content && lit == other.lit &&
            accent == other.accent && destructive == other.destructive && secondary == other.secondary &&
            divider == other.divider && light == other.light

    override fun hashCode(): Int {
        var result = island.hashCode()
        for (part in listOf(content, lit, accent, destructive, secondary, divider)) result = 31 * result + part.hashCode()
        return 31 * result + light.hashCode()
    }
}

/** Defaults read from the Material theme. */
public object LightMenuDefaults {
    /**
     * The island `surfaceContainerHigh`, the items `onSurface`, `primary` under the finger and for the
     * accent, `error` for destructive items, the header `onSurfaceVariant`, the hairline `outlineVariant`.
     */
    @Composable
    public fun colors(
        island: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        content: Color = MaterialTheme.colorScheme.onSurface,
        lit: Color = MaterialTheme.colorScheme.primary,
        accent: Color = MaterialTheme.colorScheme.primary,
        destructive: Color = MaterialTheme.colorScheme.error,
        secondary: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        divider: Color = MaterialTheme.colorScheme.outlineVariant,
        light: FingerLight = FingerLight.forSurface(island),
    ): LightMenuColors = LightMenuColors(island, content, lit, accent, destructive, secondary, divider, light)

    /**
     * How the menu gives under the finger: up and down, 6dp with the finger at an edge, on to 16dp past
     * it, back with a wobble — compose-glass's [GlassStretch.Default] on the vertical axis.
     */
    public val stretch: GlassStretch = GlassStretch(axes = GlassStretchAxes.Vertical)
}

/**
 * Lets the finger that opened a [LightMenu] — by holding something down — go on into it without lifting:
 * slid onto an item it lights it, and lifted there it does it, as iOS's context menus do.
 *
 * Put [lightMenuHandOff] on what opens the menu, and pass the same instance to the menu. One instance can
 * serve many openers (every card of a list) and the one menu they open.
 */
@Stable
public class LightMenuHandOff {
    internal var menu: MenuTouch? = null

    internal fun follow(atInWindow: Offset, uptimeMillis: Long) {
        menu?.followInWindow(atInWindow, uptimeMillis)
    }

    internal fun lift() {
        menu?.end(chosen = true)
    }

    internal fun cancel() {
        menu?.end(chosen = false)
    }
}

/** Remembers a [LightMenuHandOff]. */
@Composable
public fun rememberLightMenuHandOff(): LightMenuHandOff = remember { LightMenuHandOff() }

/**
 * On what a long press opens a [LightMenu] from: the finger, still down when the menu appears, goes on
 * into it ([LightMenuHandOff]). It only watches the finger, in the last pass: clicks, long clicks and
 * scrolls work as they did.
 */
public fun Modifier.lightMenuHandOff(handOff: LightMenuHandOff): Modifier = this then HandOffElement(handOff)

/**
 * A menu of actions, the vertical sibling of [LightActions]: put down, the finger lights the item under
 * it; slid up and down the menu the light goes with it, a tick at every item, and lifting does the item
 * that is lit. Slid off the side the light goes out, and lifting then does nothing.
 *
 * What is lit is one selector, never two items at once: a capsule that travels from item to item on a
 * spring, drawn out a little while it runs, and leaning towards the next item as the finger nears it.
 * Over a [LightMenuDivider] it stays on the nearer item; over a [LightMenuHeader] it goes out.
 *
 * The menu is soft, and held by the finger: it leans towards where the finger is on it — its top
 * stretched up with the finger above the middle, its bottom down below it, more the nearer the edge —
 * and stays so for as long as the finger stays; past its top or bottom it goes on stretching after the
 * finger, less and less. Only when the finger lifts does it spring back, with a wobble the finger feels.
 * The items move with it, the nearest to the pulled edge the most, as if hung from the other one.
 *
 * It is as wide as [modifier] makes it, and as tall as its entries. Open it from a long press with
 * [handOff] and the same finger can choose without lifting.
 *
 * @param entries what it shows, top to bottom.
 * @param colors the menu's colours ([LightMenuColors.island] is unused with a [material]).
 * @param labelStyle the items' labels.
 * @param detailStyle a trailing word and the header's title (in medium weight).
 * @param captionStyle the header's subtitle.
 * @param itemHeight each item's height.
 * @param iconSize the side of each item's icon.
 * @param cornerRadius the corners of the menu; the selector is a capsule inside them.
 * @param material draws the body instead of its flat colour — glass, say: see [IslandMaterial]. Its
 *   `selection` is always empty, and its `tabs` hold one plate: the selector, where it is this frame.
 * @param handOff the finger that opened the menu, when a long press did: see [LightMenuHandOff].
 * @param haptics whether the finger feels the items and the spring back.
 * @param stretch how the menu gives under the finger — compose-glass's [GlassStretch], the same as any
 *   glass surface: [LightMenuDefaults.stretch] leans it up and down; [GlassStretchAxes.Both] leans it
 *   sideways too, [GlassStretch.Elastic] makes it jelly; null keeps it still. The items hang from the
 *   edge away from the finger whatever it is, so [GlassStretch.contentFollows] is not read.
 */
@Composable
public fun LightMenu(
    entries: List<LightMenuEntry>,
    modifier: Modifier = Modifier,
    colors: LightMenuColors = LightMenuDefaults.colors(),
    labelStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    detailStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    captionStyle: TextStyle = MaterialTheme.typography.labelSmall,
    itemHeight: Dp = 44.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 22.dp,
    material: IslandMaterial? = null,
    handOff: LightMenuHandOff? = null,
    haptics: Boolean = true,
    stretch: GlassStretch? = LightMenuDefaults.stretch,
) {
    val items = remember(entries) { entries.filterIsInstance<LightMenuItem>() }
    val currentItems by rememberUpdatedState(items)
    val currentEntries by rememberUpdatedState(entries)
    val scope = rememberCoroutineScope()
    val bounceHaptics = rememberBounceHaptics().takeIf { haptics }
    val density = LocalDensity.current
    val touch = remember(items.size) { MenuTouch(items.size) }
    touch.scope = scope
    touch.haptics = bounceHaptics
    touch.density = density
    touch.config = stretch
    touch.enabled = { currentItems.getOrNull(it)?.enabled == true }
    touch.isDivider = { currentEntries.getOrNull(it) === LightMenuDivider }
    touch.act = { index -> currentItems.getOrNull(index)?.takeIf { it.enabled }?.onClick?.invoke() }

    if (handOff != null) {
        DisposableEffect(handOff, touch) {
            handOff.menu = touch
            onDispose { if (handOff.menu === touch) handOff.menu = null }
        }
    }

    val dark = colors.island.luminance() < 0.5f
    val lights = remember { IslandLights() }
    val radius = with(density) { cornerRadius.toPx() }
    val clip = remember { Path() }
    val flatShape = remember(cornerRadius) { androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius) }

    fun lightsOn(): IslandLights = lights.apply {
        lamp = Offset(touch.light.x.value, touch.light.y.value)
        lampOn = touch.light.on.value
        selection = Rect.Zero
        if (tabLit.size != 1) tabLit = FloatArray(1)
        tabs = listOf(touch.selector())
        tabLit[0] = touch.light.lit[0].value
        accent = colors.lit
        this.dark = dark
    }

    Box(
        modifier
            .then(material?.modifier ?: Modifier)
            .onPlaced { touch.coordinates = it }
            .graphicsLayer {
                if (material == null) {
                    shadowElevation = IslandShadow.toPx()
                    shape = flatShape
                }
            }
            .drawBehind {
                val body = touch.body(size.width, size.height)
                if (material != null) {
                    with(material) { drawIsland(body, radius, touch.stretch.reach(), lightsOn()) }
                    return@drawBehind
                }
                clip.reset()
                clip.addRoundRect(RoundRect(body, CornerRadius(radius)))
                clipPath(clip) {
                    drawRect(colors.island, topLeft = body.topLeft, size = body.size)
                    drawIslandLight(
                        light = touch.light,
                        look = colors.light,
                        plate = { touch.selector() },
                        reach = min(size.width, itemHeight.toPx() * LightReachRows),
                        selection = Rect.Zero,
                        overhang = 0f,
                    )
                }
            }
            .pointerInput(touch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    touch.start(down.position, down.uptimeMillis)
                    var lifted = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            lifted = !change.isConsumed
                            change.consume()
                            break
                        }
                        if (change.positionChange() != Offset.Zero) touch.follow(change.position, change.uptimeMillis)
                        change.consume()
                    }
                    touch.end(chosen = lifted)
                }
            },
    ) {
        Column(
            Modifier
                .then(
                    if (material != null) {
                        Modifier.islandContent(material) { size -> IslandFrame(touch.body(size.width, size.height), radius, lightsOn()) }
                    } else {
                        Modifier
                    },
                )
                .padding(MenuInset),
        ) {
            var itemIndex = 0
            entries.forEachIndexed { entryIndex, entry ->
                val hung = Modifier
                    .onPlaced { touch.place(entryIndex, it) }
                    .graphicsLayer {
                        val shift = touch.shift(entryIndex)
                        translationX = shift.x
                        translationY = shift.y
                    }
                when (entry) {
                    is LightMenuHeader -> MenuHeader(entry, colors, detailStyle, captionStyle, hung)
                    LightMenuDivider -> Box(hung.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp).height(1.dp).background(colors.divider))
                    is LightMenuItem -> {
                        val index = itemIndex++
                        touch.rowEntry[index] = entryIndex
                        MenuItem(entry, index, entryIndex, touch, colors, labelStyle, detailStyle, itemHeight, iconSize, hung)
                    }
                }
            }
        }
    }
}

/** 1.3.0's [LightMenu], kept for code compiled against it: it stretches as it did. */
@Deprecated("Kept for binary compatibility with 1.3.0.", level = DeprecationLevel.HIDDEN)
@Composable
public fun LightMenu(
    entries: List<LightMenuEntry>,
    modifier: Modifier = Modifier,
    colors: LightMenuColors = LightMenuDefaults.colors(),
    labelStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    detailStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    captionStyle: TextStyle = MaterialTheme.typography.labelSmall,
    itemHeight: Dp = 44.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 22.dp,
    material: IslandMaterial? = null,
    handOff: LightMenuHandOff? = null,
    haptics: Boolean = true,
): Unit = LightMenu(
    entries = entries,
    modifier = modifier,
    colors = colors,
    labelStyle = labelStyle,
    detailStyle = detailStyle,
    captionStyle = captionStyle,
    itemHeight = itemHeight,
    iconSize = iconSize,
    cornerRadius = cornerRadius,
    material = material,
    handOff = handOff,
    haptics = haptics,
    stretch = LightMenuDefaults.stretch,
)

@Composable
private fun MenuHeader(header: LightMenuHeader, colors: LightMenuColors, titleStyle: TextStyle, captionStyle: TextStyle, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            header.title,
            style = titleStyle.copy(fontWeight = FontWeight.Medium),
            color = colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (header.subtitle != null) {
            Text(header.subtitle, style = captionStyle, color = colors.secondary.copy(alpha = colors.secondary.alpha * SubtitleAlpha), maxLines = 1)
        }
    }
}

@Composable
private fun MenuItem(
    item: LightMenuItem,
    index: Int,
    entryIndex: Int,
    touch: MenuTouch,
    colors: LightMenuColors,
    labelStyle: TextStyle,
    detailStyle: TextStyle,
    itemHeight: Dp,
    iconSize: Dp,
    modifier: Modifier,
) {
    val base = if (item.destructive) colors.destructive else colors.content
    val tint by animateColorAsState(
        targetValue = when {
            !item.enabled -> base.copy(alpha = base.alpha * DisabledAlpha)
            item.destructive -> base
            index == touch.litIndex -> colors.lit
            else -> base
        },
        animationSpec = LumenMotion.effects(),
        label = "lightMenuTint",
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(itemHeight)
            .then(item.testTag?.let { Modifier.testTag(it) } ?: Modifier)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = listOfNotNull(item.label, item.trailing).joinToString(", ")
                if (item.checked) selected = true
                if (!item.enabled) disabled()
                onClick {
                    if (item.enabled) item.onClick()
                    true
                }
            }
            .onFocusChanged { touch.focus(index, it.isFocused) }
            .onKeyEvent { event ->
                val activates = event.type == KeyEventType.KeyUp && event.key in ActivationKeys
                if (activates && item.enabled) item.onClick()
                activates
            }
            .focusable(enabled = item.enabled)
            .graphicsLayer {
                val scale = 1f - RowPressDepth * touch.squish[index].value
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (item.icon != null) Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        Text(item.label, style = labelStyle, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (item.trailing != null) {
            Text(item.trailing, style = detailStyle, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        if (item.checked) Canvas(Modifier.size(CheckDot)) { drawCircle(colors.accent) }
    }
}

/**
 * What a finger does to the menu, its own or handed off: which item it lights, how the menu stretches,
 * and what lifting does. Positions are the menu's own pixels; the rows', from where they are laid out.
 */
@Stable
internal class MenuTouch(count: Int) {
    /** The finger's glow, and how lit the selector is: the only plate this light has. */
    val light = IslandLight(1)

    /** The item the selector is on or on its way to, or -1. */
    var litIndex by mutableIntStateOf(-1)
        private set

    // The selector's middle, down the menu at rest: the stretch carries it as it carries the rows.
    private val selectorY = Animatable(0f)

    // The item the keyboard is on, or -1.
    private var focused = -1

    val squish = List(count) { Squish() }

    /** How far the menu is stretched, compose-glass's own: the same motion as any glass. */
    val stretch = GlassStretchState()

    /** How it stretches; null keeps it still. */
    var config: GlassStretch? = null

    lateinit var scope: CoroutineScope
    var haptics: BounceHaptics? = null
    lateinit var density: androidx.compose.ui.unit.Density
    var enabled: (Int) -> Boolean = { false }
    var isDivider: (entry: Int) -> Boolean = { false }
    var act: (Int) -> Unit = {}
    var coordinates: LayoutCoordinates? = null

    // Where every entry is laid out, before the stretch carries it, and which entry each item is.
    private val entries = HashMap<Int, LayoutCoordinates>()
    val rowEntry = IntArray(count)

    private var active = false
    private var entered = false
    private var index = -1

    fun place(entry: Int, coordinates: LayoutCoordinates) {
        entries[entry] = coordinates
    }

    /** Entry [entry] at rest, in the menu's pixels, or null before it is laid out. */
    private fun entryRect(entry: Int): Rect? {
        val menu = coordinates?.takeIf { it.isAttached } ?: return null
        val it = entries[entry]?.takeIf { it.isAttached } ?: return null
        return menu.localBoundingBoxOf(it, clipBounds = false)
    }

    /**
     * How far entry [entry] is carried by the stretch, on each axis: all of it at the pulled edge, none at
     * the other — hung from the edge away from the finger.
     */
    fun shift(entry: Int): Offset {
        val across = stretch.horizontal.value
        val down = stretch.vertical.value
        if (across == 0f && down == 0f) return Offset.Zero
        val size = coordinates?.size ?: return Offset.Zero
        val center = (entryRect(entry) ?: return Offset.Zero).center
        return Offset(hung(across, center.x, size.width.toFloat()), hung(down, center.y, size.height.toFloat()))
    }

    private fun hung(stretch: Float, at: Float, length: Float): Float {
        if (stretch == 0f || length <= 0f) return 0f
        val share = at / length
        return stretch * (if (stretch < 0f) 1f - share else share)
    }

    /** The body this frame, in a [width] × [height] menu: longer on the pulled side, a little narrower. */
    fun body(width: Float, height: Float): Rect {
        val bounds = Rect(0f, 0f, width, height)
        return config?.let { stretch.body(bounds, it) } ?: bounds
    }

    /**
     * The selector this frame, carried by the stretch: a row's capsule, drawn out along its way and a
     * little narrower the faster it runs. It never leaves the rows: at either end it flattens instead.
     */
    fun selector(): Rect {
        // Read first: this frame's draw follows the selector, and its speed is no state of its own.
        val y = selectorY.value
        val first = rowRect(0) ?: return Rect.Zero
        val last = rowRect(rowEntry.lastIndex) ?: return Rect.Zero
        val size = coordinates?.size ?: return Rect.Zero
        val drawn = min(abs(selectorY.velocity) * SelectorDraw, first.height * SelectorMostDraw)
        val half = (first.height + drawn) / 2f
        val narrowed = drawn * SelectorNarrowing
        return Rect(
            left = first.left + narrowed,
            top = max(y - half, first.top),
            right = first.right - narrowed,
            bottom = min(y + half, last.bottom),
        ).translate(
            hung(stretch.horizontal.value, first.center.x, size.width.toFloat()),
            hung(stretch.vertical.value, y, size.height.toFloat()),
        )
    }

    /** Item [index]'s row at rest. */
    private fun rowRect(index: Int): Rect? = rowEntry.getOrNull(index)?.let(::entryRect)

    /**
     * Where the selector's middle goes with the finger at [fingerY] on item [index]: the item's own, and a
     * little of the way towards the next one as the finger nears it — never towards where there is none.
     */
    private fun selectorTarget(index: Int, fingerY: Float): Float? {
        val row = rowRect(index) ?: return null
        val off = (fingerY - row.center.y).coerceIn(-row.height / 2f, row.height / 2f)
        val neighbour = if (off < 0f) joined(index - 1) else joined(index)
        return row.center.y + if (neighbour) off * SelectorLean else 0f
    }

    /** Whether nothing but dividers is between item [index] and the one after it. */
    private fun joined(index: Int): Boolean {
        if (index < 0 || index >= rowEntry.lastIndex) return false
        return (rowEntry[index] + 1 until rowEntry[index + 1]).all { isDivider(it) }
    }

    /**
     * Sends the selector to item [index], its middle at [y], or puts it out where it is, for -1. Still
     * lit, even on its way out, it runs there from where it is, at the speed it has; out, it is there.
     */
    private fun select(index: Int, y: Float?) {
        litIndex = index
        if (index >= 0 && y != null) {
            val glide = light.lit[0].value > 0f
            scope.launch { if (glide) selectorY.animateTo(y, SelectorRun) else selectorY.snapTo(y) }
        }
        val on = if (index >= 0) 0 else -1
        if (light.litIndex != on) light.light(on, scope)
    }

    private fun rowAt(at: Offset): Int {
        val size = coordinates?.size ?: return -1
        val margin = with(density) { LetGoMargin.toPx() }
        if (at.x < -margin || at.x > size.width + margin) return -1
        var above: Rect? = null
        for (i in rowEntry.indices) {
            val row = rowRect(i) ?: continue
            if (at.y >= row.top && at.y < row.bottom) return i
            // On a divider: the nearer of the two items it parts, so that the selector never blinks.
            if (above != null && at.y >= above.bottom && at.y < row.top && joined(i - 1)) {
                return if (at.y - above.bottom < row.top - at.y) i - 1 else i
            }
            above = row
        }
        return -1
    }

    /** A finger of its own lands on the menu; a handed-off one is [start]ed wherever it is when the menu opens. */
    fun start(at: Offset, time: Long) {
        active = true
        entered = isInside(at)
        light.moveTo(at, scope, glide = light.on.value > 0f)
        hover(at)
        pull(at)
    }

    fun followInWindow(atInWindow: Offset, time: Long) {
        val menu = coordinates?.takeIf { it.isAttached } ?: return
        val at = menu.windowToLocal(atInWindow)
        if (active) follow(at, time) else start(at, time)
    }

    fun follow(at: Offset, time: Long) {
        // A handed-off finger pulls the menu only once it has been on it: it starts on what opened it.
        if (!entered) entered = isInside(at)
        light.moveTo(at, scope, glide = true)
        hover(at)
        pull(at)
    }

    // The selector goes with the finger. Into another item: that one sinks, the one before lets go
    // quietly, and the finger feels it.
    private fun hover(at: Offset) {
        val next = rowAt(at)
        select(next, if (next >= 0) selectorTarget(next, at.y) else null)
        if (next == index) return
        if (index >= 0) squish[index].let { left -> scope.launch { left.cancel() } }
        index = next
        if (next >= 0 && enabled(next)) {
            haptics?.press()
            scope.launch { squish[next].pressIn(LumenMotion.FastSpatial) }
        }
    }

    private fun isInside(at: Offset): Boolean {
        val size = coordinates?.size ?: return false
        return at.x >= 0f && at.y >= 0f && at.x <= size.width && at.y <= size.height
    }

    // The menu leans towards where the finger is, and stays leant until it lifts: towards the top above the
    // middle, towards the bottom below it, and past an edge further still, less and less. compose-glass
    // works out how far; slid off a side that does not stretch, it lets go.
    private fun pull(at: Offset) {
        if (!entered) return
        val config = config ?: return
        val size = coordinates?.size ?: return
        stretch.pullTo(config.lean(at, size.toSize(), density), config.follow, scope)
    }

    fun end(chosen: Boolean) {
        if (!active) return
        active = false
        val picked = if (chosen) index else -1
        if (index >= 0) {
            val squish = squish[index]
            scope.launch {
                if (picked >= 0 && enabled(picked)) squish.release() else squish.cancel()
            }
            // It goes out square on its item, whichever way it was leaning.
            select(index, rowRect(index)?.center?.y)
        }
        index = -1
        select(-1, null)
        if (stretch.isStretched) {
            // Back with a wobble the finger feels, on the axis pulled the most; the other goes back with it.
            val config = config ?: LightMenuDefaults.stretch
            val full = with(density) { config.most.toPx() }
            val acrossMost = abs(stretch.horizontal.value) > abs(stretch.vertical.value)
            val felt = if (acrossMost) stretch.horizontal else stretch.vertical
            val other = if (acrossMost) stretch.vertical else stretch.horizontal
            scope.launch {
                val watch = ReboundWatch(0f) { count, overshoot ->
                    haptics?.bounce(bounceStrength(overshoot, full * ReleaseFullBounce, full * ReleaseBounceFloor), landing = count == 1)
                }
                felt.animateTo(0f, config.release) { watch.frame(value, velocity) }
            }
            scope.launch { other.animateTo(0f, config.release) }
        }
        if (picked >= 0 && enabled(picked)) act(picked)
    }

    /** Reached from the keyboard, an item is lit as if a finger were on it. */
    fun focus(index: Int, focused: Boolean) {
        if (focused) {
            this.focused = index
            val row = rowRect(index)
            if (row != null) light.moveTo(row.center, scope, glide = light.on.value > 0f)
            select(index, row?.center?.y)
        } else if (this.focused == index) {
            this.focused = -1
            select(-1, null)
        }
    }
}

private data class HandOffElement(val handOff: LightMenuHandOff) : ModifierNodeElement<HandOffNode>() {
    override fun create(): HandOffNode = HandOffNode(handOff)

    override fun update(node: HandOffNode) {
        node.handOff = handOff
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "lightMenuHandOff"
    }
}

/** Watches the finger on what opens the menu, without taking it, and hands where it goes to the menu. */
private class HandOffNode(var handOff: LightMenuHandOff) : Modifier.Node(), PointerInputModifierNode, LayoutAwareModifierNode {
    private var coordinates: LayoutCoordinates? = null
    private var finger: PointerId? = null

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Final) return
        val tracked = finger
        val change = if (tracked != null) {
            pointerEvent.changes.firstOrNull { it.id == tracked }
        } else {
            pointerEvent.changes.firstOrNull { it.changedToDownIgnoreConsumed() }?.also { finger = it.id }
        } ?: return
        val at = coordinates?.takeIf { it.isAttached }?.localToWindow(change.position) ?: return
        if (change.pressed) {
            handOff.follow(at, change.uptimeMillis)
        } else {
            finger = null
            handOff.lift()
        }
    }

    override fun onCancelPointerInput() {
        if (finger != null) handOff.cancel()
        finger = null
    }
}

/** Between the menu's edge and its rows, all the way round: what makes a lit row concentric with the menu. */
private val MenuInset = 6.dp

private val CheckDot = 7.dp
private const val SubtitleAlpha = 0.6f
private const val DisabledAlpha = 0.38f

/** A row under the finger sinks this much: a wide row reads a tab's whole press as far too much. */
private const val RowPressDepth = 0.035f

/** The finger's light reaches about this many rows round it. */
private const val LightReachRows = 2.5f

/**
 * The selector from one item to the next: quick enough to stay under the finger, with a trace of give as
 * it lands. Sent on before it has arrived, it keeps its speed.
 */
private val SelectorRun = spring<Float>(dampingRatio = 0.8f, stiffness = 900f)

/** The selector leans this share of the finger's way off its item's middle: 4dp at most on a 44dp row. */
private const val SelectorLean = 0.2f

/** The selector is drawn out by the way it goes in this many seconds, up to this share of its height. */
private const val SelectorDraw = 0.02f
private const val SelectorMostDraw = 0.3f

/** And narrower on either side by this share of what it is drawn out. */
private const val SelectorNarrowing = 0.25f

/** How far off the side the finger may wander and still be on the menu, as on the islands. */
private val LetGoMargin = 48.dp

/** How strong the wobble back is felt: in full at this share of the most stretch, not below this share. */
private const val ReleaseFullBounce = 0.5f
private const val ReleaseBounceFloor = 0.06f
