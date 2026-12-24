package com.universalworkspace.app.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.FreeformWindowBounds
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.WindowRuntimeInfo
import com.universalworkspace.app.data.WindowRuntimeStatus
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.components.StatusDot
import com.universalworkspace.app.ui.theme.PrismTheme
import kotlin.math.roundToInt

/**
 * Full-freedom desktop-style floating window canvas:
 * - Drag ANY window anywhere smoothly by its header bar.
 * - Resize ANY window from its bottom-right corner grip handle.
 * - Tap ANY window to bring it to the front (true z-order).
 * - Minimize to a floating dock tray at the bottom, or snap Top/Bottom/Left/Right.
 * - Every open window remains genuinely live and interactive.
 */
@Composable
fun FreeformWorkspaceView(
    windows: List<WorkspaceWindow>,
    boundsMap: Map<String, FreeformWindowBounds>,
    activeWindowId: String?,
    runtimeMap: Map<String, WindowRuntimeInfo>,
    darkModePreferred: Boolean,
    viewModel: WorkspaceViewModel,
    onOpenExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    val density = LocalDensity.current

    val resolvedBounds = windows.mapIndexed { index, win ->
        win to (boundsMap[win.id] ?: FreeformWindowBounds.cascadedForIndex(index))
    }
    val visibleFloating = resolvedBounds
        .filter { !it.second.isMinimized }
        .sortedBy { it.second.zIndex }
    val minimized = resolvedBounds.filter { it.second.isMinimized }

    Column(modifier = modifier.fillMaxSize()) {
        // Quick Freeform instrument strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.AutoAwesomeMosaic,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "FREEFORM · DRAG HEADER / RESIZE CORNER",
                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                    .clickable { viewModel.arrangeFreeformCascade() },
                color = palette.surfaceCard,
                border = BorderStroke(0.75.dp, palette.borderStrong),
                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro)
            ) {
                Text(
                    "CASCADE",
                    style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                    .clickable { viewModel.arrangeFreeformTiled() },
                color = palette.accent,
                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro)
            ) {
                Text(
                    "TILE",
                    style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                    color = palette.onAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

        // Main Freeform Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.background)
        ) {
            val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            visibleFloating.forEach { (win, bounds) ->
                val isFocused = win.id == activeWindowId
                val runtime = runtimeMap[win.id] ?: WindowRuntimeInfo()
                val xPx = (bounds.x * canvasW).roundToInt()
                val yPx = (bounds.y * canvasH).roundToInt()
                val wDp = with(density) { (bounds.width * canvasW).toDp() }
                val hDp = with(density) { (bounds.height * canvasH).toDp() }
                var menuExpanded by remember { mutableStateOf(false) }

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = wDp, height = hDp)
                        .zIndex(bounds.zIndex.toFloat() + if (isFocused) 1000f else 0f)
                        .shadow(if (isFocused) 10.dp else 2.dp, RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.window))
                        .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.window)),
                    shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.window),
                    color = palette.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isFocused) palette.accent else palette.borderStrong
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (isFocused) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(palette.accent)
                                )
                            }
                            // Draggable title bar — grab anywhere here to move freely!
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .background(
                                        if (isFocused) palette.surfaceElevated else palette.surface
                                    )
                                    .pointerInput(win.id, canvasW, canvasH) {
                                        detectDragGestures(
                                            onDragStart = { viewModel.bringFreeformToFront(win.id) },
                                            onDragEnd = { viewModel.persistFreeformBounds() },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                viewModel.moveFreeformWindow(
                                                    windowId = win.id,
                                                    dx = drag.x / canvasW,
                                                    dy = drag.y / canvasH
                                                )
                                            }
                                        )
                                    }
                                    .clickable { viewModel.bringFreeformToFront(win.id) }
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.DragIndicator,
                                    contentDescription = "Drag to move window",
                                    tint = if (isFocused) palette.accent else palette.textTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                PlatformBadge(
                                    monogram = PlatformCatalog.monogramForName(win.title),
                                    accentColorHex = win.accentColorHex,
                                    size = 22.dp,
                                    cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.micro,
                                    platformId = win.platformId,
                                    isActive = isFocused
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = win.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusDot(
                                    status = if (runtime.lastError != null) WindowRuntimeStatus.ERROR else WindowRuntimeStatus.VISIBLE,
                                    size = 5.dp
                                )
                                IconButton(
                                    onClick = { viewModel.reloadWindow(win.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, "Reload", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.toggleMinimizeFreeform(win.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.Minimize, "Minimize", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.toggleMaximizePane(win.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.OpenInFull, "Maximize", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Rounded.MoreVert, "Snap options", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Snap Top Half") },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.snapFreeformWindow(win.id, FreeformWindowBounds(0.01f, 0.01f, 0.98f, 0.48f, bounds.zIndex))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Snap Bottom Half") },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.snapFreeformWindow(win.id, FreeformWindowBounds(0.01f, 0.51f, 0.98f, 0.48f, bounds.zIndex))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Snap Left Half") },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.snapFreeformWindow(win.id, FreeformWindowBounds(0.01f, 0.01f, 0.48f, 0.98f, bounds.zIndex))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Snap Right Half") },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.snapFreeformWindow(win.id, FreeformWindowBounds(0.51f, 0.01f, 0.48f, 0.98f, bounds.zIndex))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Open in System Browser") },
                                            onClick = {
                                                menuExpanded = false
                                                onOpenExternal(win.currentUrl.ifBlank { win.initialUrl })
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Clear This Window's Data", color = palette.danger) },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.clearSingleWindowData(win)
                                            }
                                        )
                                    }
                                }
                            }

                            if (runtime.isLoading && runtime.progress in 1..99) {
                                LinearProgressIndicator(
                                    progress = { runtime.progress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(1.5.dp),
                                    color = palette.accent,
                                    trackColor = palette.surface
                                )
                            }

                            // Live interactive WebView
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                AndroidView(
                                    modifier = Modifier.fillMaxSize(),
                                    factory = { ctx ->
                                        FrameLayout(ctx).apply {
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                            val wv = viewModel.obtainWebView(win, darkModePreferred)
                                            (wv.parent as? ViewGroup)?.removeView(wv)
                                            addView(
                                                wv,
                                                FrameLayout.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                            )
                                            wv.setOnTouchListener { _, _ ->
                                                viewModel.bringFreeformToFront(win.id)
                                                false
                                            }
                                        }
                                    },
                                    update = { container ->
                                        val wv = viewModel.obtainWebView(win, darkModePreferred)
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
                                            viewModel.bringFreeformToFront(win.id)
                                            false
                                        }
                                    }
                                )
                            }
                        }

                        // Glowing bottom-right resize grip handle!
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .pointerInput(win.id, canvasW, canvasH) {
                                    detectDragGestures(
                                        onDragStart = { viewModel.bringFreeformToFront(win.id) },
                                        onDragEnd = { viewModel.persistFreeformBounds() },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            viewModel.resizeFreeformWindow(
                                                windowId = win.id,
                                                dw = drag.x / canvasW,
                                                dh = drag.y / canvasH
                                            )
                                        }
                                    )
                                },
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(3.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val gripColor = if (isFocused) palette.accent else palette.textTertiary
                                drawLine(gripColor, Offset(w * 0.25f, h), Offset(w, h * 0.25f), 2.5f, StrokeCap.Square)
                                drawLine(gripColor, Offset(w * 0.58f, h), Offset(w, h * 0.58f), 2.5f, StrokeCap.Square)
                            }
                        }
                    }
                }
            }
        }

        // Minimized floating windows dock tray
        if (minimized.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(minimized, key = { it.first.id }) { (win, _) ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                            .clickable { viewModel.toggleMinimizeFreeform(win.id) },
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.borderStrong),
                        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlatformBadge(
                                monogram = PlatformCatalog.monogramForName(win.title),
                                accentColorHex = win.accentColorHex,
                                size = 18.dp,
                                cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.micro,
                                platformId = win.platformId
                            )
                            Text(
                                win.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
