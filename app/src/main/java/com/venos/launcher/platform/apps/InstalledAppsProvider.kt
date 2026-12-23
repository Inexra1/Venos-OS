package com.venos.launcher.platform.apps

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.venos.launcher.domain.model.AppShortcutItem
import com.venos.launcher.domain.model.ComponentKey
import com.venos.launcher.domain.model.InstalledAppRaw
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

sealed class AppsLoadState {
  data object Loading : AppsLoadState()
  data class Loaded(val apps: List<InstalledAppRaw>) : AppsLoadState()
  data class Error(val message: String) : AppsLoadState()
}

private const val MAX_ICON_LOAD_REVISION_RETRIES = 2

class InstalledAppsProvider(
  private val context: Context,
) {
  private val appContext = context.applicationContext
  private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
  private val packageManager = appContext.packageManager
  private val currentUser: UserHandle = Process.myUserHandle()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val refreshMutex = Mutex()
  private val refreshRequests = Channel<Unit>(Channel.CONFLATED)
  // Avoid flooding PackageManager/LauncherApps with parallel icon requests while
  // the first screenful of app rows is composed.
  private val iconLoadSemaphore = Semaphore(permits = 3)

  init {
    scope.launch {
      for (ignored in refreshRequests) {
        refresh()
      }
    }
  }

  // Bound cached icon memory by bytes rather than entry count. A fixed entry count
  // can consume substantially different amounts of memory across icon dimensions.
  private val iconCacheLock = Any()
  // Package-scoped generations avoid discarding an unrelated app icon load when
  // another package is installed, removed, or updated.
  private val packageIconRevisions = mutableMapOf<String, Long>()
  private val packageIconRevisionFlows = mutableMapOf<String, MutableStateFlow<Long>>()
  private val iconCache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
      value.width * value.height * 4
  }

  private val _appsState = MutableStateFlow<AppsLoadState>(AppsLoadState.Loading)
  val appsState: StateFlow<AppsLoadState> = _appsState.asStateFlow()
  private var registered = false
  private var callbackRegistered = false
  private var receiverRegistered = false

  private val launcherCallback = object : LauncherApps.Callback() {
    override fun onPackageRemoved(packageName: String, user: UserHandle) {
      if (user == currentUser) {
        evictPackageIcons(packageName)
        refreshAsync()
      }
    }

    override fun onPackageAdded(packageName: String, user: UserHandle) {
      if (user == currentUser) {
        evictPackageIcons(packageName)
        refreshAsync()
      }
    }

    override fun onPackageChanged(packageName: String, user: UserHandle) {
      if (user == currentUser) {
        evictPackageIcons(packageName)
        refreshAsync()
      }
    }

    override fun onPackagesAvailable(
      packageNames: Array<out String>,
      user: UserHandle,
      replacing: Boolean,
    ) {
      if (user == currentUser) {
        packageNames.forEach(::evictPackageIcons)
        refreshAsync()
      }
    }

    override fun onPackagesUnavailable(
      packageNames: Array<out String>,
      user: UserHandle,
      replacing: Boolean,
    ) {
      if (user == currentUser) {
        packageNames.forEach(::evictPackageIcons)
        refreshAsync()
      }
    }
  }

  private val packageReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      val pkg = intent?.data?.schemeSpecificPart
      if (!pkg.isNullOrBlank()) {
        evictPackageIcons(pkg)
      }
      refreshAsync()
    }
  }

  fun startObserving() {
    if (registered) return
    registered = true

    // LauncherApps.Callback is the preferred source and avoids receiving duplicate
    // package-change events from both LauncherApps and package broadcasts.
    callbackRegistered = try {
      launcherApps?.registerCallback(launcherCallback)
      launcherApps != null
    } catch (_: SecurityException) {
      false
    }

    // Keep a fallback only for devices where LauncherApps callback registration fails.
    if (!callbackRegistered) {
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_REPLACED)
        addAction(Intent.ACTION_PACKAGE_CHANGED)
        addDataScheme("package")
      }
      try {
        ContextCompat.registerReceiver(
          appContext,
          packageReceiver,
          filter,
          ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
      } catch (_: SecurityException) {
        receiverRegistered = false
      }
    }

    refreshAsync()
  }

  fun stopObserving() {
    if (!registered) return
    registered = false

    if (callbackRegistered) {
      try {
        launcherApps?.unregisterCallback(launcherCallback)
      } catch (_: IllegalArgumentException) {
        // Ignore if the callback was already unregistered.
      }
      callbackRegistered = false
    }

    if (receiverRegistered) {
      try {
        appContext.unregisterReceiver(packageReceiver)
      } catch (_: IllegalArgumentException) {
        // Ignore if the receiver was already unregistered.
      }
      receiverRegistered = false
    }
  }

  fun refreshAsync() {
    // A conflated queue keeps bursts of package events from scheduling many
    // identical full app-list queries. At most one pending refresh is retained.
    refreshRequests.trySend(Unit)
  }

  suspend fun refresh() {
    refreshMutex.withLock {
      withContext(Dispatchers.IO) {
        try {
          val discovered = queryLaunchableApps()
          _appsState.value = AppsLoadState.Loaded(discovered)
        } catch (e: CancellationException) {
          // Preserve structured cancellation when the owning coroutine is stopped.
          throw e
        } catch (e: Exception) {
          _appsState.value = AppsLoadState.Error(
            e.localizedMessage ?: "Unable to query installed applications."
          )
        }
      }
    }
  }

  private fun queryLaunchableApps(): List<InstalledAppRaw> {
    val results = linkedMapOf<String, InstalledAppRaw>()

    val activities = try {
      launcherApps?.getActivityList(null, currentUser).orEmpty()
    } catch (_: Exception) {
      emptyList()
    }

    for (info in activities) {
      val component = info.componentName
      val key = ComponentKey.from(component.packageName, component.className).flattened
      val rawLabel = info.label?.toString()?.trim().orEmpty()
      val fallbackLabel = rawLabel.ifBlank { component.packageName }
      val isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
      results[key] = InstalledAppRaw(
        componentKey = key,
        packageName = component.packageName,
        activityName = component.className,
        systemLabel = fallbackLabel,
        isSystemApp = isSystem,
      )
    }

    if (results.isEmpty()) {
      val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.queryIntentActivities(
          intent,
          PackageManager.ResolveInfoFlags.of(0L),
        )
      } else {
        @Suppress("DEPRECATION")
        packageManager.queryIntentActivities(intent, 0)
      }
      for (ri in resolved) {
        val ai = ri.activityInfo ?: continue
        val key = ComponentKey.from(ai.packageName, ai.name).flattened
        val rawLabel = ri.loadLabel(packageManager)?.toString()?.trim().orEmpty()
        val isSystem = (ai.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        results[key] = InstalledAppRaw(
          componentKey = key,
          packageName = ai.packageName,
          activityName = ai.name,
          systemLabel = rawLabel.ifBlank { ai.packageName },
          isSystemApp = isSystem,
        )
      }
    }

    return results.values.toList()
  }

  fun getCachedIcon(componentKey: String): ImageBitmap? =
    synchronized(iconCacheLock) { iconCache.get(componentKey) }

  // Each icon observes only its own package. Updating one app must not trigger
  // every visible icon in the launcher to reload and recompose.
  fun iconRevision(componentKey: String): StateFlow<Long> {
    val packageName = ComponentKey.parse(componentKey)?.packageName
      ?: return MutableStateFlow(0L).asStateFlow()
    return synchronized(iconCacheLock) {
      packageIconRevisionFlows.getOrPut(packageName) {
        MutableStateFlow(packageIconRevisions[packageName] ?: 0L)
      }.asStateFlow()
    }
  }

  suspend fun loadIcon(componentKey: String): ImageBitmap? {
    getCachedIcon(componentKey)?.let { return it }
    val parsed = ComponentKey.parse(componentKey) ?: return null
    return withContext(Dispatchers.IO) {
      iconLoadSemaphore.withPermit {
        getCachedIcon(componentKey) ?: run {
          // A package update can invalidate an in-flight icon load. Retry once
          // to avoid returning stale pixels, but keep package churn from holding
          // an icon-load permit indefinitely.
          repeat(MAX_ICON_LOAD_REVISION_RETRIES) {
            val packageRevisionAtLoadStart = synchronized(iconCacheLock) {
              packageIconRevisions[parsed.packageName] ?: 0L
            }
            val drawable = loadDrawableForComponent(parsed.toComponentName())
            val bitmap = drawable?.let(::drawableToImageBitmap) ?: return@run null
            val accepted = synchronized(iconCacheLock) {
              if ((packageIconRevisions[parsed.packageName] ?: 0L) == packageRevisionAtLoadStart) {
                iconCache.put(componentKey, bitmap)
                true
              } else {
                false
              }
            }
            if (accepted) return@run bitmap
          }
          null
        }
      }
    }
  }

  private fun loadDrawableForComponent(componentName: ComponentName): Drawable? {
    // Resolve the exact activity directly first. Calling getActivityList(package)
    // for every row repeatedly enumerates that package's launcher activities.
    try {
      return packageManager.getActivityIcon(componentName)
    } catch (_: Exception) {
      // Some launchers expose an activity icon only through LauncherApps.
    }
    try {
      val match = launcherApps
        ?.getActivityList(componentName.packageName, currentUser)
        ?.firstOrNull { it.componentName == componentName }
      if (match != null) {
        return match.getBadgedIcon(appContext.resources.displayMetrics.densityDpi)
      }
    } catch (_: Exception) {
      // Fall back to the application icon below.
    }
    return try {
      packageManager.getApplicationIcon(componentName.packageName)
    } catch (_: Exception) {
      null
    }
  }

  private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
    val maxPx = 144
    val rawWidth = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxPx
    val rawHeight = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxPx
    val scale = minOf(1f, maxPx.toFloat() / maxOf(rawWidth, rawHeight).toFloat())
    val width = (rawWidth * scale).toInt().coerceIn(24, maxPx)
    val height = (rawHeight * scale).toInt().coerceIn(24, maxPx)
    return try {
      val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)
      drawable.setBounds(0, 0, canvas.width, canvas.height)
      drawable.draw(canvas)
      bmp.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }

  private fun evictPackageIcons(packageName: String) {
    synchronized(iconCacheLock) {
      val prefix = "$packageName/"
      val nextRevision = (packageIconRevisions[packageName] ?: 0L) + 1L
      packageIconRevisions[packageName] = nextRevision
      packageIconRevisionFlows[packageName]?.value = nextRevision
      val snapshot = iconCache.snapshot().keys
      for (key in snapshot) {
        if (key.startsWith(prefix)) {
          iconCache.remove(key)
        }
      }
      // Advance even when no entry is cached: an icon load for this package may
      // currently be in flight and must not repopulate the cache with stale data.
    }
  }

  fun launchApp(componentKey: String): Result<Unit> {
    val parsed = ComponentKey.parse(componentKey)
      ?: return Result.failure(IllegalArgumentException("Invalid app component"))
    val component = parsed.toComponentName()

    return try {
      if (launcherApps != null && launcherApps.isActivityEnabled(component, currentUser)) {
        launcherApps.startMainActivity(component, currentUser, null, null)
        Result.success(Unit)
      } else {
        val explicitIntent = Intent.makeMainActivity(component).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val canResolve = packageManager.resolveActivity(explicitIntent, 0) != null
        if (canResolve) {
          appContext.startActivity(explicitIntent)
          Result.success(Unit)
        } else {
          val fallback = packageManager.getLaunchIntentForPackage(parsed.packageName)
          if (fallback != null) {
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(fallback)
            Result.success(Unit)
          } else {
            Result.failure(ActivityNotFoundException("Activity is unavailable or disabled"))
          }
        }
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun openAppInfo(packageName: String): Result<Unit> = try {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    appContext.startActivity(intent)
    Result.success(Unit)
  } catch (e: Exception) {
    Result.failure(e)
  }

  suspend fun getShortcutsForPackage(packageName: String): List<AppShortcutItem> =
    withContext(Dispatchers.IO) {
      val la = launcherApps ?: return@withContext emptyList()
      try {
        if (!la.hasShortcutHostPermission()) {
          return@withContext emptyList()
        }
        val query = LauncherApps.ShortcutQuery().apply {
          setPackage(packageName)
          setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
              LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
              LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
          )
        }
        val shortcuts = la.getShortcuts(query, currentUser).orEmpty()
        shortcuts
          .filter { it.isEnabled }
          .sortedBy { it.rank }
          .take(5)
          .map { info ->
            AppShortcutItem(
              id = info.id,
              packageName = info.`package`,
              shortLabel = info.shortLabel?.toString()?.takeIf { it.isNotBlank() } ?: info.id,
              longLabel = info.longLabel?.toString()?.takeIf { it.isNotBlank() },
              rank = info.rank,
            )
          }
      } catch (_: SecurityException) {
        emptyList()
      } catch (_: IllegalStateException) {
        emptyList()
      } catch (_: Exception) {
        emptyList()
      }
    }

  fun launchShortcut(packageName: String, shortcutId: String): Result<Unit> = try {
    val la = launcherApps ?: return Result.failure(IllegalStateException("LauncherApps unavailable"))
    la.startShortcut(packageName, shortcutId, null, null, currentUser)
    Result.success(Unit)
  } catch (e: Exception) {
    Result.failure(e)
  }
}
