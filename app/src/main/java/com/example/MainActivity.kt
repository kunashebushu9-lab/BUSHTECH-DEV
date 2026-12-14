package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.BushBotViewModel
import com.example.ui.ForgeRoute
import com.example.ui.PreviewRoute
import com.example.ui.ProjectsRoute
import com.example.ui.StudioRoute
import com.example.ui.TemplatesRoute
import com.example.ui.components.BuildPipelineBottomSheet
import com.example.ui.screens.ForgeScreen
import com.example.ui.screens.LivePreviewScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.BushBotTheme
import java.io.File

private data class NavTab(
  val route: Any,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: BushBotViewModel = viewModel()
      val darkOverride by vm.darkThemeOverride.collectAsStateWithLifecycle()
      val useDark = darkOverride ?: isSystemInDarkTheme()

      BushBotTheme(darkTheme = useDark) {
        BushBotAppShell(vm = vm, isDarkTheme = useDark)
      }
    }
  }
}

@Composable
private fun BushBotAppShell(
  vm: BushBotViewModel,
  isDarkTheme: Boolean
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = navBackStackEntry?.destination

  val spec by vm.currentSpec.collectAsStateWithLifecycle()
  val buildState by vm.buildState.collectAsStateWithLifecycle()
  val projects by vm.filteredProjects.collectAsStateWithLifecycle()
  val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
  val filterMode by vm.filterMode.collectAsStateWithLifecycle()
  val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
  val signingFingerprint by vm.signingFingerprint.collectAsStateWithLifecycle()
  val inspectedApk by vm.inspectedApk.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(statusBanner) {
    val msg = statusBanner ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    vm.clearStatusBanner()
  }

  var pendingFileToSave by remember { mutableStateOf<File?>(null) }
  var pendingSaveMsg by remember { mutableStateOf("Saved file") }

  val saveApkLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
  ) { targetUri ->
    val src = pendingFileToSave
    if (targetUri != null && src != null && src.exists()) {
      vm.copyFileToUri(src, targetUri, pendingSaveMsg)
    }
    pendingFileToSave = null
  }

  val saveZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/zip")
  ) { targetUri ->
    val src = pendingFileToSave
    if (targetUri != null && src != null && src.exists()) {
      vm.copyFileToUri(src, targetUri, pendingSaveMsg)
    }
    pendingFileToSave = null
  }

  val tabs = remember {
    listOf(
      NavTab(ForgeRoute, "Forge", Icons.Rounded.Build, Icons.Outlined.Build, "nav_forge"),
      NavTab(ProjectsRoute, "Projects", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "nav_projects"),
      NavTab(TemplatesRoute, "Templates", Icons.Rounded.AutoAwesomeMotion, Icons.Outlined.AutoAwesomeMotion, "nav_templates"),
      NavTab(StudioRoute, "Studio", Icons.Rounded.Info, Icons.Outlined.Info, "nav_studio")
    )
  }

  val isPreviewScreen = currentDest?.hasRoute(PreviewRoute::class) == true

  fun navigateToTab(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp && !isPreviewScreen

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (!useRail && !isPreviewScreen) {
          NavigationBar(
            windowInsets = WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.surface
          ) {
            tabs.forEach { tab ->
              val selected = currentDest?.hasRoute(tab.route::class) == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.tag)
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (useRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEach { tab ->
              val selected = currentDest?.hasRoute(tab.route::class) == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.tag)
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ForgeRoute,
          modifier = Modifier.weight(1f)
        ) {
          composable<ForgeRoute> {
            ForgeScreen(
              spec = spec,
              onModeChange = vm::setSourceMode,
              onAppNameChange = vm::updateAppName,
              onPackageNameChange = vm::updatePackageName,
              onVersionNameChange = vm::updateVersionName,
              onVersionCodeChange = vm::updateVersionCode,
              onWebsiteUrlChange = vm::updateWebsiteUrl,
              onHtmlChange = vm::updateHtmlContent,
              onInsertSnippet = vm::appendHtmlSnippet,
              onImportHtmlOrZip = vm::importHtmlOrZip,
              onPickIconUri = vm::updateIconUri,
              onOrientationChange = vm::updateOrientation,
              onThemeColorChange = vm::updateThemeColor,
              onSplashColorChange = vm::updateSplashColor,
              onToggleOptions = vm::updateToggles,
              onNewDraft = vm::startNewDraft,
              onSaveDraft = vm::saveCurrentDraft,
              onOpenPreview = { navController.navigate(PreviewRoute) },
              onBuildApk = vm::buildCurrentApk
            )
          }

          composable<ProjectsRoute> {
            ProjectsScreen(
              projects = projects,
              searchQuery = searchQuery,
              filterMode = filterMode,
              onSearchChange = vm::setSearchQuery,
              onFilterModeChange = vm::setFilterMode,
              onEditProject = { entity ->
                vm.loadProjectIntoForge(entity)
                navigateToTab(ForgeRoute)
              },
              onPreviewProject = { entity ->
                vm.loadProjectIntoForge(entity)
                navController.navigate(PreviewRoute)
              },
              onOpenApkInstaller = vm::openApkWithSystemHandler,
              onSaveApkToDevice = { file ->
                pendingFileToSave = file
                pendingSaveMsg = "APK saved to ${file.name}"
                saveApkLauncher.launch(file.name)
              },
              onShareApk = { file ->
                vm.shareFile(file, "application/vnd.android.package-archive", "Share APK")
              },
              onExportSourceZip = { entity ->
                vm.exportSourceZip(entity.toBuildSpec()) { zipFile ->
                  pendingFileToSave = zipFile
                  pendingSaveMsg = "Android Studio project exported (${zipFile.name})"
                  saveZipLauncher.launch(zipFile.name)
                }
              },
              onPinShortcut = { entity -> vm.pinWebAppShortcut(entity.toBuildSpec()) },
              onDeleteProject = vm::deleteProject,
              onGoToForge = { navigateToTab(ForgeRoute) }
            )
          }

          composable<TemplatesRoute> {
            TemplatesScreen(
              onUseTemplate = { tpl ->
                vm.loadTemplateIntoForge(tpl)
                navigateToTab(ForgeRoute)
              },
              onPreviewTemplate = { tpl ->
                vm.loadTemplateIntoForge(tpl)
                navController.navigate(PreviewRoute)
              }
            )
          }

          composable<StudioRoute> {
            StudioScreen(
              signingFingerprint = signingFingerprint,
              inspectedApk = inspectedApk,
              isDarkTheme = isDarkTheme,
              onToggleTheme = vm::toggleDarkTheme,
              onInspectApkUri = vm::inspectApkFromUri
            )
          }

          composable<PreviewRoute> {
            LivePreviewScreen(
              spec = spec,
              onBack = { navController.popBackStack() },
              onBuildApk = {
                navController.popBackStack()
                vm.buildCurrentApk()
              }
            )
          }
        }
      }
    }

    BuildPipelineBottomSheet(
      state = buildState,
      spec = spec,
      onDismiss = vm::dismissBuildDialog,
      onSaveApkToDevice = { file ->
        pendingFileToSave = file
        pendingSaveMsg = "APK saved (${file.name})"
        saveApkLauncher.launch(file.name)
      },
      onShareApk = { file ->
        vm.shareFile(file, "application/vnd.android.package-archive", "Share Built APK")
      },
      onOpenApkInstaller = vm::openApkWithSystemHandler,
      onExportSourceZip = {
        vm.exportSourceZip(spec) { zipFile ->
          pendingFileToSave = zipFile
          pendingSaveMsg = "Android Studio project exported (${zipFile.name})"
          saveZipLauncher.launch(zipFile.name)
        }
      },
      onPinShortcut = { vm.pinWebAppShortcut(spec) }
    )
  }
}
