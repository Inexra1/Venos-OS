package com.venos.launcher.domain.model

data class LauncherFolder(
  val id: Long,
  val name: String,
  val sortOrder: Int,
  val apps: List<AppEntry>,
)
