package com.venos.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import com.venos.launcher.domain.model.AccentColor

// Light base palette — warm alabaster paper & deep slate ink
val VenosLightBackground = Color(0xFFF7F9FD)
val VenosLightSurface = Color(0xFFF0F4F9)
val VenosLightSurfaceHigh = Color(0xFFE9EEF4)
val VenosLightOnSurface = Color(0xFF2C3339)
val VenosLightOnSurfaceVariant = Color(0xFF586066)
val VenosLightOutline = Color(0xFFABB3B9)

// Dark base palette — calm nocturnal slate
val VenosDarkBackground = Color(0xFF0B0F11)
val VenosDarkSurface = Color(0xFF0F1417)
val VenosDarkSurfaceHigh = Color(0xFF151A1E)
val VenosDarkOnSurface = Color(0xFFDFE6ED)
val VenosDarkOnSurfaceVariant = Color(0xFFA4ACB3)
val VenosDarkOutline = Color(0xFF41494E)

// True-black AMOLED surface overrides
val VenosAmoledBackground = Color(0xFF000000)
val VenosAmoledSurface = Color(0xFF0A0C10)
val VenosAmoledSurfaceHigh = Color(0xFF141820)
val VenosAmoledOutline = Color(0xFF2D333D)

// Warm Paper (Sepia) light palette
val VenosSepiaBackground = Color(0xFFF6EFE2)
val VenosSepiaSurface = Color(0xFFEDE3D2)
val VenosSepiaSurfaceHigh = Color(0xFFE3D6C0)
val VenosSepiaOnSurface = Color(0xFF261F18)
val VenosSepiaOnSurfaceVariant = Color(0xFF635749)
val VenosSepiaOutline = Color(0xFFCBBCA6)

// Midnight Navy dark palette
val VenosMidnightBackground = Color(0xFF0B101B)
val VenosMidnightSurface = Color(0xFF121A2B)
val VenosMidnightSurfaceHigh = Color(0xFF1B263C)
val VenosMidnightOnSurface = Color(0xFFEBF0FA)
val VenosMidnightOnSurfaceVariant = Color(0xFFA2B0C9)
val VenosMidnightOutline = Color(0xFF33425E)

// Deep Forest dark palette
val VenosForestBackground = Color(0xFF0B1410)
val VenosForestSurface = Color(0xFF122019)
val VenosForestSurfaceHigh = Color(0xFF1B2E24)
val VenosForestOnSurface = Color(0xFFEAF3EE)
val VenosForestOnSurfaceVariant = Color(0xFFA2B9AC)
val VenosForestOutline = Color(0xFF324D3F)

// Warm Dusk dark palette
val VenosDuskBackground = Color(0xFF141017)
val VenosDuskSurface = Color(0xFF1E1822)
val VenosDuskSurfaceHigh = Color(0xFF29212E)
val VenosDuskOnSurface = Color(0xFFF3ECF6)
val VenosDuskOnSurfaceVariant = Color(0xFFB7ABC0)
val VenosDuskOutline = Color(0xFF473B50)

data class AccentPalette(
  val lightPrimary: Color,
  val lightOnPrimary: Color,
  val lightContainer: Color,
  val lightOnContainer: Color,
  val darkPrimary: Color,
  val darkOnPrimary: Color,
  val darkContainer: Color,
  val darkOnContainer: Color,
)

