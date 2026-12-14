package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.builder.InspectedApkInfo
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun StudioScreen(
  signingFingerprint: String,
  inspectedApk: InspectedApkInfo?,
  isDarkTheme: Boolean,
  onToggleTheme: (Boolean) -> Unit,
  onInspectApkUri: (Uri) -> Unit,
  modifier: Modifier = Modifier
) {
  val apkPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) onInspectApkUri(uri)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Brand Identity Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text("Bushtech Dev", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "HTML, Web to APK Converter",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = "Developed by kunashebushu-org · Bushtech Dev",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "Runs completely offline on Android. Compiles HTML5, CSS, JS, ZIP web bundles, and website wrappers into 4-byte zipaligned, v1+v2 signed Android APKs and exportable Android Studio projects.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // Theme Toggle Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Cyber-Botanical Dark Theme", style = MaterialTheme.typography.titleMedium)
              Text(
                "Switch between Obsidian Forge & Mineral Light",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Switch(
            checked = isDarkTheme,
            onCheckedChange = onToggleTheme,
            modifier = Modifier.testTag("theme_switch")
          )
        }
      }

      // Offline Signing Key Fingerprint
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Key, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Device RSA-2048 Signing Identity", style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = "Generated & stored offline on this device so all your compiled APKs share a consistent developer signature.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
          ) {
            Text(
              text = signingFingerprint.ifEmpty { "Generating RSA-2048 key..." },
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
            )
          }
        }
      }

      // Offline APK Inspector
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(Modifier.width(8.dp))
              Text("Offline APK Inspector", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(
              onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("inspect_apk_button")
            ) {
              Icon(Icons.Rounded.FileOpen, null, Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Pick APK")
            }
          }

          if (inspectedApk == null) {
            Text(
              text = "Build an APK in Forge or pick any .apk file to verify DEX, binary manifest, resources.arsc, and v1/v2 signatures.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "${inspectedApk.fileName} (${inspectedApk.sizeBytes / 1024} KB · ${inspectedApk.entryCount} entries)",
                  style = MaterialTheme.typography.titleSmall
                )
                InspectCheckRow("classes.dex compiled", inspectedApk.hasDex)
                InspectCheckRow("Binary AndroidManifest.xml", inspectedApk.hasManifest)
                InspectCheckRow("Binary resources.arsc", inspectedApk.hasResourcesArsc)
                InspectCheckRow("APK v1 JAR Signature (META-INF)", inspectedApk.hasV1Signature)
                InspectCheckRow("APK v2 Signature Block 42", inspectedApk.hasV2SignatureBlock)
                if (!inspectedApk.bushbotConfigJson.isNullOrBlank()) {
                  Spacer(Modifier.height(4.dp))
                  Text("bushbot_config.json:", style = MaterialTheme.typography.labelMedium)
                  Text(
                    text = inspectedApk.bushbotConfigJson,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }
      }

      // Installation Guide Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("How to Install Generated APKs", style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = "1. Tap 'Build APK' in Forge to compile and sign your app offline.\n" +
              "2. Tap 'Install / Open' or 'Save APK' to export it to your Downloads folder.\n" +
              "3. Open the saved .apk from Android Files and allow 'Install unknown apps' for your file manager when prompted.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun InspectCheckRow(label: String, ok: Boolean) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = Icons.Rounded.CheckCircle,
      contentDescription = null,
      tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
      modifier = Modifier.size(16.dp)
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = "$label: ${if (ok) "VERIFIED" else "MISSING"}",
      style = MaterialTheme.typography.bodySmall
    )
  }
}
