package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage

@Immutable
data class SemanticColors(
  val success: Color = SuccessGreen,
  val onSuccess: Color = Color.White,
  val successContainer: Color = SuccessContainer,
  val danger: Color = DangerRed,
  val onDanger: Color = Color.White,
  val dangerContainer: Color = DangerContainer,
  val warning: Color = WarningOrange,
  val onWarning: Color = Color.White,
  val warningContainer: Color = WarningContainer,
  val info: Color = InfoBlue,
  val onInfo: Color = Color.White,
  val infoContainer: Color = InfoContainer,
  val textSecondary: Color = TextSecondary
)

val LocalSemanticColors = staticCompositionLocalOf { SemanticColors() }

private val TruckKhataLightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = Color.White,
  primaryContainer = NavyContainer,
  onPrimaryContainer = NavyPrimary,
  secondary = SaffronAmber,
  onSecondary = NavyPrimary,
  secondaryContainer = SaffronContainer,
  onSecondaryContainer = NavyPrimary,
  tertiary = InfoBlue,
  onTertiary = Color.White,
  tertiaryContainer = InfoContainer,
  onTertiaryContainer = NavyPrimary,
  background = CanvasBackground,
  onBackground = TextPrimary,
  surface = CardSurface,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceVariant,
  onSurfaceVariant = TextSecondary,
  outline = BorderOutline,
  error = DangerRed,
  onError = Color.White,
  errorContainer = DangerContainer,
  onErrorContainer = DangerRed
)

private val TruckKhataShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp)
)

@Composable
fun TruckKhataTheme(
  language: AppLanguage = AppLanguage.EN,
  largeText: Boolean = false,
  content: @Composable () -> Unit
) {
  val typography = buildFleetTypography(language = language, largeText = largeText)
  CompositionLocalProvider(LocalSemanticColors provides SemanticColors()) {
    MaterialTheme(
      colorScheme = TruckKhataLightColorScheme,
      typography = typography,
      shapes = TruckKhataShapes,
      content = content
    )
  }
}
