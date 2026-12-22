# RigaGlass

Liquid glass for Jetpack Compose apps, extracted from
[Pastaboard](https://github.com/rigatoni534/Pastaboard). Glass surfaces blur, bend and brighten
whatever is behind them, and you can turn it all off for the plain Material 3 look.

**Version: 0.1.0** (early; the API may still change)

## Setup

You need `minSdk` 26, `compileSdk` 37.2 and Jetpack Compose with Material 3.

```kotlin
compileSdk { version = release(37) { minorApiLevel = 2 } }
```

RigaGlass isn't on Maven Central yet. Clone it next to your app and add it to your app's
`settings.gradle.kts`:

```kotlin
includeBuild("../RigaGlass")
```

Then depend on it in your module's `build.gradle.kts`:

```kotlin
implementation("com.rigatoni534:rigaglass:0.1.0")
```

## Use it

**1. Wrap your app** once, inside your theme:

```kotlin
MaterialTheme {
    RigaGlass {
        MyApp()
    }
}
```

**2. Swap your imports.** The components have the same names as Material 3's:

```diff
-import androidx.compose.material3.Button
+import com.rigatoni534.rigaglass.material3.Button
```

**3. Put glass on anything else** with a modifier:

```kotlin
Box(Modifier.size(120.dp).liquidGlass(CircleShape))
```

### Glass bars

Bars in a `GlassScaffold` bend the page scrolling under them. Pass the padding to your list as
`contentPadding`, so it really does scroll under:

```kotlin
GlassScaffold(
    bottomBar = {
        GlassTabBar(count = tabs.size, selected = tab, onSelect = { tab = it }) { i, selected ->
            Text(tabs[i])
        }
    },
) { padding ->
    LazyColumn(contentPadding = padding) { /* ... */ }
}
```

You can tap the tab bar, or grab the pill and slide it.

### Change the look

```kotlin
RigaGlass(
    enabled = settings.glass,                  // false = plain Material 3
    style = GlassStyle(clarity = 0.8f, rainbow = true),
    background = { GlassBlobs() },             // or your own image, gradient, ...
) { MyApp() }
```

| `GlassStyle` | Default | What it does |
|---|---|---|
| `clarity` | `0.5` | 0 is frosted and tinted, 1 is nearly clear |
| `blur` | `1` | Blur multiplier |
| `bend` | `1` | How much the edges bend |
| `rainbow` | `false` | Rainbow fringes at the edges |
| `faithful` | `false` | Apple's way: glass only on navigation and controls, not cards or text fields |
| `popups` | `true` | Glass dialogs, sheets and menus |

`GlassStyle.Faithful` is a ready-made preset. Use `NoGlass { }` to keep part of your app solid.

## What's included

In `com.rigatoni534.rigaglass.material3`: `Button`, `FilledTonalButton`, `OutlinedButton`,
`TextButton`, `IconButton`, `FilledIconButton`, `FilledTonalIconButton`, `ToggleButton`,
`FilterChip`, `Switch`, `RadioButton`, `Checkbox`, `Slider`, `Surface`, `OutlinedTextField`,
`TopAppBar`, `LargeFlexibleTopAppBar`, `AlertDialog`, `DatePickerDialog`, `ModalBottomSheet` and
`DropdownMenu`.

They take Material's most used parameters, not all of them. If you need one that's missing (custom
`colors`, say), keep the Material import for that component; both work side by side.

## Good to know

- **Android version matters.** Bending needs Android 13, blur needs Android 12. Older phones get
  tinted, see-through surfaces.
- **`surface` and `background` are see-through** inside `RigaGlass`. For the original color, use
  `LocalGlassBase.current`.
- **Only rounded shapes bend.** Rounded rectangles and circles bend at the edges; other shapes just blur.
- **Sheets, menus and date pickers** are separate windows, so they're frosted instead of bending
  the app. `AlertDialog` does bend it.
- **Glass costs GPU time.** Go easy on it in long lists.

## Develop

`sample/` is a demo app with every setting. `./gradlew :sample:installDebug` puts it on a phone, and
`./gradlew :rigaglass:testDebugUnitTest` runs the tests and saves screenshots to
`rigaglass/build/screenshots`.

## Credits

- **[Pastaboard](https://github.com/rigatoni534/Pastaboard)** by rigatoni534: where the glass
  components, tab bar and backgrounds come from.
- **[Backdrop](https://github.com/Kyant0/AndroidLiquidGlass)** by Kyant (Apache 2.0): the engine
  behind the blur, lens and highlight effects. RigaGlass uses it as a dependency.
- **[Material Symbols](https://fonts.google.com/icons)** by Google (Apache 2.0): the check icon.
- **[Gradle](https://gradle.org)** (Apache 2.0): the build wrapper.

## Contributors

- [rigatoni534](https://github.com/rigatoni534)
- [WeWaffles](https://github.com/WeWaffles)
- [Claude](https://claude.com/claude-code)

## License

[MIT](LICENSE). The check icon and the Gradle wrapper are under the
[Apache License 2.0](licenses/Apache-2.0.txt), as is Backdrop, which your app will include.
