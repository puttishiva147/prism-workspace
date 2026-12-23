package com.universalworkspace.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workspace_windows")
data class WorkspaceWindowEntity(
    @PrimaryKey val id: String,
    val title: String,
    val accountLabel: String,
    val platformId: String,
    val initialUrl: String,
    val currentUrl: String,
    val profileName: String,
    val sortOrder: Int,
    val isPinned: Boolean,
    val accentColorHex: Long,
    val userAgentMode: String,
    val customZoomPercent: Int,
    val createdAt: Long,
    val lastActiveAt: Long
) {
    fun toDomain(): WorkspaceWindow = WorkspaceWindow(
        id = id,
        title = title,
        accountLabel = accountLabel,
        platformId = platformId,
        initialUrl = initialUrl,
        currentUrl = currentUrl,
        profileName = profileName,
        sortOrder = sortOrder,
        isPinned = isPinned,
        accentColorHex = accentColorHex,
        userAgentMode = runCatching { UserAgentMode.valueOf(userAgentMode) }.getOrDefault(UserAgentMode.DEFAULT),
        customZoomPercent = customZoomPercent,
        createdAt = createdAt,
        lastActiveAt = lastActiveAt
    )

    companion object {
        fun fromDomain(window: WorkspaceWindow): WorkspaceWindowEntity = WorkspaceWindowEntity(
            id = window.id,
            title = window.title,
            accountLabel = window.accountLabel,
            platformId = window.platformId,
            initialUrl = window.initialUrl,
            currentUrl = window.currentUrl,
            profileName = window.profileName,
            sortOrder = window.sortOrder,
            isPinned = window.isPinned,
            accentColorHex = window.accentColorHex,
            userAgentMode = window.userAgentMode.name,
            customZoomPercent = window.customZoomPercent,
            createdAt = window.createdAt,
            lastActiveAt = window.lastActiveAt
        )
    }
}

@Entity(tableName = "custom_platforms")
data class CustomPlatformEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val category: String,
    val accentColorHex: Long,
    val monogram: String,
    val description: String,
    val createdAt: Long
) {
    fun toDomain(): PlatformSpec = PlatformSpec(
        id = id,
        name = name,
        url = url,
        category = runCatching { AppCategory.valueOf(category) }.getOrDefault(AppCategory.CUSTOM),
        accentColorHex = accentColorHex,
        monogram = monogram,
        description = description,
        compatibilityNote = "Custom web app running in its own isolated Chromium profile.",
        isCustom = true
    )
}

@Entity(tableName = "pending_profile_deletions")
data class PendingProfileDeletionEntity(
    @PrimaryKey val profileName: String,
    val requestedAt: Long
)

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey val id: String,
    val windowId: String,
    val windowTitle: String,
    val filename: String,
    val host: String,
    val mimeType: String,
    val contentLength: Long,
    val downloadManagerId: Long,
    val status: String,
    val createdAt: Long
)

@Dao
interface WorkspaceWindowDao {
    @Query("SELECT * FROM workspace_windows ORDER BY isPinned DESC, sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<WorkspaceWindowEntity>>

    @Query("SELECT * FROM workspace_windows ORDER BY isPinned DESC, sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<WorkspaceWindowEntity>

    @Query("SELECT * FROM workspace_windows WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkspaceWindowEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM workspace_windows")
    suspend fun getNextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkspaceWindowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WorkspaceWindowEntity>)

    @Update
    suspend fun update(entity: WorkspaceWindowEntity)

    @Query("UPDATE workspace_windows SET currentUrl = :url, lastActiveAt = :timestamp WHERE id = :id")
    suspend fun updateCurrentUrl(id: String, url: String, timestamp: Long)

    @Query("UPDATE workspace_windows SET lastActiveAt = :timestamp WHERE id = :id")
    suspend fun touchLastActive(id: String, timestamp: Long)

    @Query("UPDATE workspace_windows SET title = :title, accountLabel = :accountLabel WHERE id = :id")
    suspend fun rename(id: String, title: String, accountLabel: String)

    @Query("UPDATE workspace_windows SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE workspace_windows SET userAgentMode = :mode WHERE id = :id")
    suspend fun setUserAgentMode(id: String, mode: String)

    @Query("DELETE FROM workspace_windows WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM workspace_windows")
    suspend fun deleteAll()
}

@Dao
interface CustomPlatformDao {
    @Query("SELECT * FROM custom_platforms ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomPlatformEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomPlatformEntity)

    @Query("DELETE FROM custom_platforms WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PendingProfileDeletionDao {
    @Query("SELECT * FROM pending_profile_deletions")
    suspend fun getAll(): List<PendingProfileDeletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entity: PendingProfileDeletionEntity)

    @Query("DELETE FROM pending_profile_deletions WHERE profileName = :profileName")
    suspend fun remove(profileName: String)
}

@Dao
interface DownloadRecordDao {
    @Query("SELECT * FROM download_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadRecordEntity)

    @Query("DELETE FROM download_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_records")
    suspend fun clearAll()
}

@Database(
    entities = [
        WorkspaceWindowEntity::class,
        CustomPlatformEntity::class,
        PendingProfileDeletionEntity::class,
        DownloadRecordEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class WorkspaceDatabase : RoomDatabase() {
    abstract fun windowDao(): WorkspaceWindowDao
    abstract fun customPlatformDao(): CustomPlatformDao
    abstract fun pendingProfileDeletionDao(): PendingProfileDeletionDao
    abstract fun downloadRecordDao(): DownloadRecordDao

    companion object {
        @Volatile
        private var instance: WorkspaceDatabase? = null

        fun getInstance(context: Context): WorkspaceDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkspaceDatabase::class.java,
                    "prism_workspace.db"
                ).build().also { instance = it }
            }
        }
    }
}
