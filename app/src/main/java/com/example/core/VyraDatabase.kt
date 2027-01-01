package com.example.core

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAtMs: Long,
    val createdAtMs: Long,
    val accentHex: String,
    val resolutionLabel: String,
    val fps: Int,
    val durationMs: Long,
    val layerCount: Int,
    val projectJson: String
)

@Entity(tableName = "project_backups")
data class BackupEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val reason: String,
    val createdAtMs: Long,
    val snapshotJson: String
)

@Entity(tableName = "style_profiles")
data class StyleProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAtMs: Long,
    val isBuiltIn: Boolean,
    val profileJson: String
)

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey val id: String,
    val category: String,
    val isFavorite: Boolean,
    val presetJson: String
)

@Entity(tableName = "extensions")
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val enabled: Boolean,
    val extensionJson: String
)

@Entity(tableName = "ai_activity")
data class AiActivityEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val timestampMs: Long,
    val activityJson: String
)

@Entity(tableName = "panzoid_projects")
data class PanzoidProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isOriginal: Boolean,
    val originalId: String?,
    val updatedAtMs: Long,
    val projectJson: String
)

@Entity(tableName = "project_folders")
data class ProjectFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtMs: Long,
    val folderJson: String
)

@Entity(tableName = "node_graphs")
data class NodeGraphEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val updatedAtMs: Long,
    val graphJson: String
)

@Entity(tableName = "render_jobs")
data class RenderJobEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val createdAtMs: Long,
    val jobJson: String
)

@Entity(tableName = "screen_recordings")
data class ScreenRecordingEntity(
    @PrimaryKey val id: String,
    val createdAtMs: Long,
    val recordingJson: String
)

@Entity(tableName = "subtitle_tracks")
data class SubtitleTrackEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val updatedAtMs: Long,
    val trackJson: String
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val workspaceJson: String
)

@Entity(tableName = "custom_luts")
data class CustomLutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val addedAtMs: Long,
    val lutJson: String
)

@Dao interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC") fun observeAll(): Flow<List<ProjectEntity>>
    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1") suspend fun getById(id: String): ProjectEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: ProjectEntity)
    @Query("DELETE FROM projects WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM projects") suspend fun count(): Int
}

@Dao interface BackupDao {
    @Query("SELECT * FROM project_backups ORDER BY createdAtMs DESC LIMIT 30") fun observeRecent(): Flow<List<BackupEntity>>
    @Query("SELECT * FROM project_backups WHERE projectId = :projectId ORDER BY createdAtMs DESC LIMIT 10") fun observeForProject(projectId: String): Flow<List<BackupEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(entity: BackupEntity)
    @Query("DELETE FROM project_backups WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface StyleProfileDao {
    @Query("SELECT * FROM style_profiles ORDER BY isBuiltIn DESC, updatedAtMs DESC") fun observeAll(): Flow<List<StyleProfileEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: StyleProfileEntity)
    @Query("DELETE FROM style_profiles WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM style_profiles") suspend fun count(): Int
}

@Dao interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY isFavorite DESC, category ASC") fun observeAll(): Flow<List<PresetEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: PresetEntity)
    @Query("DELETE FROM presets WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM presets") suspend fun count(): Int
}

@Dao interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY id ASC") fun observeAll(): Flow<List<ExtensionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: ExtensionEntity)
    @Query("DELETE FROM extensions WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM extensions") suspend fun count(): Int
}

@Dao interface AiActivityDao {
    @Query("SELECT * FROM ai_activity ORDER BY timestampMs DESC LIMIT 80") fun observeAll(): Flow<List<AiActivityEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: AiActivityEntity)
    @Query("DELETE FROM ai_activity WHERE projectId = :projectId") suspend fun deleteForProject(projectId: String)
}

@Dao interface PanzoidDao {
    @Query("SELECT * FROM panzoid_projects ORDER BY updatedAtMs DESC") fun observeAll(): Flow<List<PanzoidProjectEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: PanzoidProjectEntity)
    @Query("DELETE FROM panzoid_projects WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM panzoid_projects") suspend fun count(): Int
}

@Dao interface ProjectFolderDao {
    @Query("SELECT * FROM project_folders ORDER BY createdAtMs DESC") fun observeAll(): Flow<List<ProjectFolderEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: ProjectFolderEntity)
    @Query("DELETE FROM project_folders WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface NodeGraphDao {
    @Query("SELECT * FROM node_graphs ORDER BY updatedAtMs DESC") fun observeAll(): Flow<List<NodeGraphEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: NodeGraphEntity)
    @Query("DELETE FROM node_graphs WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface RenderJobDao {
    @Query("SELECT * FROM render_jobs ORDER BY createdAtMs DESC LIMIT 50") fun observeAll(): Flow<List<RenderJobEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: RenderJobEntity)
    @Query("DELETE FROM render_jobs WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface ScreenRecordingDao {
    @Query("SELECT * FROM screen_recordings ORDER BY createdAtMs DESC") fun observeAll(): Flow<List<ScreenRecordingEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: ScreenRecordingEntity)
    @Query("DELETE FROM screen_recordings WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface SubtitleTrackDao {
    @Query("SELECT * FROM subtitle_tracks ORDER BY updatedAtMs DESC") fun observeAll(): Flow<List<SubtitleTrackEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: SubtitleTrackEntity)
    @Query("DELETE FROM subtitle_tracks WHERE id = :id") suspend fun deleteById(id: String)
}

@Dao interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY name ASC") fun observeAll(): Flow<List<WorkspaceEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: WorkspaceEntity)
    @Query("DELETE FROM workspaces WHERE id = :id") suspend fun deleteById(id: String)
    @Query("SELECT COUNT(*) FROM workspaces") suspend fun count(): Int
}

@Dao interface CustomLutDao {
    @Query("SELECT * FROM custom_luts ORDER BY addedAtMs DESC") fun observeAll(): Flow<List<CustomLutEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entity: CustomLutEntity)
    @Query("DELETE FROM custom_luts WHERE id = :id") suspend fun deleteById(id: String)
}

@Database(
    entities = [
        ProjectEntity::class,
        BackupEntity::class,
        StyleProfileEntity::class,
        PresetEntity::class,
        ExtensionEntity::class,
        AiActivityEntity::class,
        PanzoidProjectEntity::class,
        ProjectFolderEntity::class,
        NodeGraphEntity::class,
        RenderJobEntity::class,
        ScreenRecordingEntity::class,
        SubtitleTrackEntity::class,
        WorkspaceEntity::class,
        CustomLutEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VyraDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun backupDao(): BackupDao
    abstract fun styleProfileDao(): StyleProfileDao
    abstract fun presetDao(): PresetDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun aiActivityDao(): AiActivityDao
    abstract fun panzoidDao(): PanzoidDao
    abstract fun projectFolderDao(): ProjectFolderDao
    abstract fun nodeGraphDao(): NodeGraphDao
    abstract fun renderJobDao(): RenderJobDao
    abstract fun screenRecordingDao(): ScreenRecordingDao
    abstract fun subtitleTrackDao(): SubtitleTrackDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun customLutDao(): CustomLutDao

    companion object {
        @Volatile
        private var INSTANCE: VyraDatabase? = null

        fun getInstance(context: Context): VyraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VyraDatabase::class.java,
                    "vyra_studio.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
    }
}
