package com.universalworkspace.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.universalworkspace.app.AppDestination
import com.universalworkspace.app.WorkspaceUiState
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.UrlUtils
import com.universalworkspace.app.ui.components.AddCustomAppDialog
import com.universalworkspace.app.ui.components.CreateMultiAccountWindowDialog
import com.universalworkspace.app.ui.components.CreateWindowDialog
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.theme.PrismTheme

@Composable
fun DirectoryScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var pendingCreatePlatform by remember { mutableStateOf<PlatformSpec?>(null) }
    var pendingMultiAccountPlatform by remember { mutableStateOf<PlatformSpec?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    val filtered = remember(state.allPlatforms, query, selectedCategory) {
        val q = query.trim()
        state.allPlatforms.filter { p ->
            val catOk = selectedCategory == null || p.category == selectedCategory
            val qOk = q.isEmpty() ||
                p.name.contains(q, ignoreCase = true) ||
                p.url.contains(q, ignoreCase = true) ||
                p.description.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PRISM / INDEX",
                        style = com.universalworkspace.app.ui.theme.PrismType.sectionKicker,
                        color = palette.accent
                    )
                    Text(
                        text = "${state.allPlatforms.size} APPLICATIONS · NORMAL & MULTI-ACCOUNT",
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        color = palette.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                            .clickable { viewModel.navigateTo(AppDestination.MULTI_ACCOUNTS) },
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.borderStrong),
                        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                    ) {
                        Text(
                            "ACCOUNTS",
                            style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control))
                            .clickable { showAddCustomDialog = true },
                        color = palette.accent,
                        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                            Text(
                                "CUSTOM",
                                style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                fontWeight = FontWeight.Bold,
                                color = palette.onAccent
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search AI apps, productivity tools, or URLs…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (${state.allPlatforms.size})") }
                )
            }
            AppCategory.entries.forEach { category ->
                item {
                    val count = state.allPlatforms.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = if (selectedCategory == category) null else category },
                        label = { Text("${category.label} ($count)") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { platform ->
                val openCount = state.windows.count { it.platformId == platform.id }
                val accountCount = state.accounts.count { it.platformId == platform.id }
                PlatformCard(
                    platform = platform,
                    openCount = openCount,
                    savedAccountCount = accountCount,
                    onAddWindow = { pendingCreatePlatform = platform },
                    onAddMultiAccountWindow = { pendingMultiAccountPlatform = platform },
                    onDeleteCustom = if (platform.isCustom) {
                        { viewModel.deleteCustomPlatform(platform.id) }
                    } else null
                )
            }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAddCustomDialog = true },
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlatformBadge("+", 0xFFFF5C28, size = 40.dp, cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.control)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add Any Web Application", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                "Enter any HTTPS URL to save it to your index with isolated account sessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    pendingCreatePlatform?.let { platform ->
        val existingCount = state.windows.count { it.platformId == platform.id }
        CreateWindowDialog(
            platform = platform,
            suggestedAccountNumber = existingCount + 1,
            onCreate = { label, title, uaMode ->
                viewModel.createWindow(platform, label, title, platform.accentColorHex, uaMode)
            },
            onDismiss = { pendingCreatePlatform = null }
        )
    }

    pendingMultiAccountPlatform?.let { platform ->
        CreateMultiAccountWindowDialog(
            platform = platform,
            existingAccounts = state.accounts.filter { it.platformId == platform.id },
            onCreate = { selected, newName, mode, title, uaMode ->
                viewModel.createMultiAccountWindow(
                    platform = platform,
                    existingAccount = selected,
                    newAccountName = newName,
                    assignmentMode = mode,
                    customTitle = title,
                    userAgentMode = uaMode
                )
            },
            onDismiss = { pendingMultiAccountPlatform = null }
        )
    }

    if (showAddCustomDialog) {
        AddCustomAppDialog(
            onSave = { name, url, cat, color, launchNow ->
                viewModel.saveCustomPlatform(name, url, cat, color, launchNow)
            },
            onDismiss = { showAddCustomDialog = false }
        )
    }
}

@Composable
private fun PlatformCard(
    platform: PlatformSpec,
    openCount: Int,
    savedAccountCount: Int,
    onAddWindow: () -> Unit,
    onAddMultiAccountWindow: () -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    val palette = PrismTheme.palette

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel))
            .clickable { onAddWindow() },
        color = palette.surface,
        shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.panel),
        border = BorderStroke(1.dp, if (openCount > 0) palette.borderStrong else palette.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlatformBadge(
                    monogram = platform.monogram,
                    accentColorHex = platform.accentColorHex,
                    size = 42.dp,
                    cornerRadius = com.universalworkspace.app.ui.theme.PrismRadius.control,
                    platformId = platform.id,
                    isActive = openCount > 0
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = platform.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (openCount > 0) {
                            Surface(
                                color = palette.accentSoft,
                                shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro),
                                border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${openCount.toString().padStart(2, '0')} LIVE",
                                    color = palette.accent,
                                    style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = UrlUtils.extractSafeHost(platform.url).uppercase() +
                            if (savedAccountCount > 0) " · $savedAccountCount ACCT" else "",
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        color = palette.textTertiary
                    )
                }
                if (onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Remove custom app", tint = palette.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
                Button(
                    onClick = onAddWindow,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.surfaceCard,
                        contentColor = palette.textPrimary
                    ),
                    border = BorderStroke(1.dp, palette.borderStrong),
                    shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.control)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(14.dp), tint = palette.accent)
                    Spacer(Modifier.width(3.dp))
                    Text("ADD", style = com.universalworkspace.app.ui.theme.PrismType.monoMicro, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = platform.description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = platform.compatibilityNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro))
                        .clickable { onAddMultiAccountWindow() },
                    color = palette.surfaceElevated,
                    border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(com.universalworkspace.app.ui.theme.PrismRadius.micro)
                ) {
                    Text(
                        text = "+ MULTI-ACCT",
                        style = com.universalworkspace.app.ui.theme.PrismType.monoMicro,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
