package az.pdr.taqdiya2.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Tactile 0.96x press feedback over 150ms ease-out that automatically
 * disables itself when reduced motion is active or the control is disabled.
 */
fun Modifier.tactilePressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.96f
): Modifier = composed {
    if (!enabled || LocalReduceMotion.current) {
        return@composed this
    }
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = tween(durationMillis = 150, easing = EaseOut),
        label = "tactile_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    isPressed = event.changes.any { it.pressed }
                }
            }
        }
}

@Composable
fun Modifier.ambientCardShadow(
    shape: Shape = RoundedCornerShape(18.dp),
    elevation: Dp = 6.dp
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val calmElevation = if (isDark) (elevation * 0.55f) else (elevation * 0.35f)
    return if (isDark) {
        this.shadow(
            elevation = calmElevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.28f),
            spotColor = Color.Black.copy(alpha = 0.28f)
        )
    } else {
        this.shadow(
            elevation = calmElevation,
            shape = shape,
            ambientColor = primary.copy(alpha = 0.08f),
            spotColor = primary.copy(alpha = 0.06f)
        )
    }
}

@Composable
fun ambientCardBorder(): BorderStroke {
    val isDark = LocalIsDarkTheme.current
    return if (isDark) {
        BorderStroke(0.65.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    } else {
        BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f))
    }
}

/**
 * Calm deep container color for large primary banners & CTA buttons in Dark Mode
 * (prevents glaring neon fills at night while keeping Light Mode completely unchanged).
 */
@Composable
fun heroPrimaryContainerColor(): Color {
    return if (LocalIsDarkTheme.current) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
}

@Composable
fun heroPrimaryContentColor(): Color {
    return if (LocalIsDarkTheme.current) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
}

@Composable
fun heroPrimaryDarkBorder(): BorderStroke? {
    return if (LocalIsDarkTheme.current) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    } else {
        null
    }
}

private val TerracottaLightColorScheme = lightColorScheme(
    primary = SlateInkPrimaryLight,
    onPrimary = OnSlateInkPrimaryLight,
    primaryContainer = SlateInkContainerLight,
    onPrimaryContainer = OnSlateInkContainerLight,
    secondary = TerracottaSecondaryLight,
    onSecondary = OnTerracottaSecondaryLight,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = OnTerracottaContainerLight,
    tertiary = OliveTertiaryLight,
    onTertiary = OnOliveTertiaryLight,
    tertiaryContainer = OliveContainerLight,
    onTertiaryContainer = OnOliveContainerLight,
    background = LimestoneBackgroundLight,
    onBackground = OnLimestoneBackgroundLight,
    surface = IvorySurfaceLight,
    onSurface = OnIvorySurfaceLight,
    surfaceVariant = SandSurfaceVariantLight,
    onSurfaceVariant = OnSandSurfaceVariantLight,
    outline = WarmOutlineLight
)

private val TerracottaDarkColorScheme = darkColorScheme(
    primary = SlateInkPrimaryDark,
    onPrimary = OnSlateInkPrimaryDark,
    primaryContainer = SlateInkContainerDark,
    onPrimaryContainer = OnSlateInkContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = OnTerracottaSecondaryDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = OnTerracottaContainerDark,
    tertiary = OliveTertiaryDark,
    onTertiary = OnOliveTertiaryDark,
    tertiaryContainer = OliveContainerDark,
    onTertiaryContainer = OnOliveContainerDark,
    background = LimestoneBackgroundDark,
    onBackground = OnLimestoneBackgroundDark,
    surface = IvorySurfaceDark,
    onSurface = OnIvorySurfaceDark,
    surfaceVariant = SandSurfaceVariantDark,
    onSurfaceVariant = OnSandSurfaceVariantDark,
    outline = WarmOutlineDark
)

private val VibrantCobaltLightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = OnCobaltPrimaryLight,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = OnCobaltContainerLight,
    secondary = CobaltSecondaryLight,
    onSecondary = OnCobaltSecondaryLight,
    secondaryContainer = CobaltSecondaryContainerLight,
    onSecondaryContainer = OnCobaltSecondaryContainerLight,
    tertiary = CobaltTertiaryLight,
    onTertiary = OnCobaltTertiaryLight,
    tertiaryContainer = CobaltTertiaryContainerLight,
    onTertiaryContainer = OnCobaltTertiaryContainerLight,
    background = CobaltBackgroundLight,
    onBackground = OnCobaltBackgroundLight,
    surface = CobaltSurfaceLight,
    onSurface = OnCobaltSurfaceLight,
    surfaceVariant = CobaltSurfaceVariantLight,
    onSurfaceVariant = OnCobaltSurfaceVariantLight,
    outline = CobaltOutlineLight
)

