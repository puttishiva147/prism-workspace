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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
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
import com.universalworkspace.app.shortcuts.LauncherShortcutHelper
import com.universalworkspace.app.ui.components.PopupWebViewDialog
import com.universalworkspace.app.ui.screens.DirectoryScreen
import com.universalworkspace.app.ui.screens.DownloadsScreen
import com.universalworkspace.app.ui.screens.HomeShortcutsScreen
import com.universalworkspace.app.ui.screens.MultiAccountsScreen
import com.universalworkspace.app.ui.screens.SettingsScreen
import com.universalworkspace.app.ui.screens.WindowManagerScreen
import com.universalworkspace.app.ui.screens.WorkspaceScreen
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismWorkspaceTheme

class MainActivity : ComponentActivity() {
    private val viewModel: WorkspaceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingShortcutIntent(intent)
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
                var pendingDenyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                val runtimePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    val allGranted = results.isNotEmpty() && results.values.all { it }
                    val grantAction = pendingGrantAction
                    val denyAction = pendingDenyAction
                    pendingGrantAction = null
                    pendingDenyAction = null
                    if (allGranted) {
                        grantAction?.invoke()
                    } else {
                        denyAction?.invoke()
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

                // Smart Back navigation: sub-screen → Home → exit maximize → WebView history → Home
                BackHandler(
                    enabled = state.destination != AppDestination.HOME ||
                        state.maximizedPaneWindowId != null ||
                        (state.destination == AppDestination.WORKSPACE &&
                            state.activeWindow?.let { state.runtimeMap[it.id]?.canGoBack == true } == true)
                ) {
                    when {
                        state.destination == AppDestination.DOWNLOADS -> viewModel.navigateTo(AppDestination.SETTINGS)
                        state.destination == AppDestination.WORKSPACE && state.maximizedPaneWindowId != null -> {
                            state.activeWindow?.let { viewModel.toggleMaximizePane(it.id) }
                        }
                        state.destination == AppDestination.WORKSPACE -> {
                            val active = state.activeWindow
                            if (active != null && viewModel.goBack(active.id)) {
                                // Handled inside WebView history
                            } else {
                                viewModel.navigateTo(AppDestination.HOME)
                            }
                        }
                        else -> viewModel.navigateTo(AppDestination.HOME)
                    }
                }

                val showNavChrome = state.destination != AppDestination.DOWNLOADS &&
                    !(state.destination == AppDestination.WORKSPACE && state.headerCollapsed)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background)
                        .safeDrawingPadding()
                ) {
                    val isWideLayout = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = palette.background,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (showNavChrome && !isWideLayout) {
                                PrismCommandBar(
                                    current = state.destination,
                                    savedCount = state.savedHomeWindows.size,
                                    onNavigate = { viewModel.navigateTo(it) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (showNavChrome && isWideLayout) {
                                PrismVerticalRail(
                                    current = state.destination,
                                    savedCount = state.savedHomeWindows.size,
                                    onNavigate = { viewModel.navigateTo(it) }
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Crossfade(targetState = state.destination, label = "prism_nav") { dest ->
                                    when (dest) {
                                        AppDestination.HOME -> HomeShortcutsScreen(
                                            state = state,
                                            viewModel = viewModel
                                        )
                                        AppDestination.WORKSPACE -> WorkspaceScreen(
                                            state = state,
                                            viewModel = viewModel,
                                            darkModePreferred = darkPreferred
                                        )
                                        AppDestination.MANAGER -> WindowManagerScreen(
                                            state = state,
                                            viewModel = viewModel
                                        )
                                        AppDestination.MULTI_ACCOUNTS -> MultiAccountsScreen(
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
                                        pendingDenyAction = prompt.onDeny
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShortcutIntent(intent)
    }

    private fun handleIncomingShortcutIntent(intent: Intent?) {
        if (intent?.action == LauncherShortcutHelper.ACTION_OPEN_WINDOW) {
            val windowId = intent.getStringExtra(LauncherShortcutHelper.EXTRA_WINDOW_ID)
            viewModel.handleShortcutLaunch(windowId)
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
private fun PrismCommandBar(
    current: AppDestination,
    savedCount: Int,
    onNavigate: (AppDestination) -> Unit
) {
    val palette = PrismTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommandTab(
                label = "HOME",
                code = "01",
                icon = Icons.Rounded.GridView,
                selected = current == AppDestination.HOME || current == AppDestination.MANAGER,
                badge = if (savedCount > 0) savedCount.toString().padStart(2, '0') else null,
                onClick = { onNavigate(AppDestination.HOME) },
                modifier = Modifier.weight(1f)
            )
            CommandTab(
                label = "STAGE",
                code = "02",
                icon = Icons.Rounded.SpaceDashboard,
                selected = current == AppDestination.WORKSPACE,
                badge = null,
                onClick = { onNavigate(AppDestination.WORKSPACE) },
                modifier = Modifier.weight(1f)
            )
            CommandTab(
                label = "INDEX",
                code = "03",
                icon = Icons.Rounded.Apps,
                selected = current == AppDestination.DIRECTORY,
                badge = null,
                onClick = { onNavigate(AppDestination.DIRECTORY) },
                modifier = Modifier.weight(1f)
            )
            CommandTab(
                label = "SYSTEM",
                code = "04",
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
private fun PrismVerticalRail(
    current: AppDestination,
    savedCount: Int,
    onNavigate: (AppDestination) -> Unit
) {
    val palette = PrismTheme.palette
    Row(modifier = Modifier.fillMaxHeight().background(palette.surface)) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(68.dp)
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.universalworkspace.app.ui.components.PrismLogoMark(
                size = 34.dp,
                modifier = Modifier.clickable { onNavigate(AppDestination.HOME) }
            )
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(width = 28.dp, height = 1.dp)
                    .background(palette.borderStrong)
            )
            RailTab(
                label = "HOME",
                icon = Icons.Rounded.GridView,
                selected = current == AppDestination.HOME || current == AppDestination.MANAGER,
                badge = if (savedCount > 0) savedCount.toString().padStart(2, '0') else null,
                onClick = { onNavigate(AppDestination.HOME) }
            )
            RailTab(
                label = "STAGE",
                icon = Icons.Rounded.SpaceDashboard,
                selected = current == AppDestination.WORKSPACE,
                badge = null,
                onClick = { onNavigate(AppDestination.WORKSPACE) }
            )
            RailTab(
                label = "INDEX",
                icon = Icons.Rounded.Apps,
                selected = current == AppDestination.DIRECTORY,
                badge = null,
                onClick = { onNavigate(AppDestination.DIRECTORY) }
            )
            Box(modifier = Modifier.weight(1f))
            RailTab(
                label = "SYS",
                icon = Icons.Rounded.Settings,
                selected = current == AppDestination.SETTINGS,
                badge = null,
                onClick = { onNavigate(AppDestination.SETTINGS) }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(palette.border)
        )
    }
}

@Composable
private fun CommandTab(
    label: String,
    code: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val contentTint = if (selected) palette.textPrimary else palette.textTertiary
    Box(
        modifier = modifier
            .height(54.dp)
            .clickable(onClick = onClick)
    ) {
        // Razor-sharp Signal Vermilion top datum bar for active state (no puffy pill blob!)
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 28.dp, height = 2.dp)
                    .background(palette.accent)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) palette.accent else contentTint,
                    modifier = Modifier.size(17.dp)
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        color = if (selected) palette.accent else palette.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = label,
                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                color = contentTint,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun RailTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit
) {
    val palette = PrismTheme.palette
    Row(
        modifier = Modifier
            .size(width = 60.dp, height = 50.dp)
            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
            .background(if (selected) palette.surfaceElevated else Color.Transparent)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 2.dp, height = 22.dp)
                .background(if (selected) palette.accent else Color.Transparent)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.accent else palette.textTertiary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = badge ?: label,
                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                color = if (selected) palette.textPrimary else palette.textTertiary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}


