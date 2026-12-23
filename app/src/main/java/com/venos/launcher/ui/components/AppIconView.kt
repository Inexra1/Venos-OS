package com.venos.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.IconShapeOption
import com.venos.launcher.platform.apps.InstalledAppsProvider

fun shapeForIcon(option: IconShapeOption, size: Dp): Shape = when (option) {
  IconShapeOption.SQUIRCLE -> RoundedCornerShape(size * 0.28f)
  IconShapeOption.CIRCLE -> CircleShape
  IconShapeOption.ROUNDED -> RoundedCornerShape(size * 0.18f)
  IconShapeOption.SHARP -> RoundedCornerShape(4.dp)
}

@Composable
fun AppIconView(
  componentKey: String,
  label: String,
  iconSize: Dp,
  appsProvider: InstalledAppsProvider,
  modifier: Modifier = Modifier,
  iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
  monochrome: Boolean = false,
) {
  val iconRevisionFlow = remember(componentKey, appsProvider) {
    appsProvider.iconRevision(componentKey)
  }
  val iconCacheRevision by iconRevisionFlow.collectAsState()
  var bitmap by remember(componentKey) {
    mutableStateOf<ImageBitmap?>(appsProvider.getCachedIcon(componentKey))
  }

  LaunchedEffect(componentKey, iconCacheRevision) {
    val cached = appsProvider.getCachedIcon(componentKey)
    bitmap = cached ?: appsProvider.loadIcon(componentKey)
  }

  val shape = shapeForIcon(iconShape, iconSize)
  val monochromeFilter = remember(monochrome) {
    if (monochrome) {
      ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    } else null
  }

  val loaded = bitmap
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = stringResource(R.string.cd_app_icon, label),
      contentScale = ContentScale.Fit,
      colorFilter = monochromeFilter,
      modifier = modifier
        .size(iconSize)
        .clip(shape),
    )
  } else {
    FallbackAppBadge(
      label = label,
      size = iconSize,
      shape = shape,
      modifier = modifier,
    )
  }
}

@Composable
fun FallbackAppBadge(
  label: String,
  size: Dp,
  shape: Shape = RoundedCornerShape(size * 0.28f),
  modifier: Modifier = Modifier,
) {
  val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(MaterialTheme.colorScheme.primaryContainer),
  ) {
    Text(
      text = initial,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
  }
}
