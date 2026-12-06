package com.example.properbcn.ui.home

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.properbcn.domain.model.MetroLine

object ProperBrandColors {
    val blue = Color(0xFF495DFE)
    val violet = Color(0xFF8F49FE)
    val cyan = Color(0xFF49B8FE)
    val refreshPurple = Color(0xFF6730E8)
    val favoriteLavender = Color(0xFFD9C5FF)
    val favoriteIconPurple = Color(0xFF6031C4)
    val darkContent = Color(0xFF111318)
}

object ProperSemanticTextColors {
    val secondaryLight = Color(0xFF5F6068)
    val secondaryDark = Color(0xFFB5B6C0)
}

object ProperStationSurfaceColors {
    val backgroundLight = Color(0xFFF7F6FC)
    val backgroundDark = Color(0xFF0E1016)
}

@Composable
fun properStationsBackgroundColor(): Color =
    if (isSystemInDarkTheme()) ProperStationSurfaceColors.backgroundDark
    else ProperStationSurfaceColors.backgroundLight

@Composable
fun properSecondaryTextColor(): Color =
    if (isSystemInDarkTheme()) ProperSemanticTextColors.secondaryDark
    else ProperSemanticTextColors.secondaryLight

object TmbLineColors {
    // TMB line colors remain separate from Proper BCN brand colors.
    val l5 = Color(0xFF1763C6)

    fun forLine(lineCode: Int): Color = when (lineCode) {
        5 -> l5
        else -> ProperBrandColors.blue
    }

    fun contentColor(lineColor: Color): Color =
        if (lineColor.luminance() < 0.45f) Color.White else ProperBrandColors.darkContent
}

object UrbanContrastLineColors {
    val l1 = Color(0xFFF52243)
    val l2 = Color(0xFF8725E8)
    val l3 = Color(0xFF00B85A)
    val l4 = Color(0xFFFFD600)
    val l5 = Color(0xFF294BFA)
    val l9Sud = Color(0xFFFF6500)

    fun forLine(line: MetroLine): Color {
        val name = line.name.uppercase().replace(" ", "")
        return when {
            name == "L1" -> l1
            name == "L2" -> l2
            name == "L3" -> l3
            name == "L4" -> l4
            name == "L5" -> l5
            name == "L9S" || name == "L9SUD" -> l9Sud
            else -> line.colorHex.toColorOrNull() ?: ProperBrandColors.blue
        }
    }

    fun contentColor(background: Color): Color {
        val dark = ProperBrandColors.darkContent
        val light = Color.White
        return if (contrastRatio(background, dark) >= contrastRatio(background, light)) dark else light
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val firstLuminance = first.luminance()
        val secondLuminance = second.luminance()
        return (maxOf(firstLuminance, secondLuminance) + 0.05f) /
            (minOf(firstLuminance, secondLuminance) + 0.05f)
    }
}

private fun String?.toColorOrNull(): Color? = try {
    this?.let { Color(android.graphics.Color.parseColor("#$it")) }
} catch (_: IllegalArgumentException) {
    null
}

private val ProperLightColors = lightColorScheme(
    primary = ProperBrandColors.blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFABC7FF),
    onPrimaryContainer = ProperBrandColors.darkContent,
    secondary = ProperBrandColors.violet,
    onSecondary = Color.White,
    tertiary = ProperBrandColors.cyan,
    onTertiary = ProperBrandColors.darkContent,
    tertiaryContainer = ProperBrandColors.cyan,
    onTertiaryContainer = ProperBrandColors.darkContent,
    surface = Color(0xFFF8F7FF),
    surfaceContainerLowest = Color.White,
    surfaceContainer = Color(0xFFF0F0F8),
    surfaceContainerLow = Color(0xFFF7F6FC),
    onSurface = ProperBrandColors.darkContent,
    onSurfaceVariant = Color(0xFF45464F),
    outline = Color(0xFF767780),
    surfaceContainerHigh = Color(0xFFE8E9F2),
    surfaceContainerHighest = Color(0xFFE2E3EC)
)

private val ProperDarkColors = darkColorScheme(
    primary = Color(0xFFB9C4FF),
    onPrimary = Color(0xFF101B70),
    primaryContainer = Color(0xFFABC7FF),
    onPrimaryContainer = ProperBrandColors.darkContent,
    secondary = Color(0xFFD2B9FF),
    onSecondary = Color(0xFF2A005D),
    tertiary = Color(0xFF9DDEFF),
    onTertiary = Color(0xFF00344A),
    tertiaryContainer = ProperBrandColors.cyan,
    onTertiaryContainer = ProperBrandColors.darkContent,
    surface = Color(0xFF0E1016),
    surfaceContainer = Color(0xFF1D1F26),
    surfaceContainerLow = Color(0xFF191B21),
    onSurface = Color(0xFFE3E2E9),
    onSurfaceVariant = Color(0xFFC5C6D0),
    outline = Color(0xFF8F9099),
    surfaceContainerHigh = Color(0xFF282A33),
    surfaceContainerHighest = Color(0xFF33353E)
)

@Composable
fun ProperBcnTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) ProperDarkColors else ProperLightColors,
        content = content
    )
}

