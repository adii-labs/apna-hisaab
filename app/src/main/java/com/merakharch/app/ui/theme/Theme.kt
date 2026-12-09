package com.merakharch.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.merakharch.app.data.ThemeMode

val BrandBlue = Color(0xFF1A6BFF)
val BrandBlueDeep = Color(0xFF0047CC)
val IncomeGreen = Color(0xFF18B852)
val ExpenseRed = Color(0xFFEE4444)
val TransferBlue = Color(0xFF1A73E8)
val WarningAmber = Color(0xFFF59E0B)

// Tinted surface helpers matching the fintech UI mockups
val DarkBg = Color(0xFF0D111A)
val DarkCard = Color(0xFF161C28)
val DarkCardElevated = Color(0xFF1E2636)
val LightBg = Color(0xFFF4F7FB)
val LightCard = Color(0xFFFFFFFF)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0C2D6B),
    secondary = TransferBlue,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = Color(0xFF0F172A),
    surface = LightCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE5ECF6),
    onSurfaceVariant = Color(0xFF5A677D),
    outline = Color(0xFFD5DFEE),
    error = ExpenseRed
)

private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172C54),
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF082F49),
    background = DarkBg,
    onBackground = Color(0xFFF8FAFC),
    surface = DarkCard,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283347),
    error = Color(0xFFF87171)
)

@Composable
fun MeraKharchTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content
    )
}
