package com.huizhi.tongji_canvas.ui.theme

import androidx.compose.ui.graphics.Color

object BrandColors {
    val Blue = Color(0xFF1D5BD6)
    val BlueDark = Color(0xFF7BA7FF)
    val OnBlueDark = Color(0xFF0B1930)
    val BlueContainerLight = Color(0xFFE4EEFF)
    val OnBlueContainerLight = Color(0xFF0F3D91)
    val BlueContainerDark = Color(0xFF172C52)
    val OnBlueContainerDark = Color(0xFFC9DBFF)

    val BgLight = Color(0xFFF6F8FC)
    val BgDark = Color(0xFF0F1218)
    val CardLight = Color(0xFFFFFFFF)
    val CardDark = Color(0xFF181D27)
    val SurfaceVariantLight = Color(0xFFEEF2F8)
    val SurfaceVariantDark = Color(0xFF212836)
    val BorderLight = Color(0xFFE2E7F0)
    val BorderDark = Color(0xFF2A3242)

    val TextLight = Color(0xFF172033)
    val TextSecondaryLight = Color(0xFF5A6577)
    val TextDark = Color(0xFFEEF2F8)
    val TextSecondaryDark = Color(0xFF9AA5B8)

    val SuccessLight = Color(0xFF15803D)
    val SuccessBgLight = Color(0xFFDCFCE7)
    val SuccessDark = Color(0xFF4ADE80)
    val SuccessBgDark = Color(0xFF143322)

    val InfoLight = Color(0xFF0E7490)
    val InfoBgLight = Color(0xFFCFFAFE)
    val InfoDark = Color(0xFF22D3EE)
    val InfoBgDark = Color(0xFF12303A)

    val WarningLight = Color(0xFFB45309)
    val WarningBgLight = Color(0xFFFEF3C7)
    val WarningDark = Color(0xFFFBBF24)
    val WarningBgDark = Color(0xFF35270C)

    val DangerLight = Color(0xFFDC2626)
    val DangerBgLight = Color(0xFFFEE2E2)
    val DangerDark = Color(0xFFF87171)
    val DangerBgDark = Color(0xFF3B1616)

    val NeutralBgDark = Color(0xFF252C3A)
}

data class SemanticColors(
    val success: Color,
    val onSuccessContainer: Color,
    val successContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val neutral: Color,
    val neutralContainer: Color
)

fun semanticColors(darkTheme: Boolean): SemanticColors = if (darkTheme) {
    SemanticColors(
        success = BrandColors.SuccessDark,
        onSuccessContainer = BrandColors.SuccessDark,
        successContainer = BrandColors.SuccessBgDark,
        info = BrandColors.InfoDark,
        infoContainer = BrandColors.InfoBgDark,
        warning = BrandColors.WarningDark,
        warningContainer = BrandColors.WarningBgDark,
        danger = BrandColors.DangerDark,
        dangerContainer = BrandColors.DangerBgDark,
        neutral = BrandColors.TextSecondaryDark,
        neutralContainer = BrandColors.NeutralBgDark
    )
} else {
    SemanticColors(
        success = BrandColors.SuccessLight,
        onSuccessContainer = BrandColors.SuccessLight,
        successContainer = BrandColors.SuccessBgLight,
        info = BrandColors.InfoLight,
        infoContainer = BrandColors.InfoBgLight,
        warning = BrandColors.WarningLight,
        warningContainer = BrandColors.WarningBgLight,
        danger = BrandColors.DangerLight,
        dangerContainer = BrandColors.DangerBgLight,
        neutral = BrandColors.TextSecondaryLight,
        neutralContainer = BrandColors.SurfaceVariantLight
    )
}

@Deprecated("迁移至 MaterialTheme 与语义状态色后移除")
object CanvasPalette {
    val Mist = BrandColors.BgLight
    val Snow = BrandColors.CardLight
    val Card = BrandColors.CardLight
    val Outline = BrandColors.BorderLight
    val TextPrimary = BrandColors.TextLight
    val TextSecondary = BrandColors.TextSecondaryLight
    val Primary = BrandColors.Blue
    val PrimaryMuted = BrandColors.Blue
    val Accent = BrandColors.SuccessLight
    val Warning = BrandColors.WarningLight
    val Danger = BrandColors.DangerLight
    val Midnight = BrandColors.BgDark
    val MidnightSurface = BrandColors.CardDark
    val MidnightCard = BrandColors.SurfaceVariantDark
    val MidnightOutline = BrandColors.BorderDark
    val TextPrimaryDark = BrandColors.TextDark
    val TextSecondaryDark = BrandColors.TextSecondaryDark
    val PrimaryDark = BrandColors.BlueDark
    val PurpleAccent = BrandColors.Blue
    val PurpleAccentMuted = BrandColors.OnBlueContainerLight
    val PurpleAccentContainer = BrandColors.BlueContainerLight
    val PurpleBorderSelected = BrandColors.Blue
    val PurpleGradientStart = BrandColors.Blue
    val PurpleGradientEnd = BrandColors.Blue
    val CyanAccent = BrandColors.Blue
    val PurpleAccentDark = BrandColors.BlueDark
    val PurpleAccentMutedDark = BrandColors.OnBlueContainerDark
    val PurpleAccentContainerDark = BrandColors.BlueContainerDark
    val PurpleBorderSelectedDark = BrandColors.BlueDark
    val PurpleGradientStartDark = BrandColors.BlueDark
    val PurpleGradientEndDark = BrandColors.BlueDark
    val CyanAccentDark = BrandColors.BlueDark
    val GradientMid = BrandColors.BgLight
    val GradientEnd = BrandColors.BgLight
    val GradientMidDark = BrandColors.BgDark
    val GradientEndDark = BrandColors.BgDark
    val AddCourseSurface = BrandColors.BlueContainerLight
    val AddCourseBorder = BrandColors.BorderLight
    val DockSurface = BrandColors.CardLight
    val DockButtonSurface = BrandColors.SurfaceVariantLight
    val DockButtonText = BrandColors.TextLight
    val GradientDisabled = BrandColors.SurfaceVariantLight
    val GradientDisabledText = BrandColors.TextSecondaryLight
    val CardBorderDefault = BrandColors.BorderLight
    val AddCourseSurfaceDark = BrandColors.BlueContainerDark
    val AddCourseBorderDark = BrandColors.BorderDark
    val DockSurfaceDark = BrandColors.CardDark
    val DockButtonSurfaceDark = BrandColors.SurfaceVariantDark
    val DockButtonTextDark = BrandColors.TextSecondaryDark
    val GradientDisabledDark = BrandColors.SurfaceVariantDark
    val GradientDisabledTextDark = BrandColors.TextSecondaryDark
    val CardBorderDefaultDark = BrandColors.BorderDark
    val WarningOrange = BrandColors.WarningLight
    val WarningOrangeDark = BrandColors.WarningDark
}
