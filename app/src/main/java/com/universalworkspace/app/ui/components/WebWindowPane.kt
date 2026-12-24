package com.universalworkspace.app.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WindowRuntimeInfo
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.theme.PrismTheme

/**
 * Renders a live, genuinely interactive WebView pane backed by the shared [WebViewPool].
 * Reparents the live WebView smoothly without reloading when switching between single-window
 * pager, 2/3/4-pane split-screen, and maximized mode.
 */
@Composable
fun WebWindowPane(
    window: WorkspaceWindow,
    allWindows: List<WorkspaceWindow>,
    runtime: WindowRuntimeInfo,
    isSplitPane: Boolean,
    isFocused: Boolean,
    isMaximized: Boolean,
    isMultiProfileSupported: Boolean,
    showCompactHeader: Boolean,
    darkModePreferred: Boolean,
    obtainWebView: (WorkspaceWindow, Boolean) -> android.webkit.WebView,
    onFocus: () -> Unit,
    onReload: () -> Unit,
    onGoBack: () -> Unit,
    onGoHome: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSwapWindow: (WorkspaceWindow) -> Unit,
    onToggleUserAgent: () -> Unit,
    onClearSingleWindowData: () -> Unit,
    onRecoverCrash: () -> Unit,
    onOpenInExternalBrowser: (String) -> Unit,
    onDuplicateIsolated: () -> Unit,
    onOpenAccountSelector: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val accent = Color(window.accentColorHex)
    var swapMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val borderColor = when {
        isSplitPane && isFocused -> palette.accent.copy(alpha = 0.85f)
        isSplitPane -> palette.borderStrong
        else -> Color.Transparent
    }
    val shape = if (isSplitPane) RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel) else RoundedCornerShape(0.dp)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(enabled = isSplitPane && !isFocused) { onFocus() },
        color = palette.background,
        shape = shape,
        border = if (isSplitPane) BorderStroke(1.dp, borderColor) else null
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSplitPane || showCompactHeader) {
                if (isSplitPane && isFocused) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(palette.accent)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(if (isFocused && isSplitPane) palette.surfaceElevated else palette.surface)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusDot(
                        status = if (runtime.lastError != null) WindowRuntimeStatus.ERROR else WindowRuntimeStatus.VISIBLE,
                        size = 5.dp
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = window.displayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (window.isMultiAccountWindow && onOpenAccountSelector != null) {
                        val isFixedOrLocked = window.isLocked ||
                            window.accountAssignmentMode == com.universalworkspace.app.data.AccountAssignmentMode.FIXED
                        Surface(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                                .clickable { onOpenAccountSelector() },
                            color = if (isFixedOrLocked) palette.surfaceCard else palette.accentSoft,
                            border = BorderStroke(
                                0.75.dp,
                                if (isFixedOrLocked) palette.borderStrong else palette.accent.copy(alpha = 0.65f)
                            ),
                            shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro)
                        ) {
                            Text(
                                text = when {
                                    window.isLocked -> "LOCK"
                                    else -> window.accountAssignmentMode.shortLabel
                                },
                                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                fontWeight = FontWeight.Bold,
                                color = if (isFixedOrLocked) palette.textSecondary else palette.accent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isMultiProfileSupported) {
                        IsolationPill(
                            profileTag = window.shortProfileTag,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    if (runtime.canGoBack) {
                        IconButton(onClick = onGoBack, modifier = Modifier.size(26.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    IconButton(onClick = onReload, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Reload",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isSplitPane && allWindows.size > 1) {
                        Box {
                            IconButton(
                                onClick = { swapMenuExpanded = true },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "Swap window in pane",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = swapMenuExpanded,
                                onDismissRequest = { swapMenuExpanded = false }
                            ) {
                                allWindows.filter { it.id != window.id }.forEach { candidate ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = candidate.displayLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            swapMenuExpanded = false
                                            onSwapWindow(candidate)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (isSplitPane || isMaximized) {
                        IconButton(onClick = onToggleMaximize, modifier = Modifier.size(26.dp)) {
                            Icon(
                                imageVector = if (isMaximized) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = if (isMaximized) "Restore split" else "Maximize pane",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Pane actions",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        if (window.userAgentMode == UserAgentMode.DESKTOP) Icons.Rounded.Smartphone else Icons.Rounded.DesktopWindows,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(if (window.userAgentMode == UserAgentMode.DESKTOP) "Switch to Mobile Layout" else "Switch to Desktop Layout")
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onToggleUserAgent()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(18.dp)) },
                                text = { Text("Open in System Browser") },
                                onClick = {
                                    moreMenuExpanded = false
                                    onOpenInExternalBrowser(window.currentUrl.ifBlank { window.initialUrl })
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Return to App Home") },
                                onClick = {
                                    moreMenuExpanded = false
                                    onGoHome()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate as Isolated Account") },
                                onClick = {
                                    moreMenuExpanded = false
                                    onDuplicateIsolated()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Clear This Window's Data", color = palette.danger)
                                },
                                onClick = {
                                    moreMenuExpanded = false
                                    onClearSingleWindowData()
                                }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = runtime.isLoading && runtime.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { runtime.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp),
                    color = palette.accent,
                    trackColor = palette.surface
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Live pooled WebView container — safely detaches/reattaches without destroying DOM.
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val wv = obtainWebView(window, darkModePreferred)
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            addView(
                                wv,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            wv.setOnTouchListener { _, _ ->
                                onFocus()
                                false
                            }
                        }
                    },
                    update = { container ->
                        val wv = obtainWebView(window, darkModePreferred)
                        if (container.getChildAt(0) !== wv) {
                            container.removeAllViews()
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            container.addView(
                                wv,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        wv.setOnTouchListener { _, _ ->
                            onFocus()
                            false
                        }
                    }
                )

                // Graceful recovery overlay for network errors, SSL blocks, auth restrictions, or renderer crash
                if (runtime.lastError != null || runtime.isRendererCrashed) {
                    WindowErrorOverlay(
                        window = window,
                        runtime = runtime,
                        onRetry = {
                            if (runtime.isRendererCrashed) onRecoverCrash() else onReload()
                        },
                        onOpenInExternalBrowser = {
                            onOpenInExternalBrowser(window.currentUrl.ifBlank { window.initialUrl })
                        },
                        onClearData = onClearSingleWindowData
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowErrorOverlay(
    window: WorkspaceWindow,
    runtime: WindowRuntimeInfo,
    onRetry: () -> Unit,
    onOpenInExternalBrowser: () -> Unit,
    onClearData: () -> Unit
) {
    val palette = PrismTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.96f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.surfaceCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = if (runtime.isAuthRestrictionLikely) palette.warning else palette.danger,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = when {
                        runtime.isRendererCrashed -> "Window Renderer Recovered"
                        runtime.isAuthRestrictionLikely -> "Embedded Sign-In Restricted"
                        else -> "Connection Issue"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = when {
                        runtime.isAuthRestrictionLikely ->
                            "This provider restricts embedded WebView login (for example, OAuth disallowed_useragent). Prism never bypasses provider security policies. Use email login if available, or open securely in your system browser."
                        else -> runtime.lastError ?: "Unable to load ${window.safeHost}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text(if (runtime.isRendererCrashed) "Restore Window" else "Retry")
                    }
                    OutlinedButton(onClick = onOpenInExternalBrowser) {
                        Text("Open Browser")
                    }
                }
                TextButton(onClick = onClearData) {
                    Text(
                        text = "Clear Only This Window's Data",
                        color = palette.danger,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
