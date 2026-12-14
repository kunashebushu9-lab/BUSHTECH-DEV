package com.example.builder

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ApkBuilderEngine(private val context: Context) {

  companion object {
    private const val TEMPLATE_ASSET_NAME = "template_webapp.apk"
    private const val TEMPLATE_PACKAGE_NAME = "com.bushbot.shell.templateapp"
    private const val TEMPLATE_APP_NAME = "BushBot Shell App"
    private const val TEMPLATE_VERSION_NAME = "1.0.0"
    private const val TOTAL_STEPS = 6
  }

  suspend fun buildApk(
    spec: AppBuildSpec,
    onProgress: (BuildPipelineState.Running) -> Unit
  ): BuildPipelineState = withContext(Dispatchers.IO) {
    val logs = mutableListOf<BuildLogLine>()

    fun logStep(step: Int, message: String) {
      logs.add(BuildLogLine(step, TOTAL_STEPS, message))
      onProgress(BuildPipelineState.Running(step.toFloat() / TOTAL_STEPS, logs.toList()))
    }

    try {
      // Step 1: Validate spec
      logStep(1, "Validating app metadata & package ID (${spec.packageName})...")
      val cleanAppName = spec.appName.trim().ifEmpty { "BushBot App" }
      val cleanPkg = spec.packageName.trim()
      if (!PackageNameUtils.isValidPackageName(cleanPkg)) {
        logs.add(BuildLogLine(1, TOTAL_STEPS, "Invalid Android package ID: $cleanPkg", isError = true))
        return@withContext BuildPipelineState.Failure(
          "Package name must have at least 2 lowercase dot-separated segments (e.g., com.bushbot.myapp).",
          logs
        )
      }
      if (spec.mode == AppSourceMode.URL) {
        val url = spec.websiteUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
          logs.add(BuildLogLine(1, TOTAL_STEPS, "Website URL must start with http:// or https://", isError = true))
          return@withContext BuildPipelineState.Failure(
            "Website URL must begin with http:// or https://",
            logs
          )
        }
      }

      // Step 2: Unpack template APK
      logStep(2, "Unpacking offline WebView shell template...")
      val entries = LinkedHashMap<String, ByteArray>()
      context.assets.open(TEMPLATE_ASSET_NAME).use { assetStream ->
        ZipInputStream(assetStream).use { zis ->
          var entry = zis.nextEntry
          while (entry != null) {
            if (!entry.isDirectory && !entry.name.startsWith("META-INF/")) {
              entries[entry.name] = zis.readBytes()
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
        }
      }

      // Step 3: Patch binary AndroidManifest.xml and resources.arsc
      logStep(3, "Patching binary AndroidManifest.xml & resources.arsc...")
      val rawManifest = entries["AndroidManifest.xml"]
        ?: error("Template APK missing AndroidManifest.xml")
      entries["AndroidManifest.xml"] = BinaryResourcePatcher.patchManifest(
        manifestBytes = rawManifest,
        oldPackageName = TEMPLATE_PACKAGE_NAME,
        newPackageName = cleanPkg,
        oldVersionName = TEMPLATE_VERSION_NAME,
        newVersionName = spec.versionName.trim().ifEmpty { "1.0.0" },
        newVersionCode = spec.versionCode.coerceAtLeast(1)
      )

      val rawArsc = entries["resources.arsc"]
        ?: error("Template APK missing resources.arsc")
      entries["resources.arsc"] = BinaryResourcePatcher.patchResourcesArsc(
        arscBytes = rawArsc,
        oldAppName = TEMPLATE_APP_NAME,
        newAppName = cleanAppName
      )

      // Step 4: Generate custom multi-density mipmap PNGs
      logStep(4, "Rendering launcher icons (mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi)...")
      val iconPngs = IconBitmapFactory.generateMipmapPngs(context, spec)
      entries.putAll(iconPngs)

      // Step 5: Bundle HTML/Web assets & runtime config
      logStep(5, "Bundling HTML/Web source & bushbot_config.json...")
      val configJson = JSONObject().apply {
        put("mode", spec.mode.name)
        put("entryUrl", spec.websiteUrl.trim())
        put("appName", cleanAppName)
        put("enableJavaScript", spec.enableJavaScript)
        put("enableDomStorage", spec.enableDomStorage)
        put("enableZoom", spec.enableZoom)
        put("fullscreen", spec.fullscreen)
        put("showProgressBar", spec.showProgressBar)
        put("orientation", spec.orientation.name)
        put("splashColor", spec.splashColorHex)
        put("themeColor", spec.themeColorHex)
        put("generatedBy", "Bushtech Dev : HTML, Web to APK Converter")
        put("offlineFallbackHtml", buildOfflineFallbackHtml(cleanAppName, spec.splashColorHex, spec.themeColorHex))
      }.toString(2)

      entries["assets/bushbot_config.json"] = configJson.toByteArray(StandardCharsets.UTF_8)
      entries["assets/www/index.html"] = spec.htmlContent.toByteArray(StandardCharsets.UTF_8)
      for ((relPath, content) in spec.extraFiles) {
        val cleanRel = relPath.trimStart('/').replace("..", "")
        if (cleanRel.isNotEmpty() && cleanRel != "index.html") {
          entries["assets/www/$cleanRel"] = content.toByteArray(StandardCharsets.UTF_8)
        }
      }

      // Step 6: Zipalign & Sign APK (v1 JAR + v2 APK Sig Block)
      logStep(6, "Zipaligning & signing APK (v1 JAR + v2 APK Sig Block 42)...")
      val keystoreDir = File(context.filesDir, "keystore")
      val identity = Asn1DerSigner.loadOrCreateIdentity(keystoreDir)
      val buildsDir = File(context.filesDir, "builds").apply { mkdirs() }
      val fileSafeName = cleanAppName.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifEmpty { "bushbot_app" }
      val outFile = File(buildsDir, "${fileSafeName}_v${spec.versionName.trim().ifEmpty { "1.0.0" }}.apk")

      Asn1DerSigner.packageAlignedAndSignApk(
        entries = entries,
        identity = identity,
        outputApk = outFile
      )

      logs.add(
        BuildLogLine(
          TOTAL_STEPS,
          TOTAL_STEPS,
          "APK compiled & signed: ${outFile.name} (${outFile.length() / 1024} KB)"
        )
      )
      BuildPipelineState.Success(
        apkPath = outFile.absolutePath,
        apkSizeBytes = outFile.length(),
        sha256Fingerprint = identity.sha256Fingerprint,
        logs = logs.toList()
      )
    } catch (e: Exception) {
      logs.add(BuildLogLine(logs.size + 1, TOTAL_STEPS, "Build failed: ${e.message}", isError = true))
      BuildPipelineState.Failure(e.message ?: "Unknown APK build error", logs.toList())
    }
  }

  suspend fun exportAndroidStudioProjectZip(spec: AppBuildSpec): File = withContext(Dispatchers.IO) {
    val cleanAppName = spec.appName.trim().ifEmpty { "BushBot App" }
    val cleanPkg = if (PackageNameUtils.isValidPackageName(spec.packageName)) {
      spec.packageName.trim()
    } else {
      PackageNameUtils.suggestFromAppName(cleanAppName)
    }
    val pkgPath = cleanPkg.replace('.', '/')
    val slug = cleanAppName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "bushbot_app" }
    val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
    val zipFile = File(exportsDir, "${slug}_android_project.zip")

    val iconPngs = IconBitmapFactory.generateMipmapPngs(context, spec)

    ZipOutputStream(zipFile.outputStream().buffered()).use { zos ->
      fun writeText(path: String, text: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(text.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
      }

      fun writeBytes(path: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(data)
        zos.closeEntry()
      }

      writeText("settings.gradle.kts", """
        pluginManagement {
          repositories { google(); mavenCentral(); gradlePluginPortal() }
        }
        dependencyResolutionManagement {
          repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
          repositories { google(); mavenCentral() }
        }
        rootProject.name = "$cleanAppName"
        include(":app")
      """.trimIndent())

      writeText("build.gradle.kts", """
        plugins {
          id("com.android.application") version "8.6.0" apply false
          id("org.jetbrains.kotlin.android") version "2.0.20" apply false
        }
      """.trimIndent())

      writeText("app/build.gradle.kts", """
        plugins {
          id("com.android.application")
          id("org.jetbrains.kotlin.android")
        }
        android {
          namespace = "$cleanPkg"
          compileSdk = 35
          defaultConfig {
            applicationId = "$cleanPkg"
            minSdk = 24
            targetSdk = 35
            versionCode = ${spec.versionCode.coerceAtLeast(1)}
            versionName = "${spec.versionName.trim().ifEmpty { "1.0.0" }}"
          }
          compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
          }
          kotlinOptions { jvmTarget = "11" }
        }
      """.trimIndent())

      writeText("app/src/main/AndroidManifest.xml", """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android">
            <uses-permission android:name="android.permission.INTERNET" />
            <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
            <application
                android:allowBackup="true"
                android:icon="@mipmap/ic_launcher"
                android:label="@string/app_name"
                android:usesCleartextTraffic="true"
                android:theme="@android:style/Theme.DeviceDefault.NoActionBar">
                <activity
                    android:name=".MainActivity"
                    android:exported="true"
                    android:configChanges="orientation|screenSize|keyboardHidden">
                    <intent-filter>
                        <action android:name="android.intent.action.MAIN" />
                        <category android:name="android.intent.category.LAUNCHER" />
                    </intent-filter>
                </activity>
            </application>
        </manifest>
      """.trimIndent())

      writeText("app/src/main/res/values/strings.xml", """
        <resources>
            <string name="app_name">$cleanAppName</string>
        </resources>
      """.trimIndent())

      for ((zipPath, pngBytes) in iconPngs) {
        val cleanIconPath = zipPath.replace("-v4", "")
        writeBytes("app/src/main/$cleanIconPath", pngBytes)
      }

      val entryTarget = if (spec.mode == AppSourceMode.URL) {
        "\"${spec.websiteUrl.trim()}\""
      } else {
        "\"file:///android_asset/www/index.html\""
      }

      writeText("app/src/main/java/$pkgPath/MainActivity.kt", """
        package $cleanPkg

        import android.app.Activity
        import android.content.pm.ActivityInfo
        import android.graphics.Color
        import android.os.Bundle
        import android.webkit.WebChromeClient
        import android.webkit.WebSettings
        import android.webkit.WebView
        import android.webkit.WebViewClient

        class MainActivity : Activity() {
          private lateinit var webView: WebView

          override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            ${when (spec.orientation) {
              ScreenOrientationMode.PORTRAIT -> "requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT"
              ScreenOrientationMode.LANDSCAPE -> "requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE"
              ScreenOrientationMode.AUTO -> "// Auto orientation"
            }}
            webView = WebView(this).apply {
              setBackgroundColor(Color.parseColor("${spec.splashColorHex}"))
              settings.javaScriptEnabled = ${spec.enableJavaScript}
              settings.domStorageEnabled = ${spec.enableDomStorage}
              settings.setSupportZoom(${spec.enableZoom})
              settings.builtInZoomControls = ${spec.enableZoom}
              settings.displayZoomControls = false
              settings.allowFileAccess = true
              settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
              webViewClient = WebViewClient()
              webChromeClient = WebChromeClient()
              loadUrl($entryTarget)
            }
            setContentView(webView)
          }

          @Deprecated("Deprecated in Java")
          override fun onBackPressed() {
            if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
          }
        }
      """.trimIndent())

      writeText("app/src/main/assets/www/index.html", spec.htmlContent)
      for ((relPath, content) in spec.extraFiles) {
        val cleanRel = relPath.trimStart('/').replace("..", "")
        if (cleanRel.isNotEmpty() && cleanRel != "index.html") {
          writeText("app/src/main/assets/www/$cleanRel", content)
        }
      }
    }
    zipFile
  }

  suspend fun inspectApkFile(apkFile: File): InspectedApkInfo = withContext(Dispatchers.IO) {
    val bytes = apkFile.readBytes()
    var count = 0
    var hasDex = false
    var hasManifest = false
    var hasArsc = false
    var hasV1 = false
    var configJson: String? = null

    ZipInputStream(bytes.inputStream()).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        count++
        when {
          entry.name == "classes.dex" -> hasDex = true
          entry.name == "AndroidManifest.xml" -> hasManifest = true
          entry.name == "resources.arsc" -> hasArsc = true
          entry.name.startsWith("META-INF/") && entry.name.endsWith(".RSA") -> hasV1 = true
          entry.name == "assets/bushbot_config.json" -> {
            configJson = String(zis.readBytes(), StandardCharsets.UTF_8)
          }
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    val magicBytes = "APK Sig Block 42".toByteArray(StandardCharsets.US_ASCII)
    val hasV2 = indexOfBytes(bytes, magicBytes) >= 0

    InspectedApkInfo(
      fileName = apkFile.name,
      sizeBytes = apkFile.length(),
      entryCount = count,
      hasDex = hasDex,
      hasManifest = hasManifest,
      hasResourcesArsc = hasArsc,
      hasV1Signature = hasV1,
      hasV2SignatureBlock = hasV2,
      bushbotConfigJson = configJson
    )
  }

  fun getSigningKeyFingerprint(): String {
    val identity = Asn1DerSigner.loadOrCreateIdentity(File(context.filesDir, "keystore"))
    return identity.sha256Fingerprint
  }

  private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
    outer@ for (i in 0..haystack.size - needle.size) {
      for (j in needle.indices) {
        if (haystack[i + j] != needle[j]) continue@outer
      }
      return i
    }
    return -1
  }

  private fun buildOfflineFallbackHtml(appName: String, splashHex: String, accentHex: String): String {
    return """
      <!DOCTYPE html>
      <html>
      <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
      <body style="background:$splashHex;color:#EBF7F1;font-family:sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0;padding:24px;text-align:center;">
        <div>
          <h2 style="color:$accentHex;">$appName</h2>
          <p style="opacity:0.8;">Connection unavailable. Check your network and try again.</p>
          <button onclick="location.reload()" style="margin-top:16px;padding:12px 24px;background:$accentHex;color:#0B1110;border:none;border-radius:10px;font-weight:700;">Retry</button>
        </div>
      </body>
      </html>
    """.trimIndent()
  }
}
