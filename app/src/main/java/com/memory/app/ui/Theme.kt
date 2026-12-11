package com.memory.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.memory.app.R

val Rose = Color(0xFFE2475B)
val Gold = Color(0xFFF2B544)
val DeepRose = Color(0xFFB5303F)

val Vietnam = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_extrabold, FontWeight.ExtraBold),
)
val Hand = FontFamily(Font(R.font.patrick_hand))

private val Light = lightColorScheme(
    primary = Rose, onPrimary = Color.White, secondary = Gold,
    background = Color(0xFFFFF8F6), onBackground = Color(0xFF2A1B1F),
    surface = Color(0xFFFFF8F6), onSurface = Color(0xFF2A1B1F),
    surfaceVariant = Color(0xFFF6E9E6), onSurfaceVariant = Color(0xFF8B7378),
    surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFFFF1EE),
    outline = Color(0xFFECD3CE), outlineVariant = Color(0xFFF2E2DE),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFFF6B7D), onPrimary = Color(0xFF2A0A12), secondary = Gold,
    background = Color(0xFF170F12), onBackground = Color(0xFFF7E9E6),
    surface = Color(0xFF170F12), onSurface = Color(0xFFF7E9E6),
    surfaceVariant = Color(0xFF2A1A20), onSurfaceVariant = Color(0xFFB9A1A6),
    surfaceContainerLow = Color(0xFF221619), surfaceContainer = Color(0xFF2A1A20),
    outline = Color(0xFF4A333A), outlineVariant = Color(0xFF3A272D),
)

private val base = TextStyle(fontFamily = Vietnam)
private val Type = Typography(
    displayLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 52.sp, lineHeight = 52.sp, letterSpacing = (-0.03).em),
    headlineLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 32.sp, letterSpacing = (-0.02).em),
    headlineSmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 26.sp),
    titleLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
    titleMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = base.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = base.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
)

@Composable
fun MemoryTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)
}