private val VibrantCobaltDarkColorScheme = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = OnCobaltPrimaryDark,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = OnCobaltContainerDark,
    secondary = CobaltSecondaryDark,
    onSecondary = OnCobaltSecondaryDark,
    secondaryContainer = CobaltSecondaryContainerDark,
    onSecondaryContainer = OnCobaltSecondaryContainerDark,
    tertiary = CobaltTertiaryDark,
    onTertiary = OnCobaltTertiaryDark,
    tertiaryContainer = CobaltTertiaryContainerDark,
    onTertiaryContainer = OnCobaltTertiaryContainerDark,
    background = CobaltBackgroundDark,
    onBackground = OnCobaltBackgroundDark,
    surface = CobaltSurfaceDark,
    onSurface = OnCobaltSurfaceDark,
    surfaceVariant = CobaltSurfaceVariantDark,
    onSurfaceVariant = OnCobaltSurfaceVariantDark,
    outline = CobaltOutlineDark
)

private val KaruiAmberLightColorScheme = lightColorScheme(
    primary = KaruiAmberPrimaryLight,
    onPrimary = KaruiAmberOnPrimaryLight,
    primaryContainer = KaruiAmberPrimaryContainerLight,
    onPrimaryContainer = KaruiAmberOnPrimaryContainerLight,
    secondary = TerracottaSecondaryLight,
    onSecondary = OnTerracottaSecondaryLight,
    secondaryContainer = KaruiAmberPrimaryContainerLight,
    onSecondaryContainer = KaruiAmberOnPrimaryContainerLight,
    tertiary = OliveTertiaryLight,
    onTertiary = OnOliveTertiaryLight,
    tertiaryContainer = OliveContainerLight,
    onTertiaryContainer = OnOliveContainerLight,
    background = KaruiAmberBackgroundLight,
    onBackground = KaruiAmberOnBackgroundLight,
    surface = KaruiAmberSurfaceLight,
    onSurface = KaruiAmberOnSurfaceLight,
    surfaceVariant = KaruiAmberSurfaceVariantLight,
    onSurfaceVariant = KaruiAmberOnSurfaceVariantLight,
    outline = KaruiAmberOutlineLight
)

private val KaruiAmberDarkColorScheme = darkColorScheme(
    primary = KaruiAmberPrimaryDark,
    onPrimary = KaruiAmberOnPrimaryDark,
    primaryContainer = KaruiAmberPrimaryContainerDark,
    onPrimaryContainer = KaruiAmberOnPrimaryContainerDark,
    secondary = KaruiAmberSecondaryDark,
    onSecondary = KaruiAmberOnSecondaryDark,
    secondaryContainer = KaruiAmberSecondaryContainerDark,
    onSecondaryContainer = KaruiAmberOnSecondaryContainerDark,
    tertiary = KaruiAmberTertiaryDark,
    onTertiary = KaruiAmberOnTertiaryDark,
    tertiaryContainer = KaruiAmberTertiaryContainerDark,
    onTertiaryContainer = KaruiAmberOnTertiaryContainerDark,
    background = KaruiAmberBackgroundDark,
    onBackground = KaruiAmberOnBackgroundDark,
    surface = KaruiAmberSurfaceDark,
    onSurface = KaruiAmberOnSurfaceDark,
    surfaceVariant = KaruiAmberSurfaceVariantDark,
    onSurfaceVariant = KaruiAmberOnSurfaceVariantDark,
    outline = KaruiAmberOutlineDark
)

private val KaruiOledLightColorScheme = lightColorScheme(
    primary = KaruiOledPrimaryLight,
    onPrimary = KaruiOledOnPrimaryLight,
    primaryContainer = KaruiOledPrimaryContainerLight,
    onPrimaryContainer = KaruiOledOnPrimaryContainerLight,
    secondary = KaruiOledPrimaryLight,
    onSecondary = KaruiOledOnPrimaryLight,
    secondaryContainer = KaruiOledSurfaceVariantLight,
    onSecondaryContainer = KaruiOledOnBackgroundLight,
    tertiary = OliveTertiaryLight,
    onTertiary = OnOliveTertiaryLight,
    tertiaryContainer = OliveContainerLight,
    onTertiaryContainer = OnOliveContainerLight,
    background = KaruiOledBackgroundLight,
    onBackground = KaruiOledOnBackgroundLight,
    surface = KaruiOledSurfaceLight,
    onSurface = KaruiOledOnSurfaceLight,
    surfaceVariant = KaruiOledSurfaceVariantLight,
    onSurfaceVariant = KaruiOledOnSurfaceVariantLight,
    outline = KaruiOledOutlineLight
)

