package com.example.builder

import kotlinx.serialization.Serializable

enum class AppSourceMode(val label: String) {
  HTML("HTML Code"),
  URL("Website URL")
}

enum class ScreenOrientationMode(val label: String) {
  AUTO("Auto"),
  PORTRAIT("Portrait"),
  LANDSCAPE("Landscape")
}

@Serializable
data class AppBuildSpec(
  val projectId: Long = 0L,
  val appName: String = "Bushtech WebApp",
  val packageName: String = "com.bushbot.webapp",
  val versionName: String = "1.0.0",
  val versionCode: Int = 1,
  val mode: AppSourceMode = AppSourceMode.HTML,
  val htmlContent: String = DEFAULT_STARTER_HTML,
  val extraFiles: Map<String, String> = emptyMap(),
  val websiteUrl: String = "https://example.com",
  val enableJavaScript: Boolean = true,
  val enableDomStorage: Boolean = true,
  val enableZoom: Boolean = false,
  val fullscreen: Boolean = false,
  val showProgressBar: Boolean = true,
  val orientation: ScreenOrientationMode = ScreenOrientationMode.AUTO,
  val themeColorHex: String = "#10E88A",
  val splashColorHex: String = "#0B1110",
  val iconUriString: String? = null
)

data class BuildLogLine(
  val step: Int,
  val totalSteps: Int,
  val message: String,
  val isError: Boolean = false
)

sealed interface BuildPipelineState {
  data object Idle : BuildPipelineState
  data class Running(val progress: Float, val logs: List<BuildLogLine>) : BuildPipelineState
  data class Success(
    val apkPath: String,
    val apkSizeBytes: Long,
    val sha256Fingerprint: String,
    val logs: List<BuildLogLine>
  ) : BuildPipelineState
  data class Failure(val reason: String, val logs: List<BuildLogLine>) : BuildPipelineState
}

data class InspectedApkInfo(
  val fileName: String,
  val sizeBytes: Long,
  val entryCount: Int,
  val hasDex: Boolean,
  val hasManifest: Boolean,
  val hasResourcesArsc: Boolean,
  val hasV1Signature: Boolean,
  val hasV2SignatureBlock: Boolean,
  val bushbotConfigJson: String?
)

object PackageNameUtils {
  private val SEGMENT_REGEX = Regex("^[a-z][a-z0-9_]*$")
  private val RESERVED_KEYWORDS = setOf(
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
    "class", "const", "continue", "default", "do", "double", "else", "enum",
    "extends", "final", "finally", "float", "for", "goto", "if", "implements",
    "import", "instanceof", "int", "interface", "long", "native", "new", "package",
    "private", "protected", "public", "return", "short", "static", "strictfp",
    "super", "switch", "synchronized", "this", "throw", "throws", "transient",
    "try", "void", "volatile", "while", "true", "false", "null"
  )

  fun isValidPackageName(pkg: String): Boolean {
    val parts = pkg.trim().split(".")
    if (parts.size < 2) return false
    return parts.all { part ->
      part.isNotEmpty() && SEGMENT_REGEX.matches(part) && part !in RESERVED_KEYWORDS
    }
  }

  fun suggestFromAppName(appName: String): String {
    val slug = appName.lowercase()
      .replace(Regex("[^a-z0-9]+"), "")
      .ifEmpty { "myapp" }
    val safeSlug = if (slug.first().isDigit()) "app$slug" else slug
    val trimmed = safeSlug.take(24)
    return "com.bushbot.$trimmed"
  }
}

const val DEFAULT_STARTER_HTML = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Bushtech Offline App</title>
  <style>
    :root { --bg: #0b1110; --card: #13201c; --accent: #10e88a; --amber: #ffb547; --text: #ebf7f1; }
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      font-family: system-ui, -apple-system, sans-serif;
      background: radial-gradient(circle at top right, #163329, var(--bg) 60%);
      color: var(--text);
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
    }
    .card {
      width: 100%;
      max-width: 420px;
      background: var(--card);
      border: 1px solid rgba(16, 232, 138, 0.25);
      border-radius: 20px;
      padding: 28px;
      box-shadow: 0 20px 50px rgba(0, 0, 0, 0.45);
    }
    .badge {
      display: inline-block;
      padding: 4px 10px;
      border-radius: 999px;
      background: rgba(16, 232, 138, 0.14);
      color: var(--accent);
      font-size: 12px;
      font-weight: 700;
      letter-spacing: 0.06em;
      margin-bottom: 14px;
    }
    h1 { font-size: 24px; margin-bottom: 10px; }
    p { font-size: 14px; line-height: 1.55; color: #b5cfc3; margin-bottom: 20px; }
    .counter {
      font-size: 36px;
      font-weight: 800;
      color: var(--amber);
      margin-bottom: 16px;
    }
    button {
      width: 100%;
      border: none;
      border-radius: 12px;
      padding: 14px;
      font-size: 15px;
      font-weight: 700;
      background: var(--accent);
      color: #062117;
      cursor: pointer;
    }
    button:active { transform: scale(0.98); }
  </style>
</head>
<body>
  <div class="card">
    <span class="badge">BUSHTECH DEV · OFFLINE APP</span>
    <h1>Built on Android</h1>
    <p>Edit this HTML, CSS, and JavaScript right inside Bushtech Dev and compile it into a standalone APK offline.</p>
    <div class="counter" id="count">0</div>
    <button onclick="tap()">Tap to Increment</button>
  </div>
  <script>
    let n = 0;
    function tap() {
      n += 1;
      document.getElementById('count').textContent = n;
    }
  </script>
</body>
</html>"""
