package com.venos.launcher.ui.theme

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.venos.launcher.domain.model.AccentColor
import com.venos.launcher.domain.model.LauncherPreferences
import com.venos.launcher.domain.model.SurfaceCornerStyle
import com.venos.launcher.domain.model.ThemeMode

val LocalReducedMotion = compositionLocalOf { false }

private fun shapesForCornerStyle(style: SurfaceCornerStyle): Shapes = when (style) {
  SurfaceCornerStyle.SHARP -> Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
  )
  SurfaceCornerStyle.SOFT -> Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
  )
  SurfaceCornerStyle.PILLOW -> Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
  )
}

@Composable
fun rememberShouldReduceMotion(userReducedMotion: Boolean): Boolean {
  val context = LocalContext.current
  val systemAnimatorScale = remember(context) {
    try {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      )
    } catch (_: Exception) {
      1f
    }
  }
  return userReducedMotion || systemAnimatorScale == 0f
}

@Composable
fun VenosTheme(
  preferences: LauncherPreferences,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (preferences.themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT, ThemeMode.SEPIA -> false
    ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.MIDNIGHT, ThemeMode.FOREST, ThemeMode.DUSK -> true
  }

  val context = LocalContext.current
  val targetScheme = resolveColorScheme(
    themeMode = preferences.themeMode,
    isDark = isDark,
    accent = preferences.accentColor,
    dynamicDark = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      dynamicDarkColorScheme(context)
    } else null,
    dynamicLight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      dynamicLightColorScheme(context)
    } else null,
  )

  val reduceMotion = rememberShouldReduceMotion(preferences.reducedMotion)
  val animSpec: FiniteAnimationSpec<Color> = remember(reduceMotion) {
    if (reduceMotion) snap() else tween(durationMillis = 240)
  }

  val primary by animateColorAsState(targetScheme.primary, animSpec, label = "theme_primary")
  val primaryContainer by animateColorAsState(targetScheme.primaryContainer, animSpec, label = "theme_primary_container")
  val background by animateColorAsState(targetScheme.background, animSpec, label = "theme_bg")
  val surface by animateColorAsState(targetScheme.surface, animSpec, label = "theme_surface")
  val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "theme_surface_var")
  val onBackground by animateColorAsState(targetScheme.onBackground, animSpec, label = "theme_on_bg")
  val onSurface by animateColorAsState(targetScheme.onSurface, animSpec, label = "theme_on_surface")
  val onSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, animSpec, label = "theme_on_surface_var")

  val animatedScheme = targetScheme.copy(
    primary = primary,
    secondary = primary,
    primaryContainer = primaryContainer,
    background = background,
    surface = surface,
    surfaceVariant = surfaceVariant,
    onBackground = onBackground,
    onSurface = onSurface,
    onSurfaceVariant = onSurfaceVariant,
  )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val activity = view.context as? Activity ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(activity.window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  val typography = remember(preferences.fontStyle, preferences.textSize, preferences.textWeight) {
    buildVenosTypography(preferences.fontStyle, preferences.textSize, preferences.textWeight)
  }
  val shapes = remember(preferences.cornerStyle) {
    shapesForCornerStyle(preferences.cornerStyle)
  }

  CompositionLocalProvider(LocalReducedMotion provides reduceMotion) {
    MaterialTheme(
      colorScheme = animatedScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}

private data class SurfaceTokens(
  val background: Color,
  val surface: Color,
  val surfaceHigh: Color,
  val onSurface: Color,
  val onSurfaceVariant: Color,
  val outline: Color,
)

private fun surfaceTokensFor(themeMode: ThemeMode, isDark: Boolean): SurfaceTokens = when (themeMode) {
  ThemeMode.AMOLED -> SurfaceTokens(
    VenosAmoledBackground,
    VenosAmoledSurface,
    VenosAmoledSurfaceHigh,
    VenosDarkOnSurface,
    VenosDarkOnSurfaceVariant,
    VenosAmoledOutline,
  )
  ThemeMode.MIDNIGHT -> SurfaceTokens(
    VenosMidnightBackground,
    VenosMidnightSurface,
    VenosMidnightSurfaceHigh,
    VenosMidnightOnSurface,
    VenosMidnightOnSurfaceVariant,
    VenosMidnightOutline,
  )
  ThemeMode.FOREST -> SurfaceTokens(
    VenosForestBackground,
    VenosForestSurface,
    VenosForestSurfaceHigh,
    VenosForestOnSurface,
    VenosForestOnSurfaceVariant,
    VenosForestOutline,
  )
  ThemeMode.DUSK -> SurfaceTokens(
    VenosDuskBackground,
    VenosDuskSurface,
    VenosDuskSurfaceHigh,
    VenosDuskOnSurface,
    VenosDuskOnSurfaceVariant,
    VenosDuskOutline,
  )
  ThemeMode.SEPIA -> SurfaceTokens(
    VenosSepiaBackground,
    VenosSepiaSurface,
    VenosSepiaSurfaceHigh,
    VenosSepiaOnSurface,
    VenosSepiaOnSurfaceVariant,
    VenosSepiaOutline,
  )
  ThemeMode.LIGHT -> SurfaceTokens(
    VenosLightBackground,
    VenosLightSurface,
    VenosLightSurfaceHigh,
    VenosLightOnSurface,
    VenosLightOnSurfaceVariant,
    VenosLightOutline,
  )
  ThemeMode.DARK -> SurfaceTokens(
    VenosDarkBackground,
    VenosDarkSurface,
    VenosDarkSurfaceHigh,
    VenosDarkOnSurface,
    VenosDarkOnSurfaceVariant,
    VenosDarkOutline,
  )
  ThemeMode.SYSTEM -> if (isDark) {
    SurfaceTokens(
      VenosDarkBackground,
      VenosDarkSurface,
      VenosDarkSurfaceHigh,
      VenosDarkOnSurface,
      VenosDarkOnSurfaceVariant,
      VenosDarkOutline,
    )
  } else {
    SurfaceTokens(
      VenosLightBackground,
      VenosLightSurface,
      VenosLightSurfaceHigh,
      VenosLightOnSurface,
      VenosLightOnSurfaceVariant,
      VenosLightOutline,
    )
  }
}

private fun resolveColorScheme(
  themeMode: ThemeMode,
  isDark: Boolean,
  accent: AccentColor,
  dynamicDark: ColorScheme?,
  dynamicLight: ColorScheme?,
): ColorScheme {
  val tokens = surfaceTokensFor(themeMode, isDark)
  if (accent == AccentColor.DYNAMIC) {
    if (isDark && dynamicDark != null) {
      return if (themeMode == ThemeMode.DARK || themeMode == ThemeMode.SYSTEM) {
        dynamicDark
      } else {
        dynamicDark.copy(
          background = tokens.background,
          surface = tokens.surface,
          surfaceVariant = tokens.surfaceHigh,
          onBackground = tokens.onSurface,
          onSurface = tokens.onSurface,
          onSurfaceVariant = tokens.onSurfaceVariant,
          surfaceContainerLow = tokens.surface,
          surfaceContainer = tokens.surfaceHigh,
          outline = tokens.outline,
        )
      }
    }
    if (!isDark && dynamicLight != null) {
      return if (themeMode == ThemeMode.SEPIA) {
        dynamicLight.copy(
          background = tokens.background,
          surface = tokens.surface,
          surfaceVariant = tokens.surfaceHigh,
          onBackground = tokens.onSurface,
          onSurface = tokens.onSurface,
          onSurfaceVariant = tokens.onSurfaceVariant,
          surfaceContainerLow = tokens.surface,
          surfaceContainer = tokens.surfaceHigh,
          outline = tokens.outline,
        )
      } else {
        dynamicLight
      }
    }
  }

  val palette = accentPaletteFor(accent)
  return if (isDark) {
    darkColorScheme(
      primary = palette.darkPrimary,
      onPrimary = palette.darkOnPrimary,
      primaryContainer = palette.darkContainer,
      onPrimaryContainer = palette.darkOnContainer,
      secondary = palette.darkPrimary,
      onSecondary = palette.darkOnPrimary,
      secondaryContainer = tokens.surfaceHigh,
      onSecondaryContainer = tokens.onSurface,
      background = tokens.background,
      onBackground = tokens.onSurface,
      surface = tokens.surface,
      onSurface = tokens.onSurface,
      surfaceVariant = tokens.surfaceHigh,
      onSurfaceVariant = tokens.onSurfaceVariant,
      surfaceContainerLow = tokens.surface,
      surfaceContainer = tokens.surfaceHigh,
      outline = tokens.outline,
      outlineVariant = tokens.outline.copy(alpha = 0.5f),
      error = Color(0xFFF2B8B5),
      onError = Color(0xFF601410),
    )
  } else {
    lightColorScheme(
      primary = palette.lightPrimary,
      onPrimary = palette.lightOnPrimary,
      primaryContainer = palette.lightContainer,
      onPrimaryContainer = palette.lightOnContainer,
      secondary = palette.lightPrimary,
      onSecondary = palette.lightOnPrimary,
      secondaryContainer = tokens.surfaceHigh,
      onSecondaryContainer = tokens.onSurface,
      background = tokens.background,
      onBackground = tokens.onSurface,
      surface = tokens.surface,
      onSurface = tokens.onSurface,
      surfaceVariant = tokens.surfaceHigh,
      onSurfaceVariant = tokens.onSurfaceVariant,
      surfaceContainerLow = tokens.surface,
      surfaceContainer = tokens.surfaceHigh,
      outline = tokens.outline,
      outlineVariant = tokens.outline.copy(alpha = 0.5f),
      error = Color(0xFFB3261E),
      onError = Color(0xFFFFFFFF),
    )
  }
}
