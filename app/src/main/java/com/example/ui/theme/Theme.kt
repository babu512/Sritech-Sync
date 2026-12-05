package com.example.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val FieldSyncLightColorScheme = lightColorScheme(
    primary = BrandBlueLight,
    onPrimary = OnBrandBlueLight,
    primaryContainer = BrandBlueContainerLight,
    onPrimaryContainer = OnBrandBlueContainerLight,
    secondary = TextSecondaryLight,
    onSurface = TextPrimaryLight,
    onSurfaceVariant = TextSecondaryLight,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = BackgroundLight,
    surfaceContainer = SurfaceLight,
    surfaceContainerHigh = SurfaceVariantLight,
    surfaceContainerHighest = SurfaceVariantLight,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = StatusErrorLight,
    onError = OnBrandBlueLight,
    errorContainer = StatusErrorContainerLight,
    onErrorContainer = StatusErrorLight,
)

private val FieldSyncDarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = OnBrandBlueDark,
    primaryContainer = BrandBlueContainerDark,
    onPrimaryContainer = OnBrandBlueContainerDark,
    secondary = TextSecondaryDark,
    onSurface = TextPrimaryDark,
    onSurfaceVariant = TextSecondaryDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    surfaceContainerLowest = BackgroundDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = SurfaceVariantDark,
    surfaceContainerHighest = SurfaceVariantDark,
    outline = BorderDark,
    outlineVariant = BorderDark,
    error = StatusErrorDark,
    onError = OnBrandBlueDark,
    errorContainer = StatusErrorContainerDark,
    onErrorContainer = StatusErrorDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
val LocalSpacing = staticCompositionLocalOf { DefaultFieldSyncSpacing }
val LocalShapeTokens = staticCompositionLocalOf { DefaultFieldSyncShapes }
val LocalReducedMotion = staticCompositionLocalOf { false }

object FieldSyncMotion {
    const val SHORT_DURATION_MS = 150
    const val STANDARD_DURATION_MS = 200
    const val EMPHASIZED_DURATION_MS = 250
    val EaseOut: Easing = FastOutSlowInEasing

    fun <T> spec(
        reducedMotion: Boolean,
        durationMs: Int = STANDARD_DURATION_MS,
    ): TweenSpec<T> = tween(
        durationMillis = if (reducedMotion) 0 else durationMs,
        easing = EaseOut,
    )
}

object FieldSyncTheme {
    val colors: FieldSyncExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current

    val spacing: FieldSyncSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSpacing.current

    val shapes: FieldSyncShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalShapeTokens.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
fun FieldSyncTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FieldSyncDarkColorScheme else FieldSyncLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalSpacing provides DefaultFieldSyncSpacing,
        LocalShapeTokens provides DefaultFieldSyncShapes,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FieldSyncTypography,
            shapes = FieldSyncMaterialShapes,
            content = content,
        )
    }
}
