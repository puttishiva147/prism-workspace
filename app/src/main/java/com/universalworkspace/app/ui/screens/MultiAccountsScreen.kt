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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.universalworkspace.app.AppDestination
import com.universalworkspace.app.WorkspaceUiState
import com.universalworkspace.app.WorkspaceViewModel
import com.universalworkspace.app.data.AccountAssignmentMode
import com.universalworkspace.app.data.AppCategory
import com.universalworkspace.app.data.PlatformAccount
import com.universalworkspace.app.data.PlatformCatalog
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.ui.components.CreateAccountDialog
import com.universalworkspace.app.ui.components.CreateMultiAccountWindowDialog
import com.universalworkspace.app.ui.components.PlatformBadge
import com.universalworkspace.app.ui.components.RenameAccountDialog
import com.universalworkspace.app.ui.theme.PrismRadius
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismType

/**
 * Separate, optional Multi-Account Registry & Workspace Hub ("Anodized Instrument" edition).
 *
 * Lets users maintain unlimited independent accounts per AI platform (e.g., 3× ChatGPT,
 * 2× Claude, Gemini, Perplexity, custom apps), launch Fixed or Flexible Multi-Account
 * Windows, and manage/wipe individual account sessions — while keeping existing Normal
 * Windows completely separate and untouched.
 */
