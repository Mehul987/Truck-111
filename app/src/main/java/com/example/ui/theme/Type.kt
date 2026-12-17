package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppLanguage

val InterFontFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold)
)

val DevanagariFontFamily = FontFamily(
  Font(R.font.noto_sans_devanagari, FontWeight.Normal),
  Font(R.font.noto_sans_devanagari, FontWeight.Medium),
  Font(R.font.noto_sans_devanagari, FontWeight.Bold)
)

val GujaratiFontFamily = FontFamily(
  Font(R.font.noto_sans_gujarati, FontWeight.Normal),
  Font(R.font.noto_sans_gujarati, FontWeight.Medium),
  Font(R.font.noto_sans_gujarati, FontWeight.Bold)
)

fun buildFleetTypography(language: AppLanguage, largeText: Boolean): Typography {
  val family = when (language) {
    AppLanguage.EN -> InterFontFamily
    AppLanguage.HI -> DevanagariFontFamily
    AppLanguage.GU -> GujaratiFontFamily
  }
  val scale = if (largeText) 1.15f else 1.0f

  return Typography(
    displaySmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = (28f * scale).sp,
      lineHeight = (34f * scale).sp
    ),
    headlineMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = (24f * scale).sp,
      lineHeight = (30f * scale).sp
    ),
    headlineSmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = (20f * scale).sp,
      lineHeight = (26f * scale).sp
    ),
    titleLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = (18f * scale).sp,
      lineHeight = (24f * scale).sp
    ),
    titleMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = (16f * scale).sp,
      lineHeight = (22f * scale).sp
    ),
    bodyLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = (16f * scale).sp,
      lineHeight = (22f * scale).sp
    ),
    bodyMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = (14f * scale).sp,
      lineHeight = (20f * scale).sp
    ),
    labelLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = (14f * scale).sp,
      lineHeight = (18f * scale).sp
    ),
    labelMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = (12f * scale).sp,
      lineHeight = (16f * scale).sp
    ),
    labelSmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = (11f * scale).sp,
      lineHeight = (14f * scale).sp
    )
  )
}
