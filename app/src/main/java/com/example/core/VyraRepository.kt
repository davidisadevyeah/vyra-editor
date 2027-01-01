package com.example.core

import com.example.model.AiActivityItem
import com.example.model.CustomLut
import com.example.model.InitialCatalogData
import com.example.model.NodeGraph
import com.example.model.PanzoidProject
import com.example.model.ProjectFolder
import com.example.model.RenderJob
import com.example.model.ScreenRecordingItem
import com.example.model.StyleProfile
import com.example.model.SubtitleTrack
import com.example.model.VyraExtension
import com.example.model.VyraPreset
import com.example.model.VyraProject
import com.example.model.WorkspaceConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class VyraRepository(private val db: VyraDatabase) {

    val projects: Flow<List<VyraProject>> = db.projectDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.projectFromJson(it.projectJson) }
    }

    val backups: Flow<List<BackupEntity>> = db.backupDao().observeRecent()

    val styleProfiles: Flow<List<StyleProfile>> = db.styleProfileDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.styleFromJson(it.profileJson) }
    }

    val presets: Flow<List<VyraPreset>> = db.presetDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.presetFromJson(it.presetJson) }
    }

    val extensions: Flow<List<VyraExtension>> = db.extensionDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.extensionFromJson(it.extensionJson) }
    }

    val aiActivity: Flow<List<AiActivityItem>> = db.aiActivityDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.activityFromJson(it.activityJson) }
    }

    val panzoidProjects: Flow<List<PanzoidProject>> = db.panzoidDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.panzoidFromJson(it.projectJson) }
    }

    val folders: Flow<List<ProjectFolder>> = db.projectFolderDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.folderFromJson(it.folderJson) }
    }

    val nodeGraphs: Flow<List<NodeGraph>> = db.nodeGraphDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.nodeGraphFromJson(it.graphJson) }
    }

    val renderJobs: Flow<List<RenderJob>> = db.renderJobDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.renderJobFromJson(it.jobJson) }
    }

    val screenRecordings: Flow<List<ScreenRecordingItem>> = db.screenRecordingDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.recordingFromJson(it.recordingJson) }
    }

    val subtitleTracks: Flow<List<SubtitleTrack>> = db.subtitleTrackDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.subtitleTrackFromJson(it.trackJson) }
    }

    val workspaces: Flow<List<WorkspaceConfig>> = db.workspaceDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.workspaceFromJson(it.workspaceJson) }
    }

    val customLuts: Flow<List<CustomLut>> = db.customLutDao().observeAll().map { entities ->
        entities.mapNotNull { ProjectSerializer.lutFromJson(it.lutJson) }
    }

    suspend fun seedInitialDataIfNeeded() {
        if (db.styleProfileDao().count() == 0) {
            InitialCatalogData.initialStyleProfiles.forEach { saveStyleProfile(it) }
        }
        if (db.presetDao().count() == 0) {
            InitialCatalogData.initialPresets.forEach { savePreset(it) }
        }
        if (db.extensionDao().count() == 0) {
            InitialCatalogData.initialExtensions.forEach { saveExtension(it) }
        }
        if (db.panzoidDao().count() == 0) {
            com.example.panzoid.PanzoidProjectParser.builtInTemplates.take(2).forEach { tpl ->
                savePanzoidProject(tpl.copy(isOriginal = true))
            }
        }
        if (db.workspaceDao().count() == 0) {
            saveWorkspace(WorkspaceConfig(id = "ws_default", name = "Default Edit", description = "Balanced timeline & preview", isBuiltIn = true))
            saveWorkspace(WorkspaceConfig(id = "ws_color", name = "Color Grading", description = "Scopes overlay + compact toolbar", timelineHeightFraction = 0.34f, showScopesOverlay = true, compactToolbar = true, isBuiltIn = true))
            saveWorkspace(WorkspaceConfig(id = "ws_audio", name = "Audio Mix", description = "Expanded meters & larger timeline", timelineHeightFraction = 0.50f, showAudioMeters = true, isBuiltIn = true))
        }
        if (db.projectDao().count() == 0) {
            val starter = InitialCatalogData.createStarterProject()
            saveProject(starter)
            createBackup(starter, "Initial snapshot")
        }
    }

    suspend fun savePanzoidProject(project: PanzoidProject) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        db.panzoidDao().upsert(
            PanzoidProjectEntity(
                id = updated.id, name = updated.name, isOriginal = updated.isOriginal,
                originalId = updated.originalId, updatedAtMs = updated.updatedAtMs,
                projectJson = ProjectSerializer.toJson(updated)
            )
        )
    }

    suspend fun deletePanzoidProject(id: String) = db.panzoidDao().deleteById(id)

    suspend fun saveProject(project: VyraProject) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val comp = updated.activeComposition
        val json = ProjectSerializer.toJson(updated)
        db.projectDao().upsert(
            ProjectEntity(
                id = updated.id, name = updated.name, updatedAtMs = updated.updatedAtMs,
                createdAtMs = updated.createdAtMs, accentHex = updated.thumbnailColorHex,
                resolutionLabel = "${comp.width}×${comp.height}", fps = comp.fps,
                durationMs = comp.durationMs, layerCount = comp.layers.size, projectJson = json
            )
        )
    }

    suspend fun createBackup(project: VyraProject, reason: String = "Autosave") {
        db.backupDao().insert(
            BackupEntity(
                id = UUID.randomUUID().toString(), projectId = project.id,
                projectName = project.name, reason = reason,
                createdAtMs = System.currentTimeMillis(),
                snapshotJson = ProjectSerializer.toJson(project)
            )
        )
    }

    suspend fun restoreBackup(backup: BackupEntity): VyraProject? {
        val restored = ProjectSerializer.projectFromJson(backup.snapshotJson) ?: return null
        val saved = restored.copy(updatedAtMs = System.currentTimeMillis())
        saveProject(saved)
        return saved
    }

    suspend fun deleteBackup(id: String) = db.backupDao().deleteById(id)

    suspend fun getProject(id: String): VyraProject? =
        db.projectDao().getById(id)?.let { ProjectSerializer.projectFromJson(it.projectJson) }

    suspend fun deleteProject(id: String) {
        db.projectDao().deleteById(id)
        db.aiActivityDao().deleteForProject(id)
    }

    suspend fun duplicateProject(project: VyraProject): VyraProject {
        val copy = project.copy(
            id = UUID.randomUUID().toString(), name = "${project.name} Copy",
            createdAtMs = System.currentTimeMillis(), updatedAtMs = System.currentTimeMillis()
        )
        saveProject(copy)
        return copy
    }

    suspend fun saveStyleProfile(profile: StyleProfile) {
        db.styleProfileDao().upsert(
            StyleProfileEntity(profile.id, profile.name, System.currentTimeMillis(), profile.isBuiltIn, ProjectSerializer.toJson(profile))
        )
    }

    suspend fun deleteStyleProfile(id: String) = db.styleProfileDao().deleteById(id)

    suspend fun savePreset(preset: VyraPreset) {
        db.presetDao().upsert(
            PresetEntity(preset.id, preset.category, preset.isFavorite, ProjectSerializer.toJson(preset))
        )
    }

    suspend fun deletePreset(id: String) = db.presetDao().deleteById(id)

    suspend fun saveExtension(extension: VyraExtension) {
        db.extensionDao().upsert(
            ExtensionEntity(extension.id, extension.enabled, ProjectSerializer.toJson(extension))
        )
    }

    suspend fun deleteExtension(id: String) = db.extensionDao().deleteById(id)

    suspend fun recordAiActivity(item: AiActivityItem) {
        db.aiActivityDao().upsert(
            AiActivityEntity(item.id, item.projectId, item.timestampMs, ProjectSerializer.toJson(item))
        )
    }

    suspend fun saveFolder(folder: ProjectFolder) {
        db.projectFolderDao().upsert(ProjectFolderEntity(folder.id, folder.name, folder.createdAtMs, ProjectSerializer.toJson(folder)))
    }

    suspend fun deleteFolder(id: String) = db.projectFolderDao().deleteById(id)

    suspend fun saveNodeGraph(graph: NodeGraph) {
        val u = graph.copy(updatedAtMs = System.currentTimeMillis())
        db.nodeGraphDao().upsert(NodeGraphEntity(u.id, u.projectId, u.updatedAtMs, ProjectSerializer.toJson(u)))
    }

    suspend fun saveRenderJob(job: RenderJob) {
        db.renderJobDao().upsert(RenderJobEntity(job.id, job.projectId, job.createdAtMs, ProjectSerializer.toJson(job)))
    }

    suspend fun deleteRenderJob(id: String) = db.renderJobDao().deleteById(id)

    suspend fun saveScreenRecording(item: ScreenRecordingItem) {
        db.screenRecordingDao().upsert(ScreenRecordingEntity(item.id, item.createdAtMs, ProjectSerializer.toJson(item)))
    }

    suspend fun deleteScreenRecording(id: String) = db.screenRecordingDao().deleteById(id)

    suspend fun saveSubtitleTrack(track: SubtitleTrack) {
        val u = track.copy(updatedAtMs = System.currentTimeMillis())
        db.subtitleTrackDao().upsert(SubtitleTrackEntity(u.id, u.projectId, u.updatedAtMs, ProjectSerializer.toJson(u)))
    }

    suspend fun deleteSubtitleTrack(id: String) = db.subtitleTrackDao().deleteById(id)

    suspend fun saveWorkspace(ws: WorkspaceConfig) {
        db.workspaceDao().upsert(WorkspaceEntity(ws.id, ws.name, ProjectSerializer.toJson(ws)))
    }

    suspend fun deleteWorkspace(id: String) = db.workspaceDao().deleteById(id)

    suspend fun saveCustomLut(lut: CustomLut) {
        db.customLutDao().upsert(CustomLutEntity(lut.id, lut.name, lut.addedAtMs, ProjectSerializer.toJson(lut)))
    }

    suspend fun deleteCustomLut(id: String) = db.customLutDao().deleteById(id)
}
