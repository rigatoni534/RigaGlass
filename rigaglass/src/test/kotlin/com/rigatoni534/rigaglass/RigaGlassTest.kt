package com.rigatoni534.rigaglass

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rigatoni534.rigaglass.material3.AlertDialog
import com.rigatoni534.rigaglass.material3.Button
import com.rigatoni534.rigaglass.material3.Checkbox
import com.rigatoni534.rigaglass.material3.Slider
import com.rigatoni534.rigaglass.material3.Surface
import com.rigatoni534.rigaglass.material3.Switch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

private val LocalWord = compositionLocalOf { "default" }

@RunWith(RobolectricTestRunner::class)
class RigaGlassTest {
    @get:Rule
    val rule = createComposeRule()

    private var tab by mutableIntStateOf(0)

    private fun shot(name: String): Bitmap {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File("build/screenshots/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bitmap
    }

    private fun tabs(glass: Boolean = true, direction: LayoutDirection = LayoutDirection.Ltr) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            MaterialTheme {
                RigaGlass(enabled = glass) {
                    GlassScaffold(
                        bottomBar = {
                            GlassTabBar(3, tab, { tab = it }, Modifier.testTag("bar")) { i, _ -> Text("Tab $i") }
                        },
                    ) { Text("Page $tab", Modifier.padding(it)) }
                }
            }
        }
    }

    private fun dragBar(from: Float, to: Float) = rule.onNodeWithTag("bar").performTouchInput {
        down(Offset(width * from, centerY))
        repeat(10) { moveTo(Offset(width * (from + (to - from) * (it + 1) / 10f), centerY)) }
        up()
    }

    @Test
    fun tappingSelectsTabs() {
        tabs()
        rule.onNodeWithText("Tab 2").performClick()
        rule.onNodeWithText("Page 2").assertExists()
        rule.onNodeWithText("Tab 2").assertIsSelected()
    }

    /** Pastaboard's bar kept the first selected tab forever, so dragging back to it did nothing. */
    @Test
    fun draggingThereAndBackSelectsBoth() {
        tabs()
        dragBar(0.17f, 0.83f)
        rule.runOnIdle { assertEquals(2, tab) }
        dragBar(0.83f, 0.17f)
        rule.runOnIdle { assertEquals(0, tab) }
    }

    @Test
    fun draggingFollowsRightToLeft() {
        tabs(direction = LayoutDirection.Rtl)
        dragBar(0.83f, 0.17f)
        rule.runOnIdle { assertEquals(2, tab) }
    }

    @Test
    fun tabBarWorksWithGlassOff() {
        tabs(glass = false)
        dragBar(0.17f, 0.83f)
        rule.runOnIdle { assertEquals(2, tab) }
        shot("tabs-plain")
    }

    @Test
    fun togglingGlassKeepsState() {
        var glass by mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                RigaGlass(enabled = glass) {
                    var n by remember { mutableIntStateOf(0) }
                    Button({ n++ }) { Text("Count $n") }
                }
            }
        }
        rule.onNodeWithText("Count 0").performClick()
        rule.runOnIdle { glass = false }
        rule.onNodeWithText("Count 1").performClick()
        rule.runOnIdle { glass = true }
        rule.onNodeWithText("Count 2").assertExists()
    }

    @Test
    fun dialogKeepsItsCallersLocalsAndCloses() {
        var open by mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                RigaGlass {
                    CompositionLocalProvider(LocalWord provides "caller") {
                        if (open) {
                            AlertDialog({ open = false }, { Button({ open = false }) { Text("OK") } }, title = { Text(LocalWord.current) })
                        }
                    }
                }
            }
        }
        rule.onNodeWithText("caller").assertExists()
        shot("dialog")
        rule.onNodeWithText("OK").performClick()
        rule.onNodeWithText("caller").assertDoesNotExist()
    }

    @Test
    fun noGlassTurnsItOffInside() {
        var inside: Boolean? = null
        var outside: Boolean? = null
        var surface = Color.Unspecified
        var expected = Color.Unspecified
        rule.setContent {
            MaterialTheme {
                expected = MaterialTheme.colorScheme.surface
                RigaGlass {
                    outside = glassActive()
                    NoGlass {
                        inside = glassActive()
                        surface = MaterialTheme.colorScheme.surface
                    }
                }
            }
        }
        rule.runOnIdle {
            assertEquals(true, outside)
            assertEquals(false, inside)
            assertEquals(expected, surface)
        }
    }

    @Test
    fun controlsWorkAndGlassIsDrawn() {
        var glass by mutableStateOf(true)
        var on by mutableStateOf(false)
        rule.setContent {
            MaterialTheme {
                RigaGlass(enabled = glass) {
                    GlassScaffold(bottomBar = { GlassTabBar(3, 1, {}) { i, _ -> Text("Tab $i") } }) {
                        Column(Modifier.padding(20.dp)) {
                            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                                Column(Modifier.padding(20.dp)) {
                                    Switch(on, { on = it }, Modifier.testTag("switch"))
                                    Checkbox(true, {})
                                    Slider(0.5f, {})
                                    Button({}) { Text("Button") }
                                }
                            }
                            Text("Lens", Modifier.padding(top = 60.dp).liquidGlass(RoundedCornerShape(40.dp)).size(160.dp).padding(50.dp))
                        }
                    }
                }
            }
        }
        rule.onNodeWithTag("switch").performClick()
        rule.onNodeWithTag("switch").assertIsOn()
        val glassy = shot("controls-glass")
        rule.runOnIdle { glass = false }
        val plain = shot("controls-plain")
        // Inside the card, away from the controls: the background shows through only with glass.
        assertNotEquals(plain.getPixel(300, 60), glassy.getPixel(300, 60))
    }
}
