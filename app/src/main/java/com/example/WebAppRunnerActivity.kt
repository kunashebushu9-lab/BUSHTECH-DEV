package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import java.io.File

/**
 * Dedicated standalone WebApp runner activity launched by pinned Home Screen shortcuts
 * created from BushBot Tech.
 */
class WebAppRunnerActivity : ComponentActivity() {

  private var webView: WebView? = null

  @SuppressLint("SetJavaScriptEnabled")
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val mode = intent.getStringExtra(EXTRA_MODE) ?: "HTML"
    val target = intent.getStringExtra(EXTRA_TARGET) ?: ""
    val htmlFilePath = intent.getStringExtra(EXTRA_HTML_FILE_PATH)
    val jsEnabled = intent.getBooleanExtra(EXTRA_JS, true)
    val domEnabled = intent.getBooleanExtra(EXTRA_DOM, true)
    val zoomEnabled = intent.getBooleanExtra(EXTRA_ZOOM, false)
    val orientation = intent.getStringExtra(EXTRA_ORIENTATION) ?: "AUTO"
    val splashHex = intent.getStringExtra(EXTRA_SPLASH_HEX) ?: "#0B1110"

    when (orientation) {
      "PORTRAIT" -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      "LANDSCAPE" -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }

    val bg = runCatching { Color.parseColor(splashHex) }.getOrDefault(Color.parseColor("#0B1110"))
    val root = FrameLayout(this).apply { setBackgroundColor(bg) }

    val wv = WebView(this).apply {
      setBackgroundColor(bg)
      settings.javaScriptEnabled = jsEnabled
      settings.domStorageEnabled = domEnabled
      settings.setSupportZoom(zoomEnabled)
      settings.builtInZoomControls = zoomEnabled
      settings.displayZoomControls = false
      settings.allowFileAccess = true
      settings.loadWithOverviewMode = true
      settings.useWideViewPort = true
      settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
      webViewClient = WebViewClient()
      webChromeClient = WebChromeClient()
    }
    webView = wv

    root.addView(
      wv,
      FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    )
    setContentView(root)

    onBackPressedDispatcher.addCallback(
      this,
      object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
          if (wv.canGoBack()) {
            wv.goBack()
          } else {
            finish()
          }
        }
      }
    )

    if (mode == "URL" && target.isNotBlank()) {
      wv.loadUrl(target)
    } else {
      val html = htmlFilePath?.let { path ->
        runCatching { File(path).readText() }.getOrNull()
      } ?: "<html><body><h2>Empty HTML App</h2></body></html>"
      wv.loadDataWithBaseURL("https://bushbot.local/", html, "text/html", "UTF-8", null)
    }
  }

  companion object {
    const val EXTRA_MODE = "extra_mode"
    const val EXTRA_TARGET = "extra_target"
    const val EXTRA_HTML_FILE_PATH = "extra_html_file_path"
    const val EXTRA_JS = "extra_js"
    const val EXTRA_DOM = "extra_dom"
    const val EXTRA_ZOOM = "extra_zoom"
    const val EXTRA_ORIENTATION = "extra_orientation"
    const val EXTRA_SPLASH_HEX = "extra_splash_hex"

    fun createShortcutIntent(
      context: Context,
      mode: String,
      target: String,
      htmlFilePath: String?,
      jsEnabled: Boolean,
      domEnabled: Boolean,
      zoomEnabled: Boolean,
      orientation: String,
      splashHex: String
    ): Intent {
      return Intent(context, WebAppRunnerActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        putExtra(EXTRA_MODE, mode)
        putExtra(EXTRA_TARGET, target)
        putExtra(EXTRA_HTML_FILE_PATH, htmlFilePath)
        putExtra(EXTRA_JS, jsEnabled)
        putExtra(EXTRA_DOM, domEnabled)
        putExtra(EXTRA_ZOOM, zoomEnabled)
        putExtra(EXTRA_ORIENTATION, orientation)
        putExtra(EXTRA_SPLASH_HEX, splashHex)
      }
    }
  }
}