@Composable
fun MultiAccountsScreen(
    state: WorkspaceUiState,
    viewModel: WorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    var createAccountPlatform by remember { mutableStateOf<PlatformSpec?>(null) }
    var launchWindowPlatform by remember { mutableStateOf<PlatformSpec?>(null) }
    var renamingAccount by remember { mutableStateOf<PlatformAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<PlatformAccount?>(null) }
    var clearingAccount by remember { mutableStateOf<PlatformAccount?>(null) }

    val grouped = remember(state.accounts) {
        state.accounts.groupBy { it.platformId }
    }
    val signedInCount = remember(state.accounts) { state.accounts.count { it.hasSession } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Header
        Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppDestination.HOME) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PRISM / MULTI-ACCOUNTS",
                        style = PrismType.sectionKicker,
                        color = palette.accent
                    )
                    Text(
                        text = "${state.accounts.size.toString().padStart(2, '0')} ACCOUNTS · $signedInCount SIGNED IN",
                        style = PrismType.monoMicro,
                        color = palette.textSecondary
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Separation guarantee banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.surface,
                    shape = RoundedCornerShape(PrismRadius.control),
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = palette.success, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Optional Multi-Account Workspace. Existing Normal Windows are completely separate and remain unchanged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Quick add account row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ADD ACCOUNT OR MULTI-ACCOUNT WINDOW",
                        style = PrismType.sectionKicker,
                        color = palette.textTertiary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.allPlatforms.filter { it.category == AppCategory.AI || it.isCustom }, key = { it.id }) { platform ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(PrismRadius.control))
                                    .clickable { launchWindowPlatform = platform },
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border),
                                shape = RoundedCornerShape(PrismRadius.control)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    PlatformBadge(
                                        monogram = platform.monogram,
                                        accentColorHex = platform.accentColorHex,
                                        size = 22.dp,
                                        cornerRadius = PrismRadius.micro,
                                        platformId = platform.id
                                    )
                                    Text(
                                        text = platform.name.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary
                                    )
                                    Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.surface,
                        shape = RoundedCornerShape(PrismRadius.panel),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No saved multi-accounts yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Tap any platform above to create an isolated account (e.g., ChatGPT – Account 1, Claude – Account 2) and launch a Fixed or Flexible Multi-Account Window.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                grouped.entries.forEach { (platformId, accounts) ->
                    val platform = PlatformCatalog.findById(platformId, state.customPlatforms)
                    item(key = "grp_$platformId") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.surface,
                            shape = RoundedCornerShape(PrismRadius.panel),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PlatformBadge(
                                        monogram = platform?.monogram ?: PlatformCatalog.monogramForName(platformId),
                                        accentColorHex = platform?.accentColorHex ?: 0xFFFF5C28,
                                        size = 32.dp,
                                        cornerRadius = PrismRadius.control,
                                        platformId = platformId
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = platform?.name ?: platformId,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${accounts.size} ACCOUNT(S) · UNLIMITED SUPPORTED",
                                            style = PrismType.monoMicro,
                                            color = palette.textTertiary
                                        )
                                    }
                                    if (platform != null) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(PrismRadius.micro))
                                                .clickable { createAccountPlatform = platform },
                                            color = palette.surfaceCard,
                                            border = BorderStroke(1.dp, palette.borderStrong),
                                            shape = RoundedCornerShape(PrismRadius.micro)
                                        ) {
                                            Text(
                                                text = "+ ACCOUNT",
                                                style = PrismType.monoMicro,
                                                color = palette.accent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = palette.border)

                                accounts.forEach { acct ->
                                    val linkedCount = state.windows.count {
                                        it.isMultiAccountWindow && it.assignedAccountId == acct.id
                                    }
                                    AccountRow(
                                        account = acct,
                                        linkedWindowCount = linkedCount,
                                        onOpenFixed = {
                                            if (platform != null) {
                                                viewModel.createMultiAccountWindow(
                                                    platform = platform,
                                                    existingAccount = acct,
                                                    newAccountName = null,
                                                    assignmentMode = AccountAssignmentMode.FIXED
                                                )
                                            }
                                        },
                                        onOpenFlexible = {
                                            if (platform != null) {
                                                viewModel.createMultiAccountWindow(
                                                    platform = platform,
                                                    existingAccount = acct,
                                                    newAccountName = null,
                                                    assignmentMode = AccountAssignmentMode.FLEXIBLE
                                                )
                                            }
                                        },
                                        onRename = { renamingAccount = acct },
                                        onClearData = { clearingAccount = acct },
                                        onDelete = { deletingAccount = acct }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    createAccountPlatform?.let { platform ->
        val count = state.accounts.count { it.platformId == platform.id }
        CreateAccountDialog(
            platform = platform,
            suggestedNumber = count + 1,
            onCreate = { name -> viewModel.createPlatformAccount(platform.id, name) },
            onDismiss = { createAccountPlatform = null }
        )
    }

    launchWindowPlatform?.let { platform ->
        CreateMultiAccountWindowDialog(
            platform = platform,
            existingAccounts = state.accounts.filter { it.platformId == platform.id },
            onCreate = { selected, newName, mode, title, ua ->
                viewModel.createMultiAccountWindow(
                    platform = platform,
                    existingAccount = selected,
                    newAccountName = newName,
                    assignmentMode = mode,
                    customTitle = title,
                    userAgentMode = ua
                )
            },
            onDismiss = { launchWindowPlatform = null }
        )
    }

    renamingAccount?.let { acct ->
        RenameAccountDialog(
            account = acct,
            onRename = { name -> viewModel.renamePlatformAccount(acct.id, name) },
            onDismiss = { renamingAccount = null }
        )
    }

    clearingAccount?.let { acct ->
        AlertDialog(
            onDismissRequest = { clearingAccount = null },
            containerColor = palette.surfaceElevated,
            title = { Text("Clear Account Session?", color = palette.textPrimary) },
            text = {
                Text(
                    "Clears cookies and site storage ONLY for \"${acct.accountName}\" (P·${acct.shortProfileTag}). All other accounts and Normal Windows remain logged in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearSingleAccountData(acct)
                        clearingAccount = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) { Text("Clear Account") }
            },
            dismissButton = { TextButton(onClick = { clearingAccount = null }) { Text("Cancel") } }
        )
    }

    deletingAccount?.let { acct ->
        AlertDialog(
            onDismissRequest = { deletingAccount = null },
            containerColor = palette.surfaceElevated,
            title = { Text("Delete Saved Account?", color = palette.danger) },
            text = {
                Text(
                    "Permanently removes \"${acct.accountName}\" and wipes its isolated Chromium profile. Normal Windows and all other accounts remain untouched.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePlatformAccount(acct)
                        deletingAccount = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) { Text("Delete Account") }
            },
            dismissButton = { TextButton(onClick = { deletingAccount = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AccountRow(
    account: PlatformAccount,
    linkedWindowCount: Int,
    onOpenFixed: () -> Unit,
    onOpenFlexible: () -> Unit,
    onRename: () -> Unit,
    onClearData: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PrismTheme.palette
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PrismRadius.control))
            .clickable { onOpenFlexible() },
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(PrismRadius.control),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(if (account.hasSession) palette.success else palette.textTertiary)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.accountName,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (account.hasSession) "SIGNED IN" else "READY"} · P·${account.shortProfileTag}" +
                        if (linkedWindowCount > 0) " · $linkedWindowCount WIN" else "",
                    style = PrismType.monoMicro,
                    color = if (account.hasSession) palette.success else palette.textTertiary
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreVert, "Account options", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(17.dp)) },
                        text = { Text("Open Flexible Window") },
                        onClick = { menuOpen = false; onOpenFlexible() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(17.dp)) },
                        text = { Text("Open Fixed Window") },
                        onClick = { menuOpen = false; onOpenFixed() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(17.dp)) },
                        text = { Text("Rename Account") },
                        onClick = { menuOpen = false; onRename() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, tint = palette.warning, modifier = Modifier.size(17.dp)) },
                        text = { Text("Clear Account Data", color = palette.warning) },
                        onClick = { menuOpen = false; onClearData() }
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = palette.danger, modifier = Modifier.size(17.dp)) },
                        text = { Text("Delete Account…", color = palette.danger) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}
