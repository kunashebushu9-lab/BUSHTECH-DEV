package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.builder.AppBuildSpec
import com.example.builder.AppSourceMode
import com.example.builder.ScreenOrientationMode

@Entity(tableName = "app_projects")
data class AppProjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val appName: String,
  val packageName: String,
  val versionName: String,
  val versionCode: Int,
  val mode: String, // "HTML" or "URL"
  val htmlContent: String,
  val websiteUrl: String,
  val enableJavaScript: Boolean,
  val enableDomStorage: Boolean,
  val enableZoom: Boolean,
  val fullscreen: Boolean,
  val showProgressBar: Boolean,
  val orientation: String,
  val themeColorHex: String,
  val splashColorHex: String,
  val iconUriString: String?,
  val lastApkPath: String?,
  val lastApkSizeBytes: Long,
  val updatedAtMillis: Long
) {
  fun toBuildSpec(): AppBuildSpec {
    return AppBuildSpec(
      projectId = id,
      appName = appName,
      packageName = packageName,
      versionName = versionName,
      versionCode = versionCode,
      mode = if (mode == AppSourceMode.URL.name) AppSourceMode.URL else AppSourceMode.HTML,
      htmlContent = htmlContent,
      websiteUrl = websiteUrl,
      enableJavaScript = enableJavaScript,
      enableDomStorage = enableDomStorage,
      enableZoom = enableZoom,
      fullscreen = fullscreen,
      showProgressBar = showProgressBar,
      orientation = ScreenOrientationMode.entries.firstOrNull { it.name == orientation }
        ?: ScreenOrientationMode.AUTO,
      themeColorHex = themeColorHex,
      splashColorHex = splashColorHex,
      iconUriString = iconUriString
    )
  }

  companion object {
    fun fromBuildSpec(
      spec: AppBuildSpec,
      lastApkPath: String? = null,
      lastApkSizeBytes: Long = 0L
    ): AppProjectEntity {
      return AppProjectEntity(
        id = spec.projectId,
        appName = spec.appName.trim().ifEmpty { "BushBot App" },
        packageName = spec.packageName.trim(),
        versionName = spec.versionName.trim().ifEmpty { "1.0.0" },
        versionCode = spec.versionCode.coerceAtLeast(1),
        mode = spec.mode.name,
        htmlContent = spec.htmlContent,
        websiteUrl = spec.websiteUrl.trim(),
        enableJavaScript = spec.enableJavaScript,
        enableDomStorage = spec.enableDomStorage,
        enableZoom = spec.enableZoom,
        fullscreen = spec.fullscreen,
        showProgressBar = spec.showProgressBar,
        orientation = spec.orientation.name,
        themeColorHex = spec.themeColorHex,
        splashColorHex = spec.splashColorHex,
        iconUriString = spec.iconUriString,
        lastApkPath = lastApkPath,
        lastApkSizeBytes = lastApkSizeBytes,
        updatedAtMillis = System.currentTimeMillis()
      )
    }
  }
}
