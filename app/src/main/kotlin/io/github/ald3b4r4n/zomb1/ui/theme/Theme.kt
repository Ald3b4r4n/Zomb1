package io.github.ald3b4r4n.zomb1.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Paleta da marca: verde tóxico, vermelho-sangue e grafite, como neon num galpão abandonado. */
object Brand {
    val Toxic = Color(0xFF9BE15D)
    val ToxicLight = Color(0xFFC8F59B)
    val ToxicDark = Color(0xFF4F8A2B)
    val Blood = Color(0xFFE5383B)
    val BloodDark = Color(0xFF7A1015)
    val Rust = Color(0xFFE07A2E)
    val Steel = Color(0xFF9AA3AD)
    val Ink = Color(0xFF09090B)
    val Coal = Color(0xFF111114)
    val Ash = Color(0xFF1A1B20)
    val Bone = Color(0xFFEDE9DF)

    val hero = Brush.linearGradient(listOf(Color(0xFF1C2A14), Color(0xFF16161A), Color(0xFF3A0D10)))
    val toxic = Brush.horizontalGradient(listOf(ToxicDark, Toxic, ToxicLight))
    val blood = Brush.horizontalGradient(listOf(BloodDark, Blood, Color(0xFFFF6B5E)))
}

@Immutable
data class Zomb1Colors(val isDark: Boolean, val card: Color, val cardBorder: Color, val muted: Color, val track: Color)

val LocalZomb1Colors = staticCompositionLocalOf { Zomb1Colors(true, Color.Black, Color.Black, Color.Gray, Color.DarkGray) }

private val DarkScheme = darkColorScheme(
    primary = Brand.Toxic,
    onPrimary = Color(0xFF0E2000),
    primaryContainer = Color(0xFF233A12),
    onPrimaryContainer = Brand.ToxicLight,
    secondary = Brand.Blood,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A1216),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Brand.Rust,
    background = Brand.Ink,
    onBackground = Brand.Bone,
    surface = Brand.Coal,
    onSurface = Brand.Bone,
    surfaceVariant = Color(0xFF22232A),
    onSurfaceVariant = Color(0xFFB4B1A8),
    surfaceContainer = Color(0xFF141418),
    surfaceContainerHigh = Color(0xFF1B1C21),
    surfaceContainerHighest = Color(0xFF24252B),
    outline = Color(0xFF45463F),
    outlineVariant = Color(0xFF2A2B30),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0000),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF3E7A1A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5BC),
    onPrimaryContainer = Color(0xFF0E2000),
    secondary = Color(0xFFB3201F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF410002),
    tertiary = Color(0xFFA04F12),
    background = Color(0xFFF4F2EC),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFFCFBF7),
    onSurface = Color(0xFF1A1C18),
    surfaceVariant = Color(0xFFE6E4DA),
    onSurfaceVariant = Color(0xFF4F5148),
    surfaceContainer = Color(0xFFEFEDE6),
    surfaceContainerHigh = Color(0xFFE9E7E0),
    surfaceContainerHighest = Color(0xFFE3E1DA),
    outline = Color(0xFFC6C4BA),
    outlineVariant = Color(0xFFDEDCD2),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val base = Typography()
private val Zomb1Typography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
)

@Composable
fun Zomb1Theme(dark: Boolean, content: @Composable () -> Unit) {
    val extra = if (dark) {
        Zomb1Colors(true, Color(0xFF15161A), Color(0xFF2A2C31), Color(0xFF8F8C83), Color(0xFF26282D))
    } else {
        Zomb1Colors(false, Color.White, Color(0xFFE0DED4), Color(0xFF6E6C63), Color(0xFFE6E4DA))
    }
    CompositionLocalProvider(LocalZomb1Colors provides extra) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = Zomb1Typography, content = content)
    }
}
