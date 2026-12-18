package com.venos.launcher.domain.model

data class LauncherWidgetItem(
  val appWidgetId: Int,
  val providerPackage: String,
  val providerClass: String,
  val label: String,
  val sortOrder: Int,
  val heightDp: Int,
  val isAvailable: Boolean = true,
)

data class WidgetProviderOption(
  val providerPackage: String,
  val providerClass: String,
  val appLabel: String,
  val widgetLabel: String,
  val minHeightDp: Int,
  val hasConfigureActivity: Boolean,
)
