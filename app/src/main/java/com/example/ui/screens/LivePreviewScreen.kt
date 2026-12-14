package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.builder.AppBuildSpec
import com.example.builder.AppSourceMode
import com.example.ui.components.parseColorHex

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LivePreviewScreen(
  spec: AppBuildSpec,
  onBack: () -> Unit,
  onBuildApk: () -> Unit,
  modifier: Modifier = Modifier
) {
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var loadProgress by remember { mutableIntStateOf(100) }
  var canGoBackInWeb by remember { mutableStateOf(false) }

  BackHandler {
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else {
      onBack()
    }
  }

  val splashBgColor = parseColorHex(spec.splashColorHex, MaterialTheme.colorScheme.background)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = spec.appName.ifBlank { "Live Sandbox" },
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (spec.mode == AppSourceMode.URL) spec.websiteUrl else "Offline HTML5 Sandbox",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("preview_back_button")
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to editor")
          }
        },
        actions = {
          IconButton(
            onClick = { webViewRef?.reload() },
            modifier = Modifier.testTag("preview_reload_button")
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Reload preview")
          }
          Button(
            onClick = onBuildApk,
            modifier = Modifier
              .padding(end = 10.dp)
              .testTag("preview_build_button")
          ) {
            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Build")
          }
        }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      if (spec.showProgressBar && loadProgress < 100) {
        LinearProgressIndicator(
          progress = { loadProgress / 100f },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
        )
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        AndroidView(
          modifier = Modifier
            .fillMaxSize()
            .testTag("live_preview_webview"),
          factory = { context ->
            WebView(context).apply {
              setBackgroundColor(splashBgColor.toArgb())
              settings.javaScriptEnabled = spec.enableJavaScript
              settings.domStorageEnabled = spec.enableDomStorage
              settings.setSupportZoom(spec.enableZoom)
              settings.builtInZoomControls = spec.enableZoom
              settings.displayZoomControls = false
              settings.allowFileAccess = true
              settings.loadWithOverviewMode = true
              settings.useWideViewPort = true
              settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

              webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                  canGoBackInWeb = view?.canGoBack() == true
                }
              }
              webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                  loadProgress = newProgress
                }
              }

              if (spec.mode == AppSourceMode.URL && spec.websiteUrl.isNotBlank()) {
                loadUrl(spec.websiteUrl.trim())
              } else {
                loadDataWithBaseURL(
                  "https://bushbot.local/",
                  spec.htmlContent,
                  "text/html",
                  "UTF-8",
                  null
                )
              }
              webViewRef = this
            }
          },
          update = { wv ->
            wv.settings.javaScriptEnabled = spec.enableJavaScript
            wv.settings.domStorageEnabled = spec.enableDomStorage
            wv.settings.setSupportZoom(spec.enableZoom)
            wv.settings.builtInZoomControls = spec.enableZoom
          }
        )
      }

      Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "JS: ${if (spec.enableJavaScript) "ON" else "OFF"} · Orientation: ${spec.orientation.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = if (canGoBackInWeb) "Swipe/Back navigates history" else "Sandbox Ready",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }
    }
  }
}