private val KaruiOledDarkColorScheme = darkColorScheme(
    primary = KaruiOledPrimaryDark,
    onPrimary = KaruiOledOnPrimaryDark,
    primaryContainer = KaruiOledPrimaryContainerDark,
    onPrimaryContainer = KaruiOledOnPrimaryContainerDark,
    secondary = KaruiOledSecondaryDark,
    onSecondary = KaruiOledOnSecondaryDark,
    secondaryContainer = KaruiOledSecondaryContainerDark,
    onSecondaryContainer = KaruiOledOnSecondaryContainerDark,
    tertiary = KaruiOledTertiaryDark,
    onTertiary = KaruiOledOnTertiaryDark,
    tertiaryContainer = KaruiOledTertiaryContainerDark,
    onTertiaryContainer = KaruiOledOnTertiaryContainerDark,
    background = KaruiOledBackgroundDark,
    onBackground = KaruiOledOnBackgroundDark,
    surface = KaruiOledSurfaceDark,
    onSurface = KaruiOledOnSurfaceDark,
    surfaceVariant = KaruiOledSurfaceVariantDark,
    onSurfaceVariant = KaruiOledOnSurfaceVariantDark,
    outline = KaruiOledOutlineDark
)

fun resolveColorScheme(colorPalette: String, darkTheme: Boolean): ColorScheme {
    return when (az.pdr.taqdiya2.util.AppThemeCatalog.normalizePalette(colorPalette)) {
        az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_VIBRANT_COBALT ->
            if (darkTheme) VibrantCobaltDarkColorScheme else VibrantCobaltLightColorScheme
        az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_KARUI_AMBER ->
            if (darkTheme) KaruiAmberDarkColorScheme else KaruiAmberLightColorScheme
        az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_KARUI_OLED ->
            if (darkTheme) KaruiOledDarkColorScheme else KaruiOledLightColorScheme
        else -> if (darkTheme) TerracottaDarkColorScheme else TerracottaLightColorScheme
    }
}

fun resolveUiScalePercent(uiScaleMode: String): Int {
    return when (uiScaleMode.trim().uppercase()) {
        "SMALL", "COMPACT" -> 88
        "NORMAL", "" -> 100
        "LARGE" -> 112
        "EXTRA_LARGE" -> 122
        else -> uiScaleMode.trim().removeSuffix("%").toIntOrNull()?.coerceIn(85, 122) ?: 100
    }
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun TaqdiyaTheme(
    themeMode: String = "LIGHT",
    uiScaleMode: String = "NORMAL",
    colorPalette: String = "TERRACOTTA",
    fontFamilyKey: String = "IBM_PLEX",
    animationMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "SYSTEM" -> systemDark
        else -> false
    }
    val colorScheme = resolveColorScheme(colorPalette, darkTheme)

    val view = LocalView.current
    val context = view.context
    val systemReduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = animationMode == "OFF" || systemReduceMotion

    if (!view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window
            if (window != null) {
                window.decorView.setBackgroundColor(colorScheme.background.toArgb())
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val typography = remember(fontFamilyKey) {
        val resolvedFamily = loadAssetFontFamilyOrFallback(
            context = context,
            fontFamilyKey = fontFamilyKey
        )
        val fontSizeScale = if (fontFamilyKey == "RUBIK") 0.91f else 1.0f
        buildAppTypography(
            primaryFontFamily = resolvedFamily,
            secondaryFontFamily = resolvedFamily,
            fontSizeScale = fontSizeScale
        )
    }

    val baseDensity = LocalDensity.current
    val scalePercent = resolveUiScalePercent(uiScaleMode)
    val effectiveFontScale = (scalePercent / 100f).coerceIn(0.85f, 1.22f)
    val uiElementScale = (1f + (effectiveFontScale - 1f) * 0.25f).coerceIn(0.95f, 1.06f)
    val scaledDensity = Density(
        density = baseDensity.density * uiElementScale,
        fontScale = effectiveFontScale / uiElementScale
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides scaledDensity,
        LocalIsDarkTheme provides darkTheme,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
