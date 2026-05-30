package com.example.myitems.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = LimeGreen,
  secondary = TextSecondary,
  tertiary = OrangeAlert,
  background = DarkBg,
  surface = CardBg,
  onPrimary = Color.Black,
  onSecondary = Color.White,
  onBackground = TextPrimary,
  onSurface = TextPrimary
)

private val LightColorScheme = lightColorScheme(
  primary = LimeGreen,
  secondary = TextSecondaryLight,
  tertiary = OrangeAlert,
  background = LightBg,
  surface = LightCardBg,
  onPrimary = Color.White,
  onSecondary = Color.Black,
  onBackground = TextPrimaryLight,
  onSurface = TextPrimaryLight
)

@Composable
fun MyItemsTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
