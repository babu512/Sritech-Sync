package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Palette (White & Sky Blue enterprise design system, 60-30-10 rule)
val BrandBlueLight = Color(0xFF0284C7)          // Crisp Sky Blue (WCAG AA with white)
val BrandBlueContainerLight = Color(0xFFE0F2FE) // Soft Sky Blue tint
val OnBrandBlueLight = Color(0xFFFFFFFF)
val OnBrandBlueContainerLight = Color(0xFF0369A1)

val BackgroundLight = Color(0xFFF7FBFF)         // Pure airy sky-white
val SurfaceLight = Color(0xFFFFFFFF)            // Crisp white
val SurfaceVariantLight = Color(0xFFEFF8FF)     // Subtle sky-tinted surface
val BorderLight = Color(0xFFDCEAF7)             // Crisp sky-tinted hairline border

val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)
val TextDisabledLight = Color(0xFF94A3B8)

// Status Colors (Light) - strictly for status indicators, never decorative
val StatusSuccessLight = Color(0xFF15803D)
val StatusSuccessContainerLight = Color(0xFFECFDF3)
val StatusErrorLight = Color(0xFFB91C1C)
val StatusErrorContainerLight = Color(0xFFFEF2F2)
val StatusWarningLight = Color(0xFFB45309)
val StatusWarningContainerLight = Color(0xFFFFFBEB)

// Dark Palette (matching Sky Blue accent)
val BrandBlueDark = Color(0xFF38BDF8)           // Luminous Sky Blue
val BrandBlueContainerDark = Color(0xFF0C334D)
val OnBrandBlueDark = Color(0xFF082F49)
val OnBrandBlueContainerDark = Color(0xFFBAE6FD)

val BackgroundDark = Color(0xFF0B1320)
val SurfaceDark = Color(0xFF101B2D)
val SurfaceVariantDark = Color(0xFF17253B)
val BorderDark = Color(0xFF1E324D)

val TextPrimaryDark = Color(0xFFF8FAFC)
val TextSecondaryDark = Color(0xFF94A3B8)
val TextDisabledDark = Color(0xFF64748B)

// Status Colors (Dark) - WCAG AA compliant on dark slate surfaces
val StatusSuccessDark = Color(0xFF22C55E)
val StatusSuccessContainerDark = Color(0xFF0D2818)
val StatusErrorDark = Color(0xFFF87171)
val StatusErrorContainerDark = Color(0xFF2C1215)
val StatusWarningDark = Color(0xFFFBBF24)
val StatusWarningContainerDark = Color(0xFF2B210B)

// Dedicated Media Viewer Canvas
val ViewerBackground = Color(0xFF000000)
val ViewerOverlayScrim = Color(0xB3000000)
val ViewerContentOnDark = Color(0xFFFFFFFF)

@Immutable
data class FieldSyncExtendedColors(
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val success: Color,
    val successContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val skeleton: Color,
    val viewerBackground: Color,
    val viewerOverlayScrim: Color,
    val viewerContent: Color,
    // Colorful professional KPI & pastel card tokens (white + sky blue anchored)
    val kpiSky: Color,
    val kpiSkyContainer: Color,
    val kpiIndigo: Color,
    val kpiIndigoContainer: Color,
    val kpiTeal: Color,
    val kpiTealContainer: Color,
    val kpiAmber: Color,
    val kpiAmberContainer: Color,
    val pastelHeroSky: Color,
    val pastelMintSurface: Color,
    val pastelRoseSurface: Color,
    val pastelRoseAccent: Color,
    val pastelCreamSurface: Color,
    val dockBackground: Color,
    val dockActivePill: Color,
    val dockActiveIcon: Color,
    val dockInactiveIcon: Color,
    val headerTint: Color,
)

val LightExtendedColors = FieldSyncExtendedColors(
    border = BorderLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textDisabled = TextDisabledLight,
    success = StatusSuccessLight,
    successContainer = StatusSuccessContainerLight,
    error = StatusErrorLight,
    errorContainer = StatusErrorContainerLight,
    warning = StatusWarningLight,
    warningContainer = StatusWarningContainerLight,
    skeleton = Color(0xFFE0F2FE),
    viewerBackground = ViewerBackground,
    viewerOverlayScrim = ViewerOverlayScrim,
    viewerContent = ViewerContentOnDark,
    kpiSky = Color(0xFF0284C7),
    kpiSkyContainer = Color(0xFFE0F2FE),
    kpiIndigo = Color(0xFF2563EB),
    kpiIndigoContainer = Color(0xFFDBEAFE),
    kpiTeal = Color(0xFF0D9488),
    kpiTealContainer = Color(0xFFCCFBF1),
    kpiAmber = Color(0xFFD97706),
    kpiAmberContainer = Color(0xFFFEF3C7),
    pastelHeroSky = Color(0xFFD9EEFF),
    pastelMintSurface = Color(0xFFE6F6F2),
    pastelRoseSurface = Color(0xFFFCE7F3),
    pastelRoseAccent = Color(0xFFDB2777),
    pastelCreamSurface = Color(0xFFFEF7DC),
    dockBackground = Color(0xFF0F172A),
    dockActivePill = Color(0xFFFFFFFF),
    dockActiveIcon = Color(0xFF0F172A),
    dockInactiveIcon = Color(0xFFCBD5E1),
    headerTint = Color(0xFFF7FBFF),
)

val DarkExtendedColors = FieldSyncExtendedColors(
    border = BorderDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textDisabled = TextDisabledDark,
    success = StatusSuccessDark,
    successContainer = StatusSuccessContainerDark,
    error = StatusErrorDark,
    errorContainer = StatusErrorContainerDark,
    warning = StatusWarningDark,
    warningContainer = StatusWarningContainerDark,
    skeleton = Color(0xFF1E324D),
    viewerBackground = ViewerBackground,
    viewerOverlayScrim = ViewerOverlayScrim,
    viewerContent = ViewerContentOnDark,
    kpiSky = Color(0xFF38BDF8),
    kpiSkyContainer = Color(0xFF0C334D),
    kpiIndigo = Color(0xFF60A5FA),
    kpiIndigoContainer = Color(0xFF172554),
    kpiTeal = Color(0xFF2DD4BF),
    kpiTealContainer = Color(0xFF113838),
    kpiAmber = Color(0xFFFBBF24),
    kpiAmberContainer = Color(0xFF3B280A),
    pastelHeroSky = Color(0xFF132A42),
    pastelMintSurface = Color(0xFF102A2B),
    pastelRoseSurface = Color(0xFF33182B),
    pastelRoseAccent = Color(0xFFF472B6),
    pastelCreamSurface = Color(0xFF2B2412),
    dockBackground = Color(0xFF020617),
    dockActivePill = Color(0xFF38BDF8),
    dockActiveIcon = Color(0xFF082F49),
    dockInactiveIcon = Color(0xFF94A3B8),
    headerTint = Color(0xFF0B1320),
)
