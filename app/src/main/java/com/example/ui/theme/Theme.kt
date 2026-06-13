package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = CyberMint,
    secondary = CyberCyan,
    tertiary = CyberPink,
    background = CoalDark,
    surface = CarbonGray,
    onPrimary = CoalDark,
    onSecondary = CoalDark,
    onTertiary = TextWhite,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

private val LightColorScheme = DarkColorScheme // Always maintain full high-contrast dark cockpit aesthetic

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force premium dark aesthetic
  dynamicColor: Boolean = false, // Disable Android dynamic colors to preserve our tailored style
  content: @Composable () -> Unit,
) {
  MaterialTheme(colorScheme = DarkColorScheme, typography = Typography, content = content)
}
