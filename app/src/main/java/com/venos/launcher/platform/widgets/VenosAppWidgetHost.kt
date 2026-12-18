package com.venos.launcher.platform.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import com.venos.launcher.domain.model.WidgetProviderOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VenosAppWidgetHost(
  context: Context,
) {
  private val appContext = context.applicationContext
  private val appWidgetManager: AppWidgetManager? = AppWidgetManager.getInstance(appContext)
  private val appWidgetHost = AppWidgetHost(appContext, VENOS_WIDGET_HOST_ID)
  private val packageManager: PackageManager = appContext.packageManager

  private var isListening = false

  fun startListening() {
    if (isListening) return
    try {
      appWidgetHost.startListening()
      isListening = true
    } catch (_: Exception) {
      isListening = false
    }
  }

  fun stopListening() {
    if (!isListening) return
    try {
      appWidgetHost.stopListening()
    } catch (_: Exception) {
      // Ignore host lifecycle edge cases
    } finally {
      isListening = false
    }
  }

  fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

  fun deleteWidgetId(appWidgetId: Int) {
    try {
      appWidgetHost.deleteAppWidgetId(appWidgetId)
    } catch (_: Exception) {
      // Ignore invalid or already-deleted widget IDs
    }
  }

  fun bindWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
    val manager = appWidgetManager ?: return false
    return try {
      manager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
    } catch (_: Exception) {
      false
    }
  }

  fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent =
    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
    }

  fun createConfigureIntent(providerInfo: AppWidgetProviderInfo, appWidgetId: Int): Intent? {
    val configure = providerInfo.configure ?: return null
    return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
      component = configure
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
  }

  fun getBoundProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? =
    try {
      appWidgetManager?.getAppWidgetInfo(appWidgetId)
    } catch (_: Exception) {
      null
    }

  fun findProviderInfo(providerPackage: String, providerClass: String): AppWidgetProviderInfo? {
    val target = ComponentName(providerPackage, providerClass)
    return try {
      appWidgetManager?.installedProviders?.firstOrNull { it.provider == target }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun getAvailableProviders(): List<WidgetProviderOption> = withContext(Dispatchers.IO) {
    val providers = try {
      appWidgetManager?.installedProviders.orEmpty()
    } catch (_: Exception) {
      emptyList()
    }
    providers
      .filter { it.provider != null }
      .map { info ->
        val pkg = info.provider.packageName
        val appLabel = try {
          val appInfo = packageManager.getApplicationInfo(pkg, 0)
          packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
          pkg
        }
        val widgetLabel = try {
          info.loadLabel(packageManager)?.takeIf { it.isNotBlank() } ?: appLabel
        } catch (_: Exception) {
          appLabel
        }
        val minHeightDp = (info.minHeight / appContext.resources.displayMetrics.density)
          .toInt()
          .coerceIn(96, 360)
        WidgetProviderOption(
          providerPackage = pkg,
          providerClass = info.provider.className,
          appLabel = appLabel,
          widgetLabel = widgetLabel,
          minHeightDp = minHeightDp,
          hasConfigureActivity = info.configure != null,
        )
      }
      .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
  }

  fun createHostView(
    context: Context,
    appWidgetId: Int,
    providerInfo: AppWidgetProviderInfo,
    widthDp: Int,
    heightDp: Int,
  ): AppWidgetHostView {
    val hostView = appWidgetHost.createView(context, appWidgetId, providerInfo)
    hostView.setAppWidget(appWidgetId, providerInfo)
    val options = Bundle().apply {
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp.coerceAtLeast(160))
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp.coerceAtLeast(160))
      putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp.coerceAtLeast(72))
      putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp.coerceAtLeast(72))
    }
    try {
      hostView.updateAppWidgetOptions(options)
    } catch (_: Exception) {
      // Some providers ignore optional size bundles
    }
    return hostView
  }

  fun startConfigureActivityForResult(
    activity: android.app.Activity,
    appWidgetId: Int,
    requestCode: Int,
  ) {
    appWidgetHost.startAppWidgetConfigureActivityForResult(
      activity,
      appWidgetId,
      0,
      requestCode,
      null,
    )
  }

  companion object {
    const val VENOS_WIDGET_HOST_ID = 1024
  }
}
