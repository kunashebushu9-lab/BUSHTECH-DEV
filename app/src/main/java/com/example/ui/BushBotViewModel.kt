package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WebAppRunnerActivity
import com.example.builder.ApkBuilderEngine
import com.example.builder.AppBuildSpec
import com.example.builder.AppSourceMode
import com.example.builder.BuildPipelineState
import com.example.builder.IconBitmapFactory
import com.example.builder.InspectedApkInfo
import com.example.builder.PackageNameUtils
import com.example.builder.ScreenOrientationMode
import com.example.data.AppProjectEntity
import com.example.data.BushBotDatabase
import com.example.data.HtmlTemplateItem
import com.example.data.ProjectRepository
import com.example.data.StarterTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class BushBotViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: ProjectRepository
  private val builderEngine = ApkBuilderEngine(application)

  private val _currentSpec = MutableStateFlow(AppBuildSpec())
  val currentSpec: StateFlow<AppBuildSpec> = _currentSpec.asStateFlow()

  private var packageEditedManually = false

  private val _buildState = MutableStateFlow<BuildPipelineState>(BuildPipelineState.Idle)
  val buildState: StateFlow<BuildPipelineState> = _buildState.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _filterMode = MutableStateFlow("ALL")
  val filterMode: StateFlow<String> = _filterMode.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _signingFingerprint = MutableStateFlow("")
  val signingFingerprint: StateFlow<String> = _signingFingerprint.asStateFlow()

  private val _inspectedApk = MutableStateFlow<InspectedApkInfo?>(null)
  val inspectedApk: StateFlow<InspectedApkInfo?> = _inspectedApk.asStateFlow()

  private val _darkThemeOverride = MutableStateFlow<Boolean?>(true)
  val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

  val allProjects: StateFlow<List<AppProjectEntity>>
  val filteredProjects: StateFlow<List<AppProjectEntity>>

  init {
    val dao = BushBotDatabase.getInstance(application).projectDao()
    repository = ProjectRepository(dao)
    allProjects = repository.allProjects.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )
    filteredProjects = combine(allProjects, _searchQuery, _filterMode) { list, query, mode ->
      val q = query.trim().lowercase()
      list.filter { item ->
        val modeMatches = mode == "ALL" || item.mode == mode
        val queryMatches = q.isEmpty() ||
          item.appName.lowercase().contains(q) ||
          item.packageName.lowercase().contains(q)
        modeMatches && queryMatches
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

    viewModelScope.launch(Dispatchers.IO) {
      _signingFingerprint.value = builderEngine.getSigningKeyFingerprint()
    }
  }

  fun toggleDarkTheme(isDark: Boolean) {
    _darkThemeOverride.value = isDark
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun showMessage(message: String) {
    _statusBanner.value = message
  }

  fun setSourceMode(mode: AppSourceMode) {
    _currentSpec.update { it.copy(mode = mode) }
  }

  fun updateAppName(name: String) {
    _currentSpec.update { current ->
      val nextPkg = if (!packageEditedManually && current.projectId == 0L) {
        PackageNameUtils.suggestFromAppName(name)
      } else {
        current.packageName
      }
      current.copy(appName = name, packageName = nextPkg)
    }
  }

  fun updatePackageName(pkg: String) {
    packageEditedManually = true
    _currentSpec.update { it.copy(packageName = pkg) }
  }

  fun updateVersionName(ver: String) {
    _currentSpec.update { it.copy(versionName = ver) }
  }

  fun updateVersionCode(codeText: String) {
    val parsed = codeText.filter { it.isDigit() }.toIntOrNull() ?: 1
    _currentSpec.update { it.copy(versionCode = parsed.coerceAtLeast(1)) }
  }

  fun updateWebsiteUrl(url: String) {
    _currentSpec.update { it.copy(websiteUrl = url) }
  }

  fun updateHtmlContent(html: String) {
    _currentSpec.update { it.copy(htmlContent = html) }
  }

  fun appendHtmlSnippet(snippet: String) {
    _currentSpec.update { current ->
      val updated = if (current.htmlContent.contains("</body>", ignoreCase = true)) {
        current.htmlContent.replace("</body>", "$snippet\n</body>", ignoreCase = true)
      } else {
        current.htmlContent + "\n" + snippet
      }
      current.copy(htmlContent = updated)
    }
  }

  fun updateOrientation(orientation: ScreenOrientationMode) {
    _currentSpec.update { it.copy(orientation = orientation) }
  }

  fun updateThemeColor(hex: String) {
    _currentSpec.update { it.copy(themeColorHex = hex) }
  }

  fun updateSplashColor(hex: String) {
    _currentSpec.update { it.copy(splashColorHex = hex) }
  }

  fun updateIconUri(uri: Uri?) {
    if (uri != null) {
      // Persist read permission if available from picker/document provider
      runCatching {
        getApplication<Application>().contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
    }
    _currentSpec.update { it.copy(iconUriString = uri?.toString()) }
  }

  fun updateToggles(
    jsEnabled: Boolean = _currentSpec.value.enableJavaScript,
    domStorage: Boolean = _currentSpec.value.enableDomStorage,
    zoom: Boolean = _currentSpec.value.enableZoom,
    fullscreen: Boolean = _currentSpec.value.fullscreen,
    progressBar: Boolean = _currentSpec.value.showProgressBar
  ) {
    _currentSpec.update {
      it.copy(
        enableJavaScript = jsEnabled,
        enableDomStorage = domStorage,
        enableZoom = zoom,
        fullscreen = fullscreen,
        showProgressBar = progressBar
      )
    }
  }

  fun startNewDraft() {
    packageEditedManually = false
    _currentSpec.value = AppBuildSpec()
    _buildState.value = BuildPipelineState.Idle
  }

  fun loadProjectIntoForge(entity: AppProjectEntity) {
    packageEditedManually = true
    _currentSpec.value = entity.toBuildSpec()
    _buildState.value = BuildPipelineState.Idle
  }

  fun loadTemplateIntoForge(template: HtmlTemplateItem) {
    packageEditedManually = false
    _currentSpec.value = StarterTemplates.toBuildSpec(template)
    _buildState.value = BuildPipelineState.Idle
    _statusBanner.value = "Loaded template: ${template.title}"
  }

  fun importHtmlOrZip(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val ctx = getApplication<Application>()
      try {
        val mime = ctx.contentResolver.getType(uri) ?: ""
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: error("Unable to read selected file")

        val isZip = mime.contains("zip") ||
          (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte())

        if (isZip) {
          var indexHtml: String? = null
          val extras = LinkedHashMap<String, String>()
          ZipInputStream(bytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
              if (!entry.isDirectory) {
                val cleanName = entry.name.trimStart('/')
                val lower = cleanName.lowercase()
                if (lower == "index.html" || lower.endsWith("/index.html")) {
                  if (indexHtml == null) {
                    indexHtml = String(zis.readBytes(), StandardCharsets.UTF_8)
                  }
                } else if (lower.endsWith(".html") || lower.endsWith(".css") ||
                  lower.endsWith(".js") || lower.endsWith(".json") || lower.endsWith(".svg")
                ) {
                  extras[cleanName] = String(zis.readBytes(), StandardCharsets.UTF_8)
                }
              }
              zis.closeEntry()
              entry = zis.nextEntry
            }
          }
          val finalHtml = indexHtml ?: extras.entries.firstOrNull {
            it.key.endsWith(".html", ignoreCase = true)
          }?.value ?: error("No index.html found inside ZIP archive")

          _currentSpec.update {
            it.copy(
              mode = AppSourceMode.HTML,
              htmlContent = finalHtml,
              extraFiles = extras
            )
          }
          _statusBanner.value = "Imported website bundle (${extras.size + 1} files)"
        } else {
          val text = String(bytes, StandardCharsets.UTF_8)
          _currentSpec.update {
            it.copy(
              mode = AppSourceMode.HTML,
              htmlContent = text,
              extraFiles = emptyMap()
            )
          }
          _statusBanner.value = "Imported HTML file (${bytes.size / 1024} KB)"
        }
      } catch (e: Exception) {
        _statusBanner.value = "Import failed: ${e.message}"
      }
    }
  }

  fun saveCurrentDraft() {
    viewModelScope.launch {
      val spec = _currentSpec.value
      val id = repository.saveProject(spec)
      _currentSpec.update { it.copy(projectId = id) }
      _statusBanner.value = "Saved '${spec.appName}' to offline Projects"
    }
  }

  fun buildCurrentApk() {
    viewModelScope.launch {
      val spec = _currentSpec.value
      val savedId = repository.saveProject(spec)
      val activeSpec = spec.copy(projectId = savedId)
      _currentSpec.value = activeSpec

      _buildState.value = BuildPipelineState.Running(0.08f, emptyList())
      val result = builderEngine.buildApk(activeSpec) { progressState ->
        _buildState.value = progressState
      }
      _buildState.value = result
      if (result is BuildPipelineState.Success) {
        repository.saveProject(
          spec = activeSpec,
          lastApkPath = result.apkPath,
          lastApkSizeBytes = result.apkSizeBytes
        )
        runCatching {
          _inspectedApk.value = builderEngine.inspectApkFile(File(result.apkPath))
        }
      }
    }
  }

  fun dismissBuildDialog() {
    if (_buildState.value !is BuildPipelineState.Running) {
      _buildState.value = BuildPipelineState.Idle
    }
  }

  fun deleteProject(id: Long) {
    viewModelScope.launch {
      repository.deleteProject(id)
      if (_currentSpec.value.projectId == id) {
        _currentSpec.update { it.copy(projectId = 0L) }
      }
      _statusBanner.value = "Project removed"
    }
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setFilterMode(mode: String) {
    _filterMode.value = mode
  }

  fun exportSourceZip(spec: AppBuildSpec, onReady: (File) -> Unit) {
    viewModelScope.launch {
      try {
        val zipFile = builderEngine.exportAndroidStudioProjectZip(spec)
        onReady(zipFile)
      } catch (e: Exception) {
        _statusBanner.value = "Source export failed: ${e.message}"
      }
    }
  }

  fun copyFileToUri(sourceFile: File, targetUri: Uri, successMsg: String) {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
          sourceFile.inputStream().use { input ->
            input.copyTo(out)
          }
        }
        _statusBanner.value = successMsg
      } catch (e: Exception) {
        _statusBanner.value = "Save failed: ${e.message}"
      }
    }
  }

  fun shareFile(file: File, mimeType: String, chooserTitle: String) {
    val ctx = getApplication<Application>()
    if (!file.exists()) {
      _statusBanner.value = "File not found. Rebuild first."
      return
    }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(chooser)
  }

  fun openApkWithSystemHandler(file: File) {
    val ctx = getApplication<Application>()
    if (!file.exists()) {
      _statusBanner.value = "APK file not found. Build APK first."
      return
    }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
      ctx.startActivity(intent)
    }.onFailure {
      shareFile(file, "application/vnd.android.package-archive", "Save or Install APK")
    }
  }

  fun pinWebAppShortcut(spec: AppBuildSpec) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val htmlPath = withContext(Dispatchers.IO) {
        val dir = File(ctx.filesDir, "pinned_apps").apply { mkdirs() }
        val file = File(dir, "pinned_${spec.packageName.replace('.', '_')}.html")
        file.writeText(spec.htmlContent)
        file.absolutePath
      }
      val iconBitmap = withContext(Dispatchers.IO) {
        IconBitmapFactory.createShortcutBitmap(ctx, spec)
      }
      val launchIntent = WebAppRunnerActivity.createShortcutIntent(
        context = ctx,
        mode = spec.mode.name,
        target = spec.websiteUrl,
        htmlFilePath = htmlPath,
        jsEnabled = spec.enableJavaScript,
        domEnabled = spec.enableDomStorage,
        zoomEnabled = spec.enableZoom,
        orientation = spec.orientation.name,
        splashHex = spec.splashColorHex
      )
      val shortcutId = "bushbot_${spec.packageName}_${System.currentTimeMillis()}"
      val shortcut = ShortcutInfoCompat.Builder(ctx, shortcutId)
        .setShortLabel(spec.appName.ifBlank { "BushBot App" }.take(24))
        .setLongLabel(spec.appName.ifBlank { "BushBot WebApp" })
        .setIcon(IconCompat.createWithBitmap(iconBitmap))
        .setIntent(launchIntent)
        .build()

      if (ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) {
        ShortcutManagerCompat.requestPinShortcut(ctx, shortcut, null)
        _statusBanner.value = "Shortcut pin requested for '${spec.appName}'"
      } else {
        _statusBanner.value = "Launcher pinning not supported on this home screen; export APK instead."
      }
    }
  }

  fun inspectApkFromUri(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val ctx = getApplication<Application>()
      try {
        val temp = File(ctx.cacheDir, "inspect_temp.apk")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
          temp.outputStream().use { out -> input.copyTo(out) }
        }
        _inspectedApk.value = builderEngine.inspectApkFile(temp)
      } catch (e: Exception) {
        _statusBanner.value = "APK inspect failed: ${e.message}"
      }
    }
  }

  fun inspectApkFile(file: File) {
    viewModelScope.launch {
      runCatching {
        _inspectedApk.value = builderEngine.inspectApkFile(file)
      }.onFailure {
        _statusBanner.value = "Unable to inspect APK: ${it.message}"
      }
    }
  }
}
