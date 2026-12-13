package com.aether.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CyanHolo = Color(0xFF00F0FF)
val ElectricBlue = Color(0xFF0077FF)
val DeepSpaceBg = Color(0xFF050A14)
val GlassDarkSurface = Color(0xCC0D172A)
val GlassLightSurface = Color(0xE6F0F7FF)

private val AetherDarkColorScheme = darkColorScheme(
    primary = CyanHolo,
    secondary = ElectricBlue,
    background = DeepSpaceBg,
    surface = GlassDarkSurface,
    onPrimary = Color(0xFF00141A),
    onBackground = Color(0xFFE6F4FF),
    onSurface = Color(0xFFE6F4FF),
    outline = Color(0x4D00F0FF)
)

private val AetherLightColorScheme = lightColorScheme(
    primary = Color(0xFF0066CC),
    secondary = Color(0xFF0099B8),
    background = Color(0xFFEBF4FC),
    surface = GlassLightSurface,
    onPrimary = Color.White,
    onBackground = Color(0xFF0A192F),
    onSurface = Color(0xFF0A192F),
    outline = Color(0x660066CC)
)

@Composable
fun AetherTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) AetherDarkColorScheme else AetherLightColorScheme, content = content)
}
