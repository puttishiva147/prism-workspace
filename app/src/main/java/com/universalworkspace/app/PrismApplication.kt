package com.universalworkspace.app

import android.app.Application
import com.universalworkspace.app.data.AppPreferencesRepository
import com.universalworkspace.app.data.WorkspaceDatabase
import com.universalworkspace.app.data.WorkspaceRepository
import com.universalworkspace.app.session.ProfileManager
import com.universalworkspace.app.session.WindowStateStore
import com.universalworkspace.app.webview.WebViewPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class PrismApplication : Application() {
    lateinit var database: WorkspaceDatabase
        private set
    lateinit var repository: WorkspaceRepository
        private set
    lateinit var preferencesRepository: AppPreferencesRepository
        private set
    lateinit var profileManager: ProfileManager
        private set
    lateinit var stateStore: WindowStateStore
        private set
    lateinit var webViewPool: WebViewPool
        private set

    override fun onCreate() {
        super.onCreate()
        database = WorkspaceDatabase.getInstance(this)
        repository = WorkspaceRepository(database)
        preferencesRepository = AppPreferencesRepository(this)
        profileManager = ProfileManager(this)
        stateStore = WindowStateStore(this)
        webViewPool = WebViewPool(this, profileManager, stateStore)

        // Phase 2 of safe Chromium profile deletion: run BEFORE any WebView initializes a profile.
        // Only touches queued profile names that were already wiped and removed from active windows.
        runCatching {
            val pending = runBlocking {
                withContext(Dispatchers.IO) { repository.getPendingProfileDeletions() }
            }
            if (pending.isNotEmpty()) {
                val deleted = profileManager.drainPendingDeletionsOnStartup(pending)
                if (deleted.isNotEmpty()) {
                    runBlocking {
                        withContext(Dispatchers.IO) {
                            deleted.forEach { repository.markProfileDeleted(it) }
                        }
                    }
                }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::webViewPool.isInitialized) {
            webViewPool.handleTrimMemory(level, autoSleepEnabled = true)
        }
    }
}
