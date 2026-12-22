package com.rigatoni534.rigaglass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/** How the glass looks. Pass it to [RigaGlass]; every glass surface inside follows it. */
@Immutable
data class GlassStyle(
    /** 0 = frosted and tinted, 1 = nearly clear. */
    val clarity: Float = 0.5f,
    /** Blur multiplier. */
    val blur: Float = 1f,
    /** How much the edges bend (multiplier). */
    val bend: Float = 1f,
    /** Rainbow fringes where the glass bends. */
    val rainbow: Boolean = false,
    /** Apple's rules: glass only for navigation and controls; content (cards, lists, fields) stays solid. */
    val faithful: Boolean = false,
    /** Dialogs, sheets and menus as glass. */
    val popups: Boolean = true,
) {
    companion object {
        /** Apple's "regular" glass: only on navigation and controls. */
        val Faithful = GlassStyle(clarity = 0.45f, blur = 1.2f, faithful = true)
    }
}

/** The style glass surfaces follow here. */
val LocalGlassStyle = compositionLocalOf { GlassStyle() }

/** What glass surfaces refract. Null when glass is off. */
val LocalLiquidGlass = compositionLocalOf<Backdrop?> { null }

/** Set inside dialogs, sheets and menus: glass styling without a backdrop to bend. */
val LocalGlassFallback = compositionLocalOf { false }

/** The app's own background color under the glass (the theme's `surface` is see-through in glass mode). */
val LocalGlassBase = compositionLocalOf { Color.Transparent }

/** The whole app, recorded for popups (set only inside popups). */
internal val LocalAppBackdrop = compositionLocalOf<Backdrop?> { null }

internal val LocalGlassOverlay = compositionLocalOf<GlassOverlayHost?> { null }

/** The [RigaGlass] background, so [GlassScaffold] can put it behind the page it records too. */
private val LocalGlassBackground = compositionLocalOf<(@Composable BoxScope.() -> Unit)?> { null }

/** True when glass is on here (with or without a backdrop to bend). */
@Composable
fun glassActive(): Boolean = LocalLiquidGlass.current != null || LocalGlassFallback.current

/**
 * Turns on liquid glass for everything in [content]. Put it once, inside your `MaterialTheme` and
 * around the whole app.
 *
 * The theme's `surface` and `background` become see-through inside, so the [background] shows and
 * glass has something to bend. Their original color stays available as [LocalGlassBase].
 *
 * @param enabled false gives you the plain Material app. Safe to change at runtime.
 * @param background what's behind the app, over the theme's surface color. Draw anything here: a
 *   photo, a gradient, [GlassBlobs]. Don't put glass in it.
 */
@Composable
fun RigaGlass(
    enabled: Boolean = true,
    style: GlassStyle = GlassStyle(),
    background: @Composable BoxScope.() -> Unit = { GlassShapes() },
    content: @Composable () -> Unit,
) {
    // Movable, so switching glass on and off keeps the app's state (scroll, text, navigation).
    val latest by rememberUpdatedState(content)
    val app = remember { movableContentOf { latest() } }
    if (!enabled) {
        app()
        return
    }
    val backdrop = rememberLayerBackdrop()
    // Everything on screen, for popups to bend: they float over the whole app.
    val appLayer = rememberLayerBackdrop()
    val overlays = remember { GlassOverlayHost() }
    val base = MaterialTheme.colorScheme.surface
    CompositionLocalProvider(LocalGlassStyle provides style) {
        Box(Modifier.fillMaxSize()) {
            // Copying the whole app every frame is costly, so it's only recorded while a popup needs it.
            val recordApp = overlays.entries.isNotEmpty()
            Box(Modifier.fillMaxSize().then(if (recordApp) Modifier.layerBackdrop(appLayer) else Modifier)) {
                Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(base), content = background)
                WithSurface(Color.Transparent) {
                    CompositionLocalProvider(
                        LocalLiquidGlass provides backdrop,
                        LocalGlassBase provides base,
                        LocalGlassOverlay provides overlays,
                        LocalGlassBackground provides background,
                        content = app,
                    )
                }
            }
            for (entry in overlays.entries) key(entry) {
                // The popup's own theme and locals, from where it was called.
                val context = entry.context
                if (context != null) CompositionLocalProvider(context) {
                    WithSurface(base) {
                        CompositionLocalProvider(LocalAppBackdrop provides appLayer, content = entry.content)
                    }
                }
            }
        }
    }
}

/** The current theme with [color] as its surface and background. */
@Composable
private fun WithSurface(color: Color, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(surface = color, background = color),
        motionScheme = MaterialTheme.motionScheme,
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
        content = content,
    )
}

/**
 * A part of the app with glass turned off: the usual solid Material look, while the rest stays
 * glass. Does nothing when glass is already off.
 *
 * @param floor paints a solid background, so what's behind can't show through. Use it for whole pages.
 */
@Composable
fun NoGlass(floor: Boolean = false, content: @Composable () -> Unit) {
    if (LocalLiquidGlass.current == null) {
        content()
        return
    }
    val base = LocalGlassBase.current
    WithSurface(base) {
        CompositionLocalProvider(
            LocalLiquidGlass provides null,
            LocalGlassFallback provides false,
            LocalGlassBase provides Color.Transparent,
        ) {
            if (floor) Box(Modifier.fillMaxSize().background(base)) { content() } else content()
        }
    }
}

/**
 * A `Scaffold` whose bars bend the page scrolling under them. Glass in [topBar], [bottomBar] and
 * [floatingActionButton] refracts the page; glass in [content] refracts the app's background.
 *
 * Let the content run under the bars and use the padding as a list's `contentPadding`, so there is
 * something for the bars to bend. With glass off this is a plain `Scaffold`.
 */
@Composable
fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    if (LocalLiquidGlass.current == null) {
        Scaffold(modifier, topBar = topBar, bottomBar = bottomBar, floatingActionButton = floatingActionButton, content = content)
        return
    }
    // Glass can't bend a layer it's drawn in, so the bars get a recording of only the page.
    val page = rememberLayerBackdrop()
    val background = LocalGlassBackground.current
    val overPage: @Composable (@Composable () -> Unit) -> Unit = { bar ->
        CompositionLocalProvider(LocalLiquidGlass provides page, content = bar)
    }
    Scaffold(
        modifier,
        topBar = { overPage(topBar) },
        bottomBar = { overPage(bottomBar) },
        floatingActionButton = { overPage(floatingActionButton) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { padding ->
        Box(Modifier.fillMaxSize().layerBackdrop(page).background(LocalGlassBase.current)) {
            background?.invoke(this)
            content(padding)
        }
    }
}

/** Popups shown over the whole app in glass mode, so their glass can bend everything behind. */
internal class GlassOverlayHost {
    val entries = mutableStateListOf<GlassOverlayEntry>()
}

internal class GlassOverlayEntry {
    var context: CompositionLocalContext? by mutableStateOf(null)
    var content: @Composable () -> Unit by mutableStateOf({})
}

/**
 * Shows [content] over the whole app while this is in composition. Returns false when there's no
 * glass app to float over, so the caller falls back to a real dialog.
 */
@Composable
internal fun glassOverlay(content: @Composable () -> Unit): Boolean {
    val host = LocalGlassOverlay.current ?: return false
    if (LocalLiquidGlass.current == null || !LocalGlassStyle.current.popups) return false
    val entry = remember { GlassOverlayEntry() }
    val context = currentCompositionLocalContext
    SideEffect {
        entry.context = context
        entry.content = content
    }
    DisposableEffect(host) {
        host.entries += entry
        onDispose { host.entries -= entry }
    }
    return true
}
