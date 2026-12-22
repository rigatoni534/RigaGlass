@file:OptIn(ExperimentalMaterial3Api::class)

package com.rigatoni534.rigaglass.sample

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rigatoni534.rigaglass.GlassScaffold
import com.rigatoni534.rigaglass.GlassStyle
import com.rigatoni534.rigaglass.GlassTabBar
import com.rigatoni534.rigaglass.RigaGlass
import com.rigatoni534.rigaglass.liquidGlass
import com.rigatoni534.rigaglass.material3.AlertDialog
import com.rigatoni534.rigaglass.material3.Button
import com.rigatoni534.rigaglass.material3.Checkbox
import com.rigatoni534.rigaglass.material3.FilledTonalButton
import com.rigatoni534.rigaglass.material3.FilterChip
import com.rigatoni534.rigaglass.material3.ModalBottomSheet
import com.rigatoni534.rigaglass.material3.OutlinedTextField
import com.rigatoni534.rigaglass.material3.RadioButton
import com.rigatoni534.rigaglass.material3.Slider
import com.rigatoni534.rigaglass.material3.Surface
import com.rigatoni534.rigaglass.material3.Switch
import com.rigatoni534.rigaglass.material3.TextButton
import com.rigatoni534.rigaglass.material3.TopAppBar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SampleTheme { SampleApp() } }
    }
}

@Composable
private fun SampleTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}

private val Tabs = listOf("Style", "Controls", "Popups")

@Composable
private fun SampleApp() {
    var glass by remember { mutableStateOf(true) }
    var style by remember { mutableStateOf(GlassStyle()) }
    var tab by remember { mutableIntStateOf(0) }

    RigaGlass(enabled = glass, style = style) {
        GlassScaffold(
            topBar = { TopAppBar(title = { Text("RigaGlass") }) },
            bottomBar = {
                GlassTabBar(count = Tabs.size, selected = tab, onSelect = { tab = it }) { i, _ ->
                    Text(Tabs[i], style = MaterialTheme.typography.labelLarge)
                }
            },
        ) { padding ->
            when (tab) {
                0 -> StylePage(padding, glass, { glass = it }, style) { style = it }
                1 -> ControlsPage(padding)
                else -> PopupsPage(padding)
            }
        }
    }
}

@Composable
private fun Page(padding: PaddingValues, content: @Composable () -> Unit) {
    // The padding goes inside the list, so it scrolls under the glass bars.
    LazyColumn(contentPadding = padding, modifier = Modifier.padding(horizontal = 16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() } }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun StylePage(
    padding: PaddingValues,
    glass: Boolean,
    onGlass: (Boolean) -> Unit,
    style: GlassStyle,
    onStyle: (GlassStyle) -> Unit,
) = Page(padding) {
    Card {
        Toggle("Liquid glass", glass, onGlass)
        Toggle("Faithful", style.faithful) { onStyle(style.copy(faithful = it)) }
        Toggle("Rainbow edges", style.rainbow) { onStyle(style.copy(rainbow = it)) }
        Toggle("Glass popups", style.popups) { onStyle(style.copy(popups = it)) }
    }
    Card {
        Text("Clarity")
        Slider(style.clarity, { onStyle(style.copy(clarity = it)) })
        Text("Blur")
        Slider(style.blur, { onStyle(style.copy(blur = it)) }, valueRange = 0f..3f)
        Text("Bend")
        Slider(style.bend, { onStyle(style.copy(bend = it)) }, valueRange = 0f..2f)
    }
    // Your own glass, on anything.
    Box(Modifier.size(120.dp).liquidGlass(CircleShape), contentAlignment = Alignment.Center) { Text("Lens") }
}

@Composable
private fun ControlsPage(padding: PaddingValues) = Page(padding) {
    var checked by remember { mutableStateOf(true) }
    var text by remember { mutableStateOf("") }
    var volume by remember { mutableFloatStateOf(0.4f) }
    Card {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ }) { Text("Filled") }
            FilledTonalButton({ }) { Text("Tonal") }
            TextButton({ }) { Text("Text") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked, { checked = it })
            RadioButton(checked, { checked = !checked })
            FilterChip(checked, { checked = !checked }, { Text("Chip") })
        }
        Slider(volume, { volume = it })
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Name") })
    }
}

@Composable
private fun PopupsPage(padding: PaddingValues) = Page(padding) {
    var dialog by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    Card {
        Button({ dialog = true }) { Text("Show dialog") }
        FilledTonalButton({ sheet = true }) { Text("Show sheet") }
    }
    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text("Liquid glass") },
            text = { Text("This pane bends the whole app behind it.") },
            confirmButton = { Button({ dialog = false }) { Text("OK") } },
        )
    }
    if (sheet) {
        ModalBottomSheet({ sheet = false }) { Text("A frosted sheet", Modifier.padding(24.dp)) }
    }
}
