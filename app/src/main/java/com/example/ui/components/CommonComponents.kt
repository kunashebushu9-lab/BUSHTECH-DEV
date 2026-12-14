package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.builder.AppBuildSpec
import com.example.builder.BuildLogLine
import com.example.builder.BuildPipelineState
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@Composable
fun AppIconBadge(
  appName: String,
  iconUriString: String?,
  themeColorHex: String,
  splashColorHex: String,
  size: Dp = 52.dp,
  modifier: Modifier = Modifier
) {
  val accent = parseColorHex(themeColorHex, MaterialTheme.colorScheme.primary)
  val bg = parseColorHex(splashColorHex, MaterialTheme.colorScheme.surfaceVariant)
  val initials = appName.trim()
    .split(Regex("\\s+"))
    .filter { it.isNotEmpty() }
    .take(2)
    .joinToString("") { it.first().uppercaseChar().toString() }
    .ifEmpty { "BB" }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(14.dp))
      .background(Brush.linearGradient(listOf(bg, accent.copy(alpha = 0.25f))))
      .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center
  ) {
    if (!iconUriString.isNullOrBlank()) {
      AsyncImage(
        model = Uri.parse(iconUriString),
        contentDescription = "$appName app icon",
        modifier = Modifier
          .size(size)
          .clip(RoundedCornerShape(14.dp)),
        contentScale = ContentScale.Crop
      )
    } else {
      Text(
        text = initials,
        color = accent,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (size.value * 0.36f).sp,
        maxLines = 1
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchRow(
  label: String,
  selectedHex: String,
  swatches: List<String>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        text = selectedHex,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      swatches.forEach { hex ->
        val color = parseColorHex(hex, MaterialTheme.colorScheme.primary)
        val selected = hex.equals(selectedHex, ignoreCase = true)
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .border(
              width = if (selected) 3.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
              shape = CircleShape
            )
            .clickable { onSelect(hex) }
            .testTag("swatch_${hex.removePrefix("#")}")
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildPipelineBottomSheet(
  state: BuildPipelineState,
  spec: AppBuildSpec,
  onDismiss: () -> Unit,
  onSaveApkToDevice: (File) -> Unit,
  onShareApk: (File) -> Unit,
  onOpenApkInstaller: (File) -> Unit,
  onExportSourceZip: () -> Unit,
  onPinShortcut: () -> Unit
) {
  if (state is BuildPipelineState.Idle) return

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = when (state) {
              is BuildPipelineState.Success -> Icons.Rounded.CheckCircle
              is BuildPipelineState.Failure -> Icons.Rounded.ErrorOutline
              else -> Icons.Rounded.Android
            },
            contentDescription = "Build status icon",
            tint = when (state) {
              is BuildPipelineState.Success -> MaterialTheme.colorScheme.primary
              is BuildPipelineState.Failure -> MaterialTheme.colorScheme.error
              else -> MaterialTheme.colorScheme.secondary
            },
            modifier = Modifier.size(28.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = when (state) {
                is BuildPipelineState.Running -> "Compiling Offline APK..."
                is BuildPipelineState.Success -> "APK Built & Signed!"
                is BuildPipelineState.Failure -> "Build Failed"
                BuildPipelineState.Idle -> ""
              },
              style = MaterialTheme.typography.titleLarge
            )
            Text(
              text = "${spec.appName} (${spec.packageName})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (state !is BuildPipelineState.Running) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_build_sheet_button")
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close build sheet")
          }
        }
      }

      if (state is BuildPipelineState.Running) {
        LinearProgressIndicator(
          progress = { state.progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
        )
      }

      val logs: List<BuildLogLine> = when (state) {
        is BuildPipelineState.Running -> state.logs
        is BuildPipelineState.Success -> state.logs
        is BuildPipelineState.Failure -> state.logs
        BuildPipelineState.Idle -> emptyList()
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          logs.forEach { line ->
            Text(
              text = "[${line.step}/${line.totalSteps}] ${line.message}",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.5.sp,
              lineHeight = 16.sp,
              color = if (line.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      if (state is BuildPipelineState.Success) {
        val apkFile = File(state.apkPath)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "Output: ${apkFile.name} (${state.apkSizeBytes / 1024} KB)",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
              text = "v1 JAR + v2 APK Sig Block 42 · SHA-256: ${state.sha256Fingerprint.take(29)}...",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = { onOpenApkInstaller(apkFile) },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("open_apk_installer_button")
          ) {
            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Install / Open")
          }
          FilledTonalButton(
            onClick = { onSaveApkToDevice(apkFile) },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("save_apk_saf_button")
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save APK")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = { onShareApk(apkFile) },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("share_apk_button")
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Share APK")
          }
          OutlinedButton(
            onClick = onExportSourceZip,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("export_source_zip_button")
          ) {
            Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Source ZIP")
          }
        }

        OutlinedButton(
          onClick = onPinShortcut,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("pin_webapp_shortcut_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
        ) {
          Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Pin Web App to Home Screen")
        }
      }

      if (state is BuildPipelineState.Failure) {
        Text(
          text = state.reason,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error
        )
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
        ) {
          Text("Back to Editor")
        }
      }
    }
  }
}

fun parseColorHex(hex: String, fallback: Color): Color {
  return try {
    Color(android.graphics.Color.parseColor(hex))
  } catch (_: Exception) {
    fallback
  }
}
