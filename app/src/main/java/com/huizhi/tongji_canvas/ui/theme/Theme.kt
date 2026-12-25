package com.huizhi.tongji_canvas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = BrandColors.Blue,
    onPrimary = Color.White,
    primaryContainer = BrandColors.BlueContainerLight,
    onPrimaryContainer = BrandColors.OnBlueContainerLight,
    secondary = BrandColors.TextSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = BrandColors.SurfaceVariantLight,
    onSecondaryContainer = BrandColors.TextLight,
    tertiary = BrandColors.InfoLight,
    background = BrandColors.BgLight,
    onBackground = BrandColors.TextLight,
    surface = BrandColors.CardLight,
    onSurface = BrandColors.TextLight,
    surfaceVariant = BrandColors.SurfaceVariantLight,
    onSurfaceVariant = BrandColors.TextSecondaryLight,
    outline = BrandColors.BorderLight,
    outlineVariant = BrandColors.BorderLight,
    error = BrandColors.DangerLight,
    onError = Color.White,
    errorContainer = BrandColors.DangerBgLight,
    onErrorContainer = BrandColors.DangerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandColors.BlueDark,
    onPrimary = BrandColors.OnBlueDark,
    primaryContainer = BrandColors.BlueContainerDark,
    onPrimaryContainer = BrandColors.OnBlueContainerDark,
    secondary = BrandColors.TextSecondaryDark,
    onSecondary = BrandColors.BgDark,
    secondaryContainer = BrandColors.SurfaceVariantDark,
    onSecondaryContainer = BrandColors.TextDark,
    tertiary = BrandColors.InfoDark,
    background = BrandColors.BgDark,
    onBackground = BrandColors.TextDark,
    surface = BrandColors.CardDark,
    onSurface = BrandColors.TextDark,
    surfaceVariant = BrandColors.SurfaceVariantDark,
    onSurfaceVariant = BrandColors.TextSecondaryDark,
    outline = BrandColors.BorderDark,
    outlineVariant = BrandColors.BorderDark,
    error = BrandColors.DangerDark,
    onError = BrandColors.BgDark,
    errorContainer = BrandColors.DangerBgDark,
    onErrorContainer = BrandColors.DangerDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BatchTJTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
