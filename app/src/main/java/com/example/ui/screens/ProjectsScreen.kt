package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppProjectEntity
import com.example.ui.components.AppIconBadge
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
  projects: List<AppProjectEntity>,
  searchQuery: String,
  filterMode: String,
  onSearchChange: (String) -> Unit,
  onFilterModeChange: (String) -> Unit,
  onEditProject: (AppProjectEntity) -> Unit,
  onPreviewProject: (AppProjectEntity) -> Unit,
  onOpenApkInstaller: (File) -> Unit,
  onSaveApkToDevice: (File) -> Unit,
  onShareApk: (File) -> Unit,
  onExportSourceZip: (AppProjectEntity) -> Unit,
  onPinShortcut: (AppProjectEntity) -> Unit,
  onDeleteProject: (Long) -> Unit,
  onGoToForge: () -> Unit,
  modifier: Modifier = Modifier
) {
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
        .padding(horizontal = 16.dp)
    ) {
      Spacer(modifier = Modifier.height(12.dp))
      Text("Offline Projects", style = MaterialTheme.typography.headlineMedium)
      Text(
        text = "Saved HTML & website builds stored locally on your device.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("projects_search_input"),
        placeholder = { Text("Search by app name or package...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium
      )

      Spacer(modifier = Modifier.height(8.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "All", "HTML" to "HTML Code", "URL" to "Website").forEach { (key, label) ->
          FilterChip(
            selected = filterMode == key,
            onClick = { onFilterModeChange(key) },
            label = { Text(label) },
            modifier = Modifier.testTag("filter_${key.lowercase()}")
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (projects.isEmpty()) {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_apk_crate),
              contentDescription = "Empty projects workspace artwork",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp))
            )
            Text(
              text = "No Builds Yet",
              style = MaterialTheme.typography.titleLarge
            )
            Text(
              text = "Write HTML code, paste a website URL, or pick an offline template in Forge to compile your first Android APK.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
              onClick = onGoToForge,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("empty_projects_go_forge_button")
            ) {
              Text("Open Forge Studio")
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(projects, key = { it.id }) { project ->
            val apkFile = project.lastApkPath?.let { File(it) }?.takeIf { it.exists() }
            val dateText = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
              .format(Date(project.updatedAtMillis))

            Card(
              shape = MaterialTheme.shapes.large,
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("project_card_${project.id}")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  AppIconBadge(
                    appName = project.appName,
                    iconUriString = project.iconUriString,
                    themeColorHex = project.themeColorHex,
                    splashColorHex = project.splashColorHex,
                    size = 54.dp
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = project.appName,
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = project.packageName,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Icon(
                            imageVector = if (project.mode == "URL") Icons.Rounded.Language else Icons.Rounded.Code,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = if (project.mode == "URL") "WEB" else "HTML",
                            style = MaterialTheme.typography.labelSmall
                          )
                        }
                      }
                      Text(
                        text = if (apkFile != null) {
                          "v${project.versionName} · ${apkFile.length() / 1024} KB · $dateText"
                        } else {
                          "Draft · $dateText"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  IconButton(
                    onClick = { onDeleteProject(project.id) },
                    modifier = Modifier.testTag("delete_project_${project.id}")
                  ) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete ${project.appName}",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedButton(
                    onClick = { onEditProject(project) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("edit_project_${project.id}")
                  ) {
                    Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                  }
                  OutlinedButton(
                    onClick = { onPreviewProject(project) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("preview_project_${project.id}")
                  ) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preview")
                  }
                  if (apkFile != null) {
                    Button(
                      onClick = { onOpenApkInstaller(apkFile) },
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("install_apk_${project.id}")
                    ) {
                      Icon(Icons.Rounded.InstallMobile, null, Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Install")
                    }
                    OutlinedButton(
                      onClick = { onSaveApkToDevice(apkFile) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Save APK")
                    }
                    OutlinedButton(
                      onClick = { onShareApk(apkFile) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Share")
                    }
                  }
                  OutlinedButton(
                    onClick = { onExportSourceZip(project) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(Icons.Rounded.FolderZip, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Source ZIP")
                  }
                  OutlinedButton(
                    onClick = { onPinShortcut(project) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(Icons.Rounded.PushPin, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pin")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
