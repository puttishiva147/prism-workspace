package com.universalworkspace.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class WorkspaceRepository(private val database: WorkspaceDatabase) {
    private val accountDao = database.platformAccountDao()
    private val windowDao = database.windowDao()
    private val customPlatformDao = database.customPlatformDao()
    private val pendingDeletionDao = database.pendingProfileDeletionDao()
    private val downloadDao = database.downloadRecordDao()

    val accounts: Flow<List<PlatformAccount>> = accountDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val windows: Flow<List<WorkspaceWindow>> = windowDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val customPlatforms: Flow<List<PlatformSpec>> = customPlatformDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val downloads: Flow<List<DownloadRecordEntity>> = downloadDao.observeAll()

    suspend fun getAllWindows(): List<WorkspaceWindow> = windowDao.getAll().map { it.toDomain() }

    suspend fun getAllAccounts(): List<PlatformAccount> = accountDao.getAll().map { it.toDomain() }

    suspend fun getAccountsForPlatform(platformId: String): List<PlatformAccount> =
        accountDao.getForPlatform(platformId).map { it.toDomain() }

    suspend fun getAccountById(id: String): PlatformAccount? = accountDao.getById(id)?.toDomain()

    /**
     * Creates a brand-new, strictly isolated persistent account identity for [platformId].
     * No artificial account limit is imposed.
     */
    suspend fun createAccount(platformId: String, accountName: String): PlatformAccount {
        val now = System.currentTimeMillis()
        val sortOrder = accountDao.getNextSortOrder(platformId)
        val cleanName = accountName.trim().ifBlank { "Account ${sortOrder + 1}" }
        val account = PlatformAccount(
            id = "acct_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            platformId = platformId,
            accountName = cleanName,
            profileName = WorkspaceWindow.generateIsolatedProfileName(),
            hasSession = false,
            createdAt = now,
            lastUsedAt = now,
            sortOrder = sortOrder
        )
        accountDao.upsert(PlatformAccountEntity.fromDomain(account))
        return account
    }

    suspend fun renameAccount(accountId: String, newName: String) {
        val clean = newName.trim().ifBlank { return }
        accountDao.rename(accountId, clean)
        windowDao.syncAccountLabelOnAssignedWindows(accountId, clean)
    }

    suspend fun setAccountHasSession(accountId: String, hasSession: Boolean) {
        accountDao.setHasSession(accountId, hasSession)
        windowDao.syncAccountSessionOnAssignedWindows(accountId, hasSession)
    }

    suspend fun touchAccountLastUsed(accountId: String) {
        accountDao.touchLastUsed(accountId, System.currentTimeMillis())
    }

    suspend fun deleteAccount(accountId: String): PlatformAccount? {
        val existing = accountDao.getById(accountId)?.toDomain() ?: return null
        accountDao.deleteById(accountId)
        return existing
    }

    /**
     * Creates an optional Multi-Account Window bound to [account] in either FIXED or FLEXIBLE mode.
     * Existing Normal Windows are never modified or migrated.
     */
    suspend fun createMultiAccountWindow(
        platform: PlatformSpec,
        account: PlatformAccount,
        assignmentMode: AccountAssignmentMode,
        customTitle: String? = null,
        userAgentMode: UserAgentMode = UserAgentMode.DEFAULT
    ): WorkspaceWindow {
        val now = System.currentTimeMillis()
        val sortOrder = windowDao.getNextSortOrder()
        val window = WorkspaceWindow(
            id = UUID.randomUUID().toString(),
            title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: platform.name,
            accountLabel = account.accountName,
            platformId = platform.id,
            initialUrl = platform.url,
            currentUrl = platform.url,
            profileName = account.profileName,
            sortOrder = sortOrder,
            isPinned = false,
            accentColorHex = platform.accentColorHex,
            userAgentMode = userAgentMode,
            customZoomPercent = 100,
            createdAt = now,
            lastActiveAt = now,
            hasSession = account.hasSession,
            isSavedToHome = true,
            isOpenInStage = true,
            isMultiAccountWindow = true,
            assignedAccountId = account.id,
            accountAssignmentMode = assignmentMode,
            isLocked = false
        )
        windowDao.upsert(WorkspaceWindowEntity.fromDomain(window))
        accountDao.touchLastUsed(account.id, now)
        return window
    }

    /**
     * Reassigns a FLEXIBLE Multi-Account Window to a different isolated [PlatformAccount].
     * Never modifies Normal Windows.
     */
    suspend fun assignAccountToWindow(windowId: String, account: PlatformAccount, platformUrl: String) {
        val now = System.currentTimeMillis()
        windowDao.assignAccountToMultiAccountWindow(
            windowId = windowId,
            accountId = account.id,
            accountLabel = account.accountName,
            profileName = account.profileName,
            hasSession = account.hasSession,
            currentUrl = platformUrl,
            timestamp = now
        )
        accountDao.touchLastUsed(account.id, now)
    }

    suspend fun setAssignmentMode(windowId: String, mode: AccountAssignmentMode) {
        windowDao.setAssignmentMode(windowId, mode.name)
    }

    suspend fun setLocked(windowId: String, locked: Boolean) {
        windowDao.setLocked(windowId, locked)
    }

    suspend fun createWindow(
        platform: PlatformSpec,
        accountLabel: String,
        customTitle: String? = null,
        accentColorHex: Long = platform.accentColorHex,
        userAgentMode: UserAgentMode = UserAgentMode.DEFAULT
    ): WorkspaceWindow {
        val now = System.currentTimeMillis()
        val sortOrder = windowDao.getNextSortOrder()
        val normalizedLabel = accountLabel.trim()
        val window = WorkspaceWindow(
            id = UUID.randomUUID().toString(),
            title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: platform.name,
            accountLabel = normalizedLabel,
            platformId = platform.id,
            initialUrl = platform.url,
            currentUrl = platform.url,
            // Guaranteed brand-new isolated Chromium profile per window
            profileName = WorkspaceWindow.generateIsolatedProfileName(),
            sortOrder = sortOrder,
            isPinned = false,
            accentColorHex = accentColorHex,
            userAgentMode = userAgentMode,
            customZoomPercent = 100,
            createdAt = now,
            lastActiveAt = now
        )
        windowDao.upsert(WorkspaceWindowEntity.fromDomain(window))
        return window
    }

    /**
     * Duplicates a window's metadata and target URL as a brand-new ISOLATED session
     * with a strictly distinct Chromium profile name (never copies or shares auth cookies).
     */
    suspend fun duplicateWindowIsolated(source: WorkspaceWindow, newAccountLabel: String? = null): WorkspaceWindow {
        val now = System.currentTimeMillis()
        val sortOrder = windowDao.getNextSortOrder()
        val freshProfile = WorkspaceWindow.generateIsolatedProfileName()
        check(freshProfile != source.profileName) { "Duplicated window must receive a distinct profileName" }

        val label = newAccountLabel?.trim()?.takeIf { it.isNotBlank() }
            ?: if (source.accountLabel.isBlank()) "Copy" else "${source.accountLabel} Copy"

        val clone = source.copy(
            id = UUID.randomUUID().toString(),
            accountLabel = label,
            currentUrl = source.initialUrl,
            profileName = freshProfile,
            sortOrder = sortOrder,
            isPinned = false,
            createdAt = now,
            lastActiveAt = now,
            hasSession = false,
            isSavedToHome = true,
            isOpenInStage = true,
            isMultiAccountWindow = false,
            assignedAccountId = null,
            accountAssignmentMode = AccountAssignmentMode.FIXED,
            isLocked = false
        )
        windowDao.upsert(WorkspaceWindowEntity.fromDomain(clone))
        return clone
    }

    suspend fun renameWindow(windowId: String, newTitle: String, newAccountLabel: String) {
        val title = newTitle.trim().ifBlank { "Workspace" }
        windowDao.rename(windowId, title, newAccountLabel.trim())
    }

    suspend fun updateWindowUrl(windowId: String, url: String) {
        if (url.isBlank()) return
        windowDao.updateCurrentUrl(windowId, url, System.currentTimeMillis())
    }

    suspend fun touchLastActive(windowId: String) {
        windowDao.touchLastActive(windowId, System.currentTimeMillis())
    }

    suspend fun setPinned(windowId: String, pinned: Boolean) {
        windowDao.setPinned(windowId, pinned)
    }

    suspend fun setUserAgentMode(windowId: String, mode: UserAgentMode) {
        windowDao.setUserAgentMode(windowId, mode.name)
    }

    suspend fun setHasSession(windowId: String, hasSession: Boolean) {
        windowDao.setHasSession(windowId, hasSession)
    }

    suspend fun setSavedToHome(windowId: String, saved: Boolean) {
        windowDao.setSavedToHome(windowId, saved)
    }

    suspend fun setOpenInStage(windowId: String, open: Boolean) {
        windowDao.setOpenInStage(windowId, open)
    }

    suspend fun parkWindowToHome(windowId: String) {
        windowDao.parkToHome(windowId, System.currentTimeMillis())
    }

    suspend fun restoreWindowFromHome(windowId: String) {
        windowDao.restoreFromHome(windowId, System.currentTimeMillis())
    }

    suspend fun persistOrder(orderedWindows: List<WorkspaceWindow>) {
        val updated = orderedWindows.mapIndexed { index, window ->
            WorkspaceWindowEntity.fromDomain(window.copy(sortOrder = index))
        }
        windowDao.upsertAll(updated)
    }

    suspend fun deleteWindow(windowId: String): WorkspaceWindow? {
        val existing = windowDao.getById(windowId)?.toDomain() ?: return null
        windowDao.deleteById(windowId)
        return existing
    }

    suspend fun clearAllWindows(): List<WorkspaceWindow> {
        val all = windowDao.getAll().map { it.toDomain() }
        windowDao.deleteAll()
        return all
    }

    suspend fun saveCustomPlatform(
        name: String,
        url: String,
        category: AppCategory = AppCategory.CUSTOM,
        accentColorHex: Long = 0xFFFF5C28,
        description: String = ""
    ): PlatformSpec? {
        val normalizedUrl = UrlUtils.normalizeUserUrl(url) ?: return null
        val trimmedName = name.trim().ifBlank { UrlUtils.extractSafeHost(normalizedUrl) }
        val entity = CustomPlatformEntity(
            id = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = trimmedName,
            url = normalizedUrl,
            category = category.name,
            accentColorHex = accentColorHex,
            monogram = PlatformCatalog.monogramForName(trimmedName),
            description = description.trim().ifBlank { "Custom web application (${UrlUtils.extractSafeHost(normalizedUrl)})" },
            createdAt = System.currentTimeMillis()
        )
        customPlatformDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun deleteCustomPlatform(id: String) {
        customPlatformDao.deleteById(id)
    }

    suspend fun enqueueProfileDeletion(profileName: String) {
        if (!WorkspaceWindow.isValidIsolatedProfileName(profileName)) return
        pendingDeletionDao.enqueue(PendingProfileDeletionEntity(profileName, System.currentTimeMillis()))
    }

    suspend fun getPendingProfileDeletions(): List<String> {
        return pendingDeletionDao.getAll().map { it.profileName }
    }

    suspend fun markProfileDeleted(profileName: String) {
        pendingDeletionDao.remove(profileName)
    }

    suspend fun recordDownload(record: DownloadRecordEntity) {
        downloadDao.insert(record)
    }

    suspend fun deleteDownloadRecord(id: String) {
        downloadDao.deleteById(id)
    }

    suspend fun clearDownloadRecords() {
        downloadDao.clearAll()
    }
}