fun accentPaletteFor(accent: AccentColor): AccentPalette = when (accent) {
  AccentColor.DYNAMIC -> AccentPalette(
    lightPrimary = Color(0xFF2F6582),
    lightOnPrimary = Color(0xFFF4F9FF),
    lightContainer = Color(0xFFA7DBFD),
    lightOnContainer = Color(0xFF114E6A),
    darkPrimary = Color(0xFFA5CCE5),
    darkOnPrimary = Color(0xFF1C4459),
    darkContainer = Color(0xFF31576D),
    darkOnContainer = Color(0xFFC7E8FF),
  )
  AccentColor.SAGE -> AccentPalette(
    lightPrimary = Color(0xFF2F6582),
    lightOnPrimary = Color(0xFFF4F9FF),
    lightContainer = Color(0xFFA7DBFD),
    lightOnContainer = Color(0xFF114E6A),
    darkPrimary = Color(0xFFA5CCE5),
    darkOnPrimary = Color(0xFF1C4459),
    darkContainer = Color(0xFF31576D),
    darkOnContainer = Color(0xFFC7E8FF),
  )
  AccentColor.TEAL -> AccentPalette(
    lightPrimary = Color(0xFF0F6D80),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFC7EBF2),
    lightOnContainer = Color(0xFF04343E),
    darkPrimary = Color(0xFF7AD2E3),
    darkOnPrimary = Color(0xFF033540),
    darkContainer = Color(0xFF0F4E5C),
    darkOnContainer = Color(0xFFC7EBF2),
  )
  AccentColor.COBALT -> AccentPalette(
    lightPrimary = Color(0xFF2E5999),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFD7E3F8),
    lightOnContainer = Color(0xFF0F2A52),
    darkPrimary = Color(0xFF9EC0F7),
    darkOnPrimary = Color(0xFF0C2B57),
    darkContainer = Color(0xFF1E4074),
    darkOnContainer = Color(0xFFD7E3F8),
  )
  AccentColor.EMERALD -> AccentPalette(
    lightPrimary = Color(0xFF216D43),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFCBEBD6),
    lightOnContainer = Color(0xFF0A361E),
    darkPrimary = Color(0xFF85D6A6),
    darkOnPrimary = Color(0xFF06381D),
    darkContainer = Color(0xFF15502F),
    darkOnContainer = Color(0xFFCBEBD6),
  )
  AccentColor.AMBER -> AccentPalette(
    lightPrimary = Color(0xFF8F5A12),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFF9E2BC),
    lightOnContainer = Color(0xFF3E2402),
    darkPrimary = Color(0xFFE7BA73),
    darkOnPrimary = Color(0xFF432802),
    darkContainer = Color(0xFF633E08),
    darkOnContainer = Color(0xFFF9E2BC),
  )
  AccentColor.GOLD -> AccentPalette(
    lightPrimary = Color(0xFF8A6500),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFFAE6AD),
    lightOnContainer = Color(0xFF3B2A00),
    darkPrimary = Color(0xFFF2CC6B),
    darkOnPrimary = Color(0xFF3D2C00),
    darkContainer = Color(0xFF5D4400),
    darkOnContainer = Color(0xFFFAE6AD),
  )
  AccentColor.ROSE -> AccentPalette(
    lightPrimary = Color(0xFF914458),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFF9D9E1),
    lightOnContainer = Color(0xFF41121F),
    darkPrimary = Color(0xFFE9A8B8),
    darkOnPrimary = Color(0xFF4A1826),
    darkContainer = Color(0xFF6B2A3C),
    darkOnContainer = Color(0xFFF9D9E1),
  )
  AccentColor.CRIMSON -> AccentPalette(
    lightPrimary = Color(0xFF9E3333),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFFCDAD8),
    lightOnContainer = Color(0xFF440B0B),
    darkPrimary = Color(0xFFF2A09E),
    darkOnPrimary = Color(0xFF4B1111),
    darkContainer = Color(0xFF722121),
    darkOnContainer = Color(0xFFFCDAD8),
  )
  AccentColor.SLATE -> AccentPalette(
    lightPrimary = Color(0xFF435368),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFD9E2EC),
    lightOnContainer = Color(0xFF1A2431),
    darkPrimary = Color(0xFFB3C3D6),
    darkOnPrimary = Color(0xFF1C2836),
    darkContainer = Color(0xFF314052),
    darkOnContainer = Color(0xFFD9E2EC),
  )
  AccentColor.VIOLET -> AccentPalette(
    lightPrimary = Color(0xFF5D4B94),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFE5DEFB),
    lightOnContainer = Color(0xFF23164B),
    darkPrimary = Color(0xFFC5B6F5),
    darkOnPrimary = Color(0xFF2C1D5A),
    darkContainer = Color(0xFF433275),
    darkOnContainer = Color(0xFFE5DEFB),
  )
  AccentColor.CORAL -> AccentPalette(
    lightPrimary = Color(0xFF9D4B3B),
    lightOnPrimary = Color(0xFFFFFFFF),
    lightContainer = Color(0xFFFADDD6),
    lightOnContainer = Color(0xFF45160D),
    darkPrimary = Color(0xFFF0B1A3),
    darkOnPrimary = Color(0xFF4F1D13),
    darkContainer = Color(0xFF723023),
    darkOnContainer = Color(0xFFFADDD6),
  )
}
