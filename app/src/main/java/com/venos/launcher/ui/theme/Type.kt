package com.venos.launcher.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.venos.launcher.R
import com.venos.launcher.domain.model.FontStyleOption
import com.venos.launcher.domain.model.TextSizeOption
import com.venos.launcher.domain.model.TextWeightOption

val VenosDisplayFontFamily = FontFamily(
  Font(R.font.outfit, FontWeight.Light),
  Font(R.font.outfit, FontWeight.Normal),
  Font(R.font.outfit, FontWeight.Medium),
  Font(R.font.outfit, FontWeight.SemiBold),
)

val VenosBodyFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Light),
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
)

val SpaceGroteskFontFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Light),
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Light),
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
)

fun buildVenosTypography(
  fontStyle: FontStyleOption,
  textSize: TextSizeOption,
  textWeight: TextWeightOption,
): Typography {
  val (displayFont, bodyFont) = when (fontStyle) {
    FontStyleOption.VENOS -> VenosDisplayFontFamily to VenosBodyFontFamily
    FontStyleOption.GEOMETRIC -> SpaceGroteskFontFamily to SpaceGroteskFontFamily
    FontStyleOption.MONO -> JetBrainsMonoFontFamily to JetBrainsMonoFontFamily
    FontStyleOption.SYSTEM -> FontFamily.SansSerif to FontFamily.SansSerif
  }

  val s = textSize.scale
  val primaryWeight = when (textWeight) {
    TextWeightOption.LIGHT -> FontWeight.Light
    TextWeightOption.REGULAR -> FontWeight.Normal
    TextWeightOption.MEDIUM -> FontWeight.Medium
    TextWeightOption.BOLD -> FontWeight.SemiBold
  }
  val headingWeight = when (textWeight) {
    TextWeightOption.LIGHT -> FontWeight.Normal
    TextWeightOption.REGULAR -> FontWeight.Medium
    TextWeightOption.MEDIUM -> FontWeight.SemiBold
    TextWeightOption.BOLD -> FontWeight.Bold
  }

  return Typography(
    displayLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Light,
      fontSize = (54f * s).sp,
      lineHeight = (60f * s).sp,
      letterSpacing = (-1.0).sp,
    ),
    displaySmall = TextStyle(
      fontFamily = displayFont,
      fontWeight = headingWeight,
      fontSize = (32f * s).sp,
      lineHeight = (38f * s).sp,
      letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFont,
      fontWeight = headingWeight,
      fontSize = (24f * s).sp,
      lineHeight = (30f * s).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = headingWeight,
      fontSize = (20f * s).sp,
      lineHeight = (26f * s).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = primaryWeight,
      fontSize = (18f * s).sp,
      lineHeight = (24f * s).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = primaryWeight,
      fontSize = (16f * s).sp,
      lineHeight = (22f * s).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Normal,
      fontSize = (14f * s).sp,
      lineHeight = (20f * s).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (14f * s).sp,
      lineHeight = (20f * s).sp,
      letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (12f * s).sp,
      lineHeight = (16f * s).sp,
      letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = (11f * s).sp,
      lineHeight = (14f * s).sp,
      letterSpacing = 0.5.sp,
    ),
  )
}
