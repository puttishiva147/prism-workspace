package com.universalworkspace.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.universalworkspace.app.data.AccountAssignmentMode
import com.universalworkspace.app.data.PlatformAccount
import com.universalworkspace.app.data.PlatformSpec
import com.universalworkspace.app.data.UserAgentMode
import com.universalworkspace.app.data.WorkspaceWindow
import com.universalworkspace.app.ui.theme.PrismRadius
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismType

/**
 * Dialog for creating a separate, optional **Multi-Account Window** without affecting
 * any existing Normal Windows. Lets the user pick a previously saved account OR create
 * a new isolated account inline, and choose Fixed Mode vs Flexible Mode.
 */
@Composable
fun CreateMultiAccountWindowDialog(
    platform: PlatformSpec,
    existingAccounts: List<PlatformAccount>,
    onCreate: (
        selectedAccount: PlatformAccount?,
        newAccountName: String?,
        assignmentMode: AccountAssignmentMode,
        customTitle: String,
        userAgentMode: UserAgentMode
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var createNew by remember { mutableStateOf(existingAccounts.isEmpty()) }
    var selectedAccountId by remember { mutableStateOf(existingAccounts.firstOrNull()?.id) }
    var newAccountName by remember { mutableStateOf("Account ${existingAccounts.size + 1}") }
    var assignmentMode by remember { mutableStateOf(AccountAssignmentMode.FLEXIBLE) }
    var customTitle by remember { mutableStateOf(platform.name) }
    var selectedUa by remember { mutableStateOf(UserAgentMode.DEFAULT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "PRISM / MULTI-ACCOUNT WINDOW",
                    style = PrismType.sectionKicker,
                    color = palette.accent
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlatformBadge(
                        monogram = platform.monogram,
                        accentColorHex = platform.accentColorHex,
                        size = 34.dp,
                        cornerRadius = PrismRadius.control,
                        platformId = platform.id
                    )
                    Text(
                        text = platform.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "NORMAL WINDOWS STAY UNTOUCHED. THIS WINDOW BINDS TO AN ISOLATED ACCOUNT IN YOUR REGISTRY.",
                    style = PrismType.monoMicro,
                    color = palette.textTertiary
                )

                // Account Selection
                Text(
                    text = "SELECT ACCOUNT",
                    style = PrismType.sectionKicker,
                    color = palette.textSecondary
                )
                if (existingAccounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingAccounts.forEach { acct ->
                            val selected = !createNew && selectedAccountId == acct.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(PrismRadius.control))
                                    .clickable {
                                        createNew = false
                                        selectedAccountId = acct.id
                                    },
                                color = if (selected) palette.accentSoft else palette.surface,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                shape = RoundedCornerShape(PrismRadius.control)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(if (acct.hasSession) palette.success else palette.textTertiary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acct.accountName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (acct.hasSession) "SIGNED IN" else "READY"} · P·${acct.shortProfileTag}",
                                            style = PrismType.monoMicro,
                                            color = if (acct.hasSession) palette.success else palette.textTertiary
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(PrismRadius.control))
                                .clickable { createNew = true },
                            color = if (createNew) palette.accentSoft else palette.surface,
                            border = BorderStroke(1.dp, if (createNew) palette.accent else palette.border),
                            shape = RoundedCornerShape(PrismRadius.control)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Create New Isolated Account",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }

                if (createNew) {
                    OutlinedTextField(
                        value = newAccountName,
                        onValueChange = { newAccountName = it },
                        label = { Text("New Account Name") },
                        placeholder = { Text("e.g. Account 2, Work, Client A") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Assignment Mode: FIXED vs FLEXIBLE
                Text(
                    text = "ASSIGNMENT MODE",
                    style = PrismType.sectionKicker,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountAssignmentMode.entries.forEach { mode ->
                        val selected = assignmentMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(PrismRadius.control))
                                .clickable { assignmentMode = mode },
                            color = if (selected) palette.accentSoft else palette.surface,
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                            shape = RoundedCornerShape(PrismRadius.control)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mode == AccountAssignmentMode.FIXED) Icons.Rounded.Lock else Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        tint = if (selected) palette.accent else palette.textTertiary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = mode.shortLabel,
                                        style = PrismType.monoMicro,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) palette.accent else palette.textPrimary
                                    )
                                }
                                Text(
                                    text = if (mode == AccountAssignmentMode.FIXED) "Locked to account" else "Switch anytime",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Window Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(UserAgentMode.DEFAULT, UserAgentMode.DESKTOP).forEach { ua ->
                        FilterChip(
                            selected = selectedUa == ua,
                            onClick = { selectedUa = ua },
                            label = { Text(ua.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = if (createNew) null else existingAccounts.firstOrNull { it.id == selectedAccountId }
                    onCreate(
                        chosen,
                        if (createNew) newAccountName.trim().ifBlank { "Account ${existingAccounts.size + 1}" } else null,
                        assignmentMode,
                        customTitle.trim().ifBlank { platform.name },
                        selectedUa
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(PrismRadius.control)
            ) {
                Text("Open Window", color = palette.onAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * In-window account selector & assignment-mode controller shown EXCLUSIVELY for
 * Multi-Account Windows ([WorkspaceWindow.isMultiAccountWindow] == true).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSelectorSheet(
    window: WorkspaceWindow,
    platformAccounts: List<PlatformAccount>,
    onSelectAccount: (PlatformAccount) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onChangeMode: (AccountAssignmentMode) -> Unit,
    onToggleLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var showCreateInline by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("Account ${platformAccounts.size + 1}") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = PrismRadius.sheet, topEnd = PrismRadius.sheet)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PRISM / ACCOUNT ASSIGNMENT",
                        style = PrismType.sectionKicker,
                        color = palette.accent
                    )
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(PrismRadius.control))
                        .clickable { onToggleLock() },
                    color = if (window.isLocked) palette.accentSoft else palette.surface,
                    border = BorderStroke(1.dp, if (window.isLocked) palette.accent else palette.borderStrong),
                    shape = RoundedCornerShape(PrismRadius.control)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (window.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (window.isLocked) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (window.isLocked) "LOCKED" else "UNLOCKED",
                            style = PrismType.monoMicro,
                            color = if (window.isLocked) palette.accent else palette.textPrimary
                        )
                    }
                }
            }

            // Mode switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountAssignmentMode.entries.forEach { mode ->
                    val selected = window.accountAssignmentMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(PrismRadius.control))
                            .clickable(enabled = !window.isLocked) { onChangeMode(mode) },
                        color = if (selected) palette.accentSoft else palette.surface,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                        shape = RoundedCornerShape(PrismRadius.control)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) palette.accent else palette.textPrimary
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            if (window.isLocked) {
                Text(
                    text = "Window is locked. Unlock above to change assignment mode or switch accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.warning
                )
            } else if (window.accountAssignmentMode == AccountAssignmentMode.FIXED) {
                Text(
                    text = "Fixed Mode keeps this window bound to its assigned account. Switch to Flexible Mode to change accounts anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            HorizontalDivider(color = palette.border)

            Text(
                text = "SAVED ACCOUNTS (${platformAccounts.size})",
                style = PrismType.sectionKicker,
                color = palette.textTertiary
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(platformAccounts, key = { it.id }) { acct ->
                    val isAssigned = acct.id == window.assignedAccountId
                    val canSwitch = !window.isLocked &&
                        (window.accountAssignmentMode == AccountAssignmentMode.FLEXIBLE || isAssigned)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PrismRadius.control))
                            .clickable(enabled = canSwitch && !isAssigned) {
                                onSelectAccount(acct)
                                onDismiss()
                            },
                        color = if (isAssigned) palette.accentSoft else palette.surface,
                        border = BorderStroke(1.dp, if (isAssigned) palette.accent else palette.border),
                        shape = RoundedCornerShape(PrismRadius.control)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (acct.hasSession) palette.success else palette.textTertiary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.accountName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${if (acct.hasSession) "SIGNED IN" else "READY"} · P·${acct.shortProfileTag}",
                                    style = PrismType.monoMicro,
                                    color = if (acct.hasSession) palette.success else palette.textTertiary
                                )
                            }
                            if (isAssigned) {
                                Text("ASSIGNED", style = PrismType.monoMicro, color = palette.accent, fontWeight = FontWeight.Bold)
                            } else if (canSwitch) {
                                Text("SWITCH", style = PrismType.monoMicro, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }

            if (!window.isLocked && window.accountAssignmentMode == AccountAssignmentMode.FLEXIBLE) {
                if (!showCreateInline) {
                    OutlinedButton(
                        onClick = { showCreateInline = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(PrismRadius.control)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add New Isolated Account & Switch")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Account Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onCreateAndAssign(newName.trim().ifBlank { "Account ${platformAccounts.size + 1}" })
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(PrismRadius.control)
                        ) {
                            Text("Create", color = palette.onAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateAccountDialog(
    platform: PlatformSpec,
    suggestedNumber: Int,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var name by remember { mutableStateOf("Account $suggestedNumber") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("New ${platform.name} Account", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Creates a brand-new isolated Chromium profile dedicated to this account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(name.trim().ifBlank { "Account $suggestedNumber" })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) { Text("Create Account", color = palette.onAccent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun RenameAccountDialog(
    account: PlatformAccount,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PrismTheme.palette
    var name by remember { mutableStateOf(account.accountName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("Rename Account", color = palette.textPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onRename(name.trim().ifBlank { account.accountName })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) { Text("Save", color = palette.onAccent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
