package com.universalworkspace.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class WorkspaceRepository(private val database: WorkspaceDatabase) {
    private val windowDao = database.windowDao()
    private val customPlatformDao = database.customPlatformDao()
    private val pendingDeletionDao = database.pendingProfileDeletionDao()
    private val downloadDao = database.downloadRecordDao()

    val windows: Flow<List<WorkspaceWindow>> = windowDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val customPlatforms: Flow<List<PlatformSpec>> = customPlatformDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val downloads: Flow<List<DownloadRecordEntity>> = downloadDao.observeAll()

    suspend fun getAllWindows(): List<WorkspaceWindow> = windowDao.getAll().map { it.toDomain() }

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
            isOpenInStage = true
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
