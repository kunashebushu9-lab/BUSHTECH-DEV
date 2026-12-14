package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.builder.AppBuildSpec
import com.example.builder.AppSourceMode
import com.example.builder.PackageNameUtils
import com.example.builder.ScreenOrientationMode
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ColorSwatchRow
import com.example.ui.theme.JetBrainsMonoFamily

private val ACCENT_SWATCHES = listOf(
  "#10E88A", "#FFB547", "#4FD8EB", "#FF7B54", "#A78BFA", "#F43F5E"
)

private val SPLASH_SWATCHES = listOf(
  "#0B1110", "#101418", "#0D131A", "#161210", "#18122B", "#FFFFFF"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForgeScreen(
  spec: AppBuildSpec,
  onModeChange: (AppSourceMode) -> Unit,
  onAppNameChange: (String) -> Unit,
  onPackageNameChange: (String) -> Unit,
  onVersionNameChange: (String) -> Unit,
  onVersionCodeChange: (String) -> Unit,
  onWebsiteUrlChange: (String) -> Unit,
  onHtmlChange: (String) -> Unit,
  onInsertSnippet: (String) -> Unit,
  onImportHtmlOrZip: (Uri) -> Unit,
  onPickIconUri: (Uri?) -> Unit,
  onOrientationChange: (ScreenOrientationMode) -> Unit,
  onThemeColorChange: (String) -> Unit,
  onSplashColorChange: (String) -> Unit,
  onToggleOptions: (js: Boolean, dom: Boolean, zoom: Boolean, full: Boolean, progress: Boolean) -> Unit,
  onNewDraft: () -> Unit,
  onSaveDraft: () -> Unit,
  onOpenPreview: () -> Unit,
  onBuildApk: () -> Unit,
  modifier: Modifier = Modifier
) {
  val iconPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) onPickIconUri(uri)
  }

  val fileImporter = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) onImportHtmlOrZip(uri)
  }

  var showBehaviorOptions by remember { mutableStateOf(false) }
  val isPkgValid = PackageNameUtils.isValidPackageName(spec.packageName)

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
      // Hero Banner Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_forge_banner),
            contentDescription = "Bushtech Dev studio banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    Color(0xE60A110F),
                    Color(0xB30A110F),
                    Color(0x400A110F)
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
              ) {
                Text(
                  text = "100% OFFLINE COMPILER",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
              IconButton(
                onClick = onNewDraft,
                modifier = Modifier.testTag("new_draft_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Reset draft",
                  tint = Color(0xFFE8F5EE)
                )
              }
            }
            Column {
              Text(
                text = "Bushtech Dev",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFE8F5EE)
              )
              Text(
                text = "HTML, Web to APK Converter · kunashebushu-org",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB7D6C8)
              )
            }
          }
        }
      }

      // Source Mode Segmented Control
      SingleChoiceSegmentedButtonRow(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("source_mode_selector")
      ) {
        AppSourceMode.entries.forEachIndexed { idx, mode ->
          SegmentedButton(
            selected = spec.mode == mode,
            onClick = { onModeChange(mode) },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = AppSourceMode.entries.size),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("mode_${mode.name.lowercase()}"),
            icon = {
              Icon(
                imageVector = if (mode == AppSourceMode.HTML) Icons.Rounded.Code else Icons.Rounded.Language,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
            }
          ) {
            Text(mode.label, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      // Source Input Card (HTML Code or Website URL)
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
          if (spec.mode == AppSourceMode.HTML) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text("HTML / CSS / JS Source", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${spec.htmlContent.lines().size} lines · ${spec.htmlContent.length} chars" +
                    if (spec.extraFiles.isNotEmpty()) " + ${spec.extraFiles.size} bundled files" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              OutlinedButton(
                onClick = {
                  fileImporter.launch(arrayOf("text/html", "application/zip", "application/x-zip-compressed"))
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("import_html_zip_button")
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import")
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              AssistChip(
                onClick = {
                  onInsertSnippet("<button onclick=\"alert('Hello from Bushtech APK!')\" style=\"padding:12px 20px;border-radius:10px;background:#10E88A;border:none;font-weight:bold;\">Click Me</button>")
                },
                label = { Text("+ JS Button") },
                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("snippet_button")
              )
              AssistChip(
                onClick = {
                  onInsertSnippet("<div style=\"margin-top:14px;padding:14px;border-radius:12px;background:#192823;color:#E8F5EE;\"><h3>Offline Section</h3><p>Added in Bushtech Dev</p></div>")
                },
                label = { Text("+ Card Block") },
                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("snippet_card")
              )
              AssistChip(
                onClick = {
                  onInsertSnippet("<script>\nconsole.log('Bushtech offline script active');\n</script>")
                },
                label = { Text("+ Script Tag") },
                leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("snippet_script")
              )
            }

            OutlinedTextField(
              value = spec.htmlContent,
              onValueChange = onHtmlChange,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 210.dp, max = 340.dp)
                .testTag("html_code_input"),
              textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
              ),
              label = { Text("index.html") },
              placeholder = { Text("Paste or write your HTML5 code here...") },
              shape = MaterialTheme.shapes.medium
            )
          } else {
            Text("Website URL to Android App", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "Packages any responsive website or web app into a standalone Android WebView APK with custom offline fallback.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
              value = spec.websiteUrl,
              onValueChange = onWebsiteUrlChange,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("website_url_input"),
              label = { Text("Website URL") },
              placeholder = { Text("https://yourdomain.com") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
              shape = MaterialTheme.shapes.medium
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("https://", "https://github.com", "https://wikipedia.org").forEach { prefix ->
                AssistChip(
                  onClick = { onWebsiteUrlChange(prefix) },
                  label = { Text(prefix.removePrefix("https://").ifEmpty { "https://" }) }
                )
              }
            }
          }
        }
      }

      // App Identity & Custom Icon Card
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
          Text("App Identity & Launcher Icon", style = MaterialTheme.typography.titleMedium)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            AppIconBadge(
              appName = spec.appName,
              iconUriString = spec.iconUriString,
              themeColorHex = spec.themeColorHex,
              splashColorHex = spec.splashColorHex,
              size = 64.dp
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    iconPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pick_app_icon_button")
                ) {
                  Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Pick Icon")
                }
                if (spec.iconUriString != null) {
                  TextButton(
                    onClick = { onPickIconUri(null) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Text("Use Monogram")
                  }
                }
              }
              Text(
                text = "Auto-generates mdpi through xxxhdpi PNG mipmaps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          OutlinedTextField(
            value = spec.appName,
            onValueChange = onAppNameChange,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("app_name_input"),
            label = { Text("App Name") },
            singleLine = true,
            shape = MaterialTheme.shapes.medium
          )

          OutlinedTextField(
            value = spec.packageName,
            onValueChange = onPackageNameChange,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("package_name_input"),
            label = { Text("Android Package ID") },
            isError = !isPkgValid,
            supportingText = {
              Text(
                text = if (isPkgValid) {
                  "Valid Android package identifier"
                } else {
                  "Use lowercase dot segments, e.g. com.bushbot.myapp"
                }
              )
            },
            textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.5.sp),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            OutlinedTextField(
              value = spec.versionName,
              onValueChange = onVersionNameChange,
              modifier = Modifier
                .weight(1f)
                .testTag("version_name_input"),
              label = { Text("Version Name") },
              singleLine = true,
              shape = MaterialTheme.shapes.medium
            )
            OutlinedTextField(
              value = spec.versionCode.toString(),
              onValueChange = onVersionCodeChange,
              modifier = Modifier
                .weight(1f)
                .testTag("version_code_input"),
              label = { Text("Version Code") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = MaterialTheme.shapes.medium
            )
          }
        }
      }

      // Expandable WebView & Appearance Configuration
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
              Icon(
                Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("WebView & Appearance", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(
              onClick = { showBehaviorOptions = !showBehaviorOptions },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toggle_behavior_options")
            ) {
              Text(if (showBehaviorOptions) "Hide" else "Customize")
            }
          }

          AnimatedVisibility(visible = showBehaviorOptions) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Column {
                Text(
                  text = "Screen Orientation",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  ScreenOrientationMode.entries.forEach { ori ->
                    FilterChip(
                      selected = spec.orientation == ori,
                      onClick = { onOrientationChange(ori) },
                      label = { Text(ori.label) },
                      modifier = Modifier.testTag("orientation_${ori.name.lowercase()}")
                    )
                  }
                }
              }

              ColorSwatchRow(
                label = "Accent / Icon Color",
                selectedHex = spec.themeColorHex,
                swatches = ACCENT_SWATCHES,
                onSelect = onThemeColorChange
              )

              ColorSwatchRow(
                label = "Splash & Window Background",
                selectedHex = spec.splashColorHex,
                swatches = SPLASH_SWATCHES,
                onSelect = onSplashColorChange
              )

              BehaviorSwitchRow(
                title = "JavaScript Engine",
                subtitle = "Run interactive scripts & web apps",
                checked = spec.enableJavaScript,
                onCheckedChange = { onToggleOptions(it, spec.enableDomStorage, spec.enableZoom, spec.fullscreen, spec.showProgressBar) }
              )
              BehaviorSwitchRow(
                title = "DOM LocalStorage",
                subtitle = "Persist offline app state & scores",
                checked = spec.enableDomStorage,
                onCheckedChange = { onToggleOptions(spec.enableJavaScript, it, spec.enableZoom, spec.fullscreen, spec.showProgressBar) }
              )
              BehaviorSwitchRow(
                title = "Fullscreen Immersive",
                subtitle = "Hide Android status & nav bars",
                checked = spec.fullscreen,
                onCheckedChange = { onToggleOptions(spec.enableJavaScript, spec.enableDomStorage, spec.enableZoom, it, spec.showProgressBar) }
              )
              BehaviorSwitchRow(
                title = "Pinch-to-Zoom",
                subtitle = "Allow zoom gestures in WebView",
                checked = spec.enableZoom,
                onCheckedChange = { onToggleOptions(spec.enableJavaScript, spec.enableDomStorage, it, spec.fullscreen, spec.showProgressBar) }
              )
              BehaviorSwitchRow(
                title = "Top Loading Bar",
                subtitle = "Display progress while page loads",
                checked = spec.showProgressBar,
                onCheckedChange = { onToggleOptions(spec.enableJavaScript, spec.enableDomStorage, spec.enableZoom, spec.fullscreen, it) }
              )
            }
          }
        }
      }

      // Primary Action Bar: Preview + Save + Build APK
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onOpenPreview,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("live_preview_button")
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Preview")
        }
        OutlinedButton(
          onClick = onSaveDraft,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("save_draft_button")
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Save")
        }
      }

      Button(
        onClick = onBuildApk,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(16.dp))
          .testTag("build_apk_button")
      ) {
        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Compile & Sign Offline APK", style = MaterialTheme.typography.titleMedium)
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun BehaviorSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
