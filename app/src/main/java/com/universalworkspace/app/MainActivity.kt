package com.universalworkspace.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.universalworkspace.app.data.ThemeMode
import com.universalworkspace.app.ui.components.PopupWebViewDialog
import com.universalworkspace.app.ui.screens.DirectoryScreen
import com.universalworkspace.app.ui.screens.DownloadsScreen
import com.universalworkspace.app.ui.screens.SettingsScreen
import com.universalworkspace.app.ui.screens.WindowManagerScreen
import com.universalworkspace.app.ui.screens.WorkspaceScreen
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismWorkspaceTheme

class MainActivity : ComponentActivity() {
    private val viewModel: WorkspaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val permissionPrompt by viewModel.permissionPrompt.collectAsStateWithLifecycle()
            val popupRequest by viewModel.popupRequest.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkPreferred = when (state.preferences.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            PrismWorkspaceTheme(themeMode = state.preferences.themeMode) {
                val palette = PrismTheme.palette
                val snackbarHostState = remember { SnackbarHostState() }

                // File chooser support for uploads across all isolated WebViews
                var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
                val fileChooserLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    val cb = pendingFileCallback
                    pendingFileCallback = null
                    if (cb != null) {
                        val uris = if (result.resultCode == Activity.RESULT_OK) {
                            extractUris(result.data)
                        } else {
                            null
                        }
                        cb.onReceiveValue(uris)
                    }
                }

                // Runtime Android permission launcher for web Camera / Mic / Location requests
                var pendingGrantAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                val runtimePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    val allGranted = results.values.isNotEmpty() && results.values.all { it }
                    val action = pendingGrantAction
                    pendingGrantAction = null
                    if (allGranted) {
                        action?.invoke()
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.fileChooserRequest.collect { req ->
                        pendingFileCallback?.onReceiveValue(null)
                        pendingFileCallback = req.callback
                        val intent = runCatching { req.params.createIntent() }.getOrElse {
                            Intent(Intent.ACTION_GET_CONTENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                            }
                        }
                        runCatching { fileChooserLauncher.launch(intent) }.onFailure {
                            req.callback.onReceiveValue(null)
                            pendingFileCallback = null
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.toastMessage.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                // Smart Back navigation: sub-screen → Workspace → exit maximize → WebView history
                BackHandler(
                    enabled = state.destination != AppDestination.WORKSPACE ||
                        state.maximizedPaneWindowId != null ||
                        (state.activeWindow?.let { state.runtimeMap[it.id]?.canGoBack == true } == true)
                ) {
                    when {
                        state.destination == AppDestination.DOWNLOADS -> viewModel.navigateTo(AppDestination.SETTINGS)
                        state.destination != AppDestination.WORKSPACE -> viewModel.navigateTo(AppDestination.WORKSPACE)
                        state.maximizedPaneWindowId != null -> {
                            state.activeWindow?.let { viewModel.toggleMaximizePane(it.id) }
                        }
                        else -> {
                            val active = state.activeWindow
                            if (active != null && !viewModel.goBack(active.id)) {
                                finish()
                            }
                        }
                    }
                }

                val showBottomDock = state.destination != AppDestination.DOWNLOADS &&
                    !(state.destination == AppDestination.WORKSPACE && state.headerCollapsed)

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    containerColor = palette.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showBottomDock) {
                            PrismBottomDock(
                                current = state.destination,
                                windowCount = state.windows.size,
                                onNavigate = { viewModel.navigateTo(it) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(targetState = state.destination, label = "prism_nav") { dest ->
                            when (dest) {
                                AppDestination.WORKSPACE -> WorkspaceScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    darkModePreferred = darkPreferred
                                )
                                AppDestination.MANAGER -> WindowManagerScreen(
                                    state = state,
                                    viewModel = viewModel
                                )
                                AppDestination.DIRECTORY -> DirectoryScreen(
                                    state = state,
                                    viewModel = viewModel
                                )
                                AppDestination.SETTINGS -> SettingsScreen(
                                    state = state,
                                    viewModel = viewModel
                                )
                                AppDestination.DOWNLOADS -> DownloadsScreen(
                                    state = state,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }

                // Native permission confirmation dialog (never silently auto-grants web permissions)
                permissionPrompt?.let { prompt ->
                    val readable = if (prompt.isGeolocation) {
                        "Location"
                    } else {
                        prompt.resources.joinToString(", ") { res ->
                            when {
                                res.contains("AUDIO", ignoreCase = true) -> "Microphone"
                                res.contains("VIDEO", ignoreCase = true) -> "Camera"
                                else -> "Device Media"
                            }
                        }.ifBlank { "Device Permission" }
                    }
                    AlertDialog(
                        onDismissRequest = {
                            prompt.onDeny()
                            viewModel.dismissPermissionPrompt()
                        },
                        containerColor = palette.surfaceElevated,
                        title = { Text("Allow $readable?", color = palette.textPrimary) },
                        text = {
                            Text(
                                "\"${prompt.origin}\" is requesting access to $readable for this isolated window only.",
                                color = palette.textSecondary
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.dismissPermissionPrompt()
                                    val androidPerms = buildList {
                                        if (prompt.isGeolocation) {
                                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        } else {
                                            prompt.resources.forEach { res ->
                                                if (res.contains("AUDIO", ignoreCase = true)) {
                                                    add(Manifest.permission.RECORD_AUDIO)
                                                }
                                                if (res.contains("VIDEO", ignoreCase = true)) {
                                                    add(Manifest.permission.CAMERA)
                                                }
                                            }
                                        }
                                    }
                                    if (androidPerms.isEmpty()) {
                                        prompt.onGrant()
                                    } else {
                                        pendingGrantAction = prompt.onGrant
                                        runtimePermissionLauncher.launch(androidPerms.toTypedArray())
                                    }
                                }
                            ) { Text("Allow") }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    prompt.onDeny()
                                    viewModel.dismissPermissionPrompt()
                                }
                            ) { Text("Deny") }
                        }
                    )
                }

                // Same-profile OAuth / target="_blank" popup dialog
                popupRequest?.let { req ->
                    PopupWebViewDialog(
                        request = req,
                        profileManager = viewModel.profileManager,
                        darkModePreferred = darkPreferred,
                        allowThirdPartyCookies = state.preferences.thirdPartyCookiesPerProfile,
                        safeBrowsingEnabled = state.preferences.safeBrowsingEnabled,
                        onDismiss = { viewModel.dismissPopupRequest() }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onHostPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResume()
    }

    private fun extractUris(data: Intent?): Array<Uri>? {
        if (data == null) return null
        val clip = data.clipData
        if (clip != null && clip.itemCount > 0) {
            return Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
        }
        return data.data?.let { arrayOf(it) }
    }
}

@Composable
private fun PrismBottomDock(
    current: AppDestination,
    windowCount: Int,
    onNavigate: (AppDestination) -> Unit
) {
    val palette = PrismTheme.palette
    Surface(
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DockItem(
                label = "Workspace",
                icon = Icons.Rounded.SpaceDashboard,
                selected = current == AppDestination.WORKSPACE,
                badge = null,
                onClick = { onNavigate(AppDestination.WORKSPACE) },
                modifier = Modifier.weight(1f)
            )
            DockItem(
                label = "Windows",
                icon = Icons.Rounded.Layers,
                selected = current == AppDestination.MANAGER,
                badge = if (windowCount > 0) windowCount.toString() else null,
                onClick = { onNavigate(AppDestination.MANAGER) },
                modifier = Modifier.weight(1f)
            )
            DockItem(
                label = "Apps",
                icon = Icons.Rounded.Apps,
                selected = current == AppDestination.DIRECTORY,
                badge = null,
                onClick = { onNavigate(AppDestination.DIRECTORY) },
                modifier = Modifier.weight(1f)
            )
            DockItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = current == AppDestination.SETTINGS,
                badge = null,
                onClick = { onNavigate(AppDestination.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val tint = if (selected) palette.accent else palette.textTertiary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(start = 12.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (selected) palette.accent else palette.borderStrong)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

