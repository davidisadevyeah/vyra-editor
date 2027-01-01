package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCommandExecutor
import com.example.ai.VyraAiExpansionService
import com.example.core.VyraDatabase
import com.example.core.VyraRepository
import com.example.engine.BatchProcessorEngine
import com.example.engine.ColorAndChromaEngine
import com.example.engine.ExportConfig
import com.example.engine.ExportEngine
import com.example.engine.ExportResult
import com.example.engine.MotionTrackerEngine
import com.example.engine.MusicIntelligenceEngine
import com.example.engine.NodeCompositorEngine
import com.example.engine.SubtitleAndSrtEngine
import com.example.model.AiAuditIssue
import com.example.model.AiTransitionDesign
import com.example.model.BatchTaskItem
import com.example.model.CustomLut
import com.example.model.FootageAnalysisResult
import com.example.model.MediaAsset
import com.example.model.MotionTrackData
import com.example.model.MusicIntelReport
import com.example.model.NodeGraph
import com.example.model.ProjectFolder
import com.example.model.RenderJob
import com.example.model.RenderJobStatus
import com.example.model.ScreenRecordingItem
import com.example.model.StyleProfile
import com.example.model.SubtitleTrack
import com.example.model.VyraProject
import com.example.model.WorkspaceConfig
import com.example.studio.ScreenRecordingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Modular ViewModel hosting all VYRA Studio Expansion engines & Room v3 persistence
 * (Color Lab, LUTs, Audio Music Intel, Node Compositor, Motion Tracker, Subtitles/SRT,
 * Screen Recording, Batch Queue, Render Manager, Folders, Workspaces, Bilingual AI).
 */
class ExpansionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val db = VyraDatabase.getInstance(application)
    private val repo = VyraRepository(db)
    private val aiExpansion = VyraAiExpansionService()

    val folders: StateFlow<List<ProjectFolder>> = repo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val renderJobs: StateFlow<List<RenderJob>> = repo.renderJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recordings: StateFlow<List<ScreenRecordingItem>> = repo.screenRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workspaces: StateFlow<List<WorkspaceConfig>> = repo.workspaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customLuts: StateFlow<List<CustomLut>> = repo.customLuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _colorFrame = MutableStateFlow<Bitmap?>(null)
    val colorFrame: StateFlow<Bitmap?> = _colorFrame.asStateFlow()

    private val _musicReport = MutableStateFlow<MusicIntelReport?>(null)
    val musicReport: StateFlow<MusicIntelReport?> = _musicReport.asStateFlow()

    private val _isAnalyzingAudio = MutableStateFlow(false)
    val isAnalyzingAudio: StateFlow<Boolean> = _isAnalyzingAudio.asStateFlow()

    private val _nodeGraph = MutableStateFlow(NodeCompositorEngine.createDefaultGraph("default"))
    val nodeGraph: StateFlow<NodeGraph> = _nodeGraph.asStateFlow()

    private val _motionTrack = MutableStateFlow<MotionTrackData?>(null)
    val motionTrack: StateFlow<MotionTrackData?> = _motionTrack.asStateFlow()

    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _subtitleTrack = MutableStateFlow(SubtitleTrack(projectId = "default"))
    val subtitleTrack: StateFlow<SubtitleTrack> = _subtitleTrack.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _batchItems = MutableStateFlow<List<BatchTaskItem>>(emptyList())
    val batchItems: StateFlow<List<BatchTaskItem>> = _batchItems.asStateFlow()

    private val _isBatchRunning = MutableStateFlow(false)
    val isBatchRunning: StateFlow<Boolean> = _isBatchRunning.asStateFlow()

    private val _aiLanguage = MutableStateFlow("en")
    val aiLanguage: StateFlow<String> = _aiLanguage.asStateFlow()

    private val _auditSummary = MutableStateFlow<String?>(null)
    val auditSummary: StateFlow<String?> = _auditSummary.asStateFlow()

    private val _auditIssues = MutableStateFlow<List<AiAuditIssue>>(emptyList())
    val auditIssues: StateFlow<List<AiAuditIssue>> = _auditIssues.asStateFlow()

    private val _lastTransition = MutableStateFlow<AiTransitionDesign?>(null)
    val lastTransition: StateFlow<AiTransitionDesign?> = _lastTransition.asStateFlow()

    private val _footageReports = MutableStateFlow<List<FootageAnalysisResult>>(emptyList())
    val footageReports: StateFlow<List<FootageAnalysisResult>> = _footageReports.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        viewModelScope.launch {
            ScreenRecordingService.lastCompleted.collect { rec ->
                if (rec != null) {
                    repo.saveScreenRecording(rec)
                    ScreenRecordingService.clearCompleted()
                    _toast.value = "Saved recording: ${rec.fileName}"
                }
            }
        }
    }

    fun clearToast() { _toast.value = null }
    fun setAiLanguage(lang: String) { _aiLanguage.value = if (lang == "ro") "ro" else "en" }

    // ---- Color Lab & LUTs ----
    fun loadColorFrame(uri: Uri) = viewModelScope.launch {
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.let { raw ->
                    val maxDim = 640
                    val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
                    Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1), true)
                }
            }.getOrNull()
        }
        if (bmp != null) {
            _colorFrame.value = bmp
            _toast.value = "Frame loaded into Color Lab."
        } else {
            _toast.value = "Could not decode image frame."
        }
    }

    fun importCubeLut(uri: Uri) = viewModelScope.launch {
        val res = withContext(Dispatchers.IO) {
            runCatching {
                val name = resolveFileName(uri)
                val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read .cube file")
                ColorAndChromaEngine.parseCubeLut(name, text).getOrThrow()
            }
        }
        res.onSuccess { lut ->
            repo.saveCustomLut(lut)
            _toast.value = "Imported LUT: ${lut.name} (${lut.size}³)"
        }.onFailure { _toast.value = "LUT import failed: ${it.message}" }
    }

    // ---- Music Intelligence ----
    fun analyzeAudioUri(uri: Uri) = viewModelScope.launch {
        _isAnalyzingAudio.value = true
        MusicIntelligenceEngine.analyzeAudioUri(app, uri)
            .onSuccess { report ->
                _musicReport.value = report
                _toast.value = "Detected ${report.bpm} BPM, ${report.beatsMs.size} beats, ${report.dropsMs.size} drops"
            }
            .onFailure { _toast.value = "Audio analysis failed: ${it.message}" }
        _isAnalyzingAudio.value = false
    }

    // ---- Node Compositor ----
    fun updateNodeGraph(graph: NodeGraph) {
        _nodeGraph.value = graph
        viewModelScope.launch { repo.saveNodeGraph(graph) }
    }

    // ---- Motion Tracking ----
    fun trackVideo(uri: Uri, startX: Float, startY: Float) = viewModelScope.launch {
        _isTracking.value = true
        MotionTrackerEngine.trackVideoPoint(app, uri, startX, startY)
            .onSuccess {
                _motionTrack.value = it
                _toast.value = "Tracked ${it.points.size} points."
            }
            .onFailure { _toast.value = "Tracking failed: ${it.message}" }
        _isTracking.value = false
    }

    fun smoothTrack(amount: Float) {
        _motionTrack.value?.let { _motionTrack.value = MotionTrackerEngine.smoothTrack(it, amount) }
    }

    // ---- Subtitles & SRT ----
    fun updateSubtitleTrack(track: SubtitleTrack) {
        _subtitleTrack.value = track
        viewModelScope.launch { repo.saveSubtitleTrack(track) }
    }

    fun importSrtUri(uri: Uri, projectId: String) = viewModelScope.launch {
        val res = withContext(Dispatchers.IO) {
            runCatching {
                val name = resolveFileName(uri)
                val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read SRT file")
                SubtitleAndSrtEngine.parseSrt(raw, projectId, name)
            }
        }
        res.onSuccess { track ->
            updateSubtitleTrack(track)
            _toast.value = "Imported ${track.cues.size} subtitle cues."
        }.onFailure { _toast.value = "SRT import failed: ${it.message}" }
    }

    fun exportSrt(track: SubtitleTrack, useTranslated: Boolean) = viewModelScope.launch {
        val res = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(app.getExternalFilesDir(null) ?: app.filesDir, "vyra_subtitles").apply { mkdirs() }
                val out = File(dir, "vyra_subs_${System.currentTimeMillis()}.srt")
                FileOutputStream(out).use { it.write(SubtitleAndSrtEngine.exportSrt(track, useTranslated).toByteArray()) }
                out.absolutePath
            }
        }
        res.onSuccess { _toast.value = "SRT saved: $it" }
            .onFailure { _toast.value = "SRT export failed: ${it.message}" }
    }

    fun translateSubtitles(targetLang: String) = viewModelScope.launch {
        val cur = _subtitleTrack.value
        if (cur.cues.isEmpty()) return@launch
        _isTranslating.value = true
        aiExpansion.translateSubtitles(cur.cues, targetLang)
            .onSuccess { map ->
                val updated = cur.copy(
                    language = targetLang,
                    cues = cur.cues.map { c -> c.copy(translatedText = map[c.index] ?: c.translatedText) }
                )
                updateSubtitleTrack(updated)
                _toast.value = "Translated ${map.size} cues to ${if (targetLang == "ro") "Romanian" else "English"}."
            }
            .onFailure { _toast.value = "Translation failed: ${it.message}" }
        _isTranslating.value = false
    }

    // ---- Batch Processing ----
    fun enqueueBatchImages(uris: List<Uri>, operation: String, targetValue: String) {
        val added = uris.map { uri ->
            BatchTaskItem(
                fileName = resolveFileName(uri),
                sourceUri = uri.toString(),
                operation = operation,
                targetValue = targetValue
            )
        }
        _batchItems.update { it + added }
        _toast.value = "Queued ${added.size} image(s) for $operation."
    }

    fun runBatchQueue() = viewModelScope.launch {
        _isBatchRunning.value = true
        val current = _batchItems.value
        val updated = current.toMutableList()
        for (i in updated.indices) {
            val item = updated[i]
            if (item.status != "READY") continue
            updated[i] = item.copy(status = "RUNNING")
            _batchItems.value = updated.toList()
            val res = BatchProcessorEngine.processBatchItem(app, item)
            updated[i] = res.fold(
                onSuccess = { path -> item.copy(status = "DONE", outputPath = path) },
                onFailure = { item.copy(status = "FAILED") }
            )
            _batchItems.value = updated.toList()
        }
        _isBatchRunning.value = false
        _toast.value = "Batch queue finished."
    }

    fun clearBatchQueue() { _batchItems.value = emptyList() }

    // ---- Render Manager Queue ----
    fun enqueueRenderJob(project: VyraProject, presetName: String, w: Int, h: Int, fps: Int, bitrateMbps: Int, alpha: Boolean) = viewModelScope.launch {
        val job = RenderJob(
            projectId = project.id,
            projectName = project.name,
            presetName = presetName,
            width = w,
            height = h,
            fps = fps,
            bitrateMbps = bitrateMbps,
            includeAlpha = alpha
        )
        repo.saveRenderJob(job)
        _toast.value = "Added \"${project.name}\" ($presetName) to Render Queue."
    }

    fun processRenderQueue(projects: List<VyraProject>) = viewModelScope.launch {
        val queued = renderJobs.value.filter { it.status == RenderJobStatus.QUEUED }
        for (job in queued) {
            val proj = projects.firstOrNull { it.id == job.projectId } ?: run {
                repo.saveRenderJob(job.copy(status = RenderJobStatus.FAILED, errorMessage = "Project missing"))
                continue
            }
            repo.saveRenderJob(job.copy(status = RenderJobStatus.RENDERING, progress = 0.05f))
            val result = ExportEngine.exportToMp4(
                context = app,
                project = proj,
                config = ExportConfig(width = job.width, height = job.height, fps = job.fps, bitrateMbps = job.bitrateMbps, codec = job.codec),
                onProgress = { p ->
                    viewModelScope.launch { repo.saveRenderJob(job.copy(status = RenderJobStatus.RENDERING, progress = p.progress)) }
                }
            )
            if (result.success) {
                repo.saveRenderJob(
                    job.copy(
                        status = RenderJobStatus.COMPLETED,
                        progress = 1f,
                        outputPath = result.filePath ?: result.outputUri?.toString(),
                        completedAtMs = System.currentTimeMillis()
                    )
                )
            } else {
                repo.saveRenderJob(
                    job.copy(status = RenderJobStatus.FAILED, errorMessage = result.errorMessage ?: "Export failed")
                )
            }
        }
    }

    fun retryRenderJob(job: RenderJob) = viewModelScope.launch {
        repo.saveRenderJob(job.copy(status = RenderJobStatus.QUEUED, progress = 0f, errorMessage = null))
    }

    fun deleteRenderJob(job: RenderJob) = viewModelScope.launch { repo.deleteRenderJob(job.id) }

    fun deleteRecording(rec: ScreenRecordingItem) = viewModelScope.launch { repo.deleteScreenRecording(rec.id) }

    // ---- Project Folders & Workspaces ----
    fun createFolder(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.saveFolder(ProjectFolder(name = name.trim()))
    }

    fun saveWorkspace(ws: WorkspaceConfig) = viewModelScope.launch {
        repo.saveWorkspace(ws)
        _toast.value = "Saved workspace: ${ws.name}"
    }

    // ---- AI Expansion (RO/EN Audit, Transitions, Reference Edit Plan, Footage Intel) ----
    fun runProjectAudit(project: VyraProject) = viewModelScope.launch {
        _isAiBusy.value = true
        aiExpansion.auditProject(project, _aiLanguage.value)
            .onSuccess { (summary, issues) ->
                _auditSummary.value = summary
                _auditIssues.value = issues
                _toast.value = "AI project audit complete (${issues.size} findings)."
            }
            .onFailure { _toast.value = "Audit failed: ${it.message}" }
        _isAiBusy.value = false
    }

    fun runTransitionDesigner(prompt: String, bpm: Int) = viewModelScope.launch {
        _isAiBusy.value = true
        aiExpansion.designTransition(prompt, bpm, _aiLanguage.value)
            .onSuccess {
                _lastTransition.value = it
                _toast.value = "Designed transition: ${it.name}"
            }
            .onFailure { _toast.value = "Transition design failed: ${it.message}" }
        _isAiBusy.value = false
    }

    fun runReferenceEditPlan(
        project: VyraProject,
        profile: StyleProfile,
        notes: String,
        onApplyPlan: (VyraProject, String) -> Unit
    ) = viewModelScope.launch {
        _isAiBusy.value = true
        aiExpansion.buildReferenceEditPlan(project, profile, _musicReport.value, notes, _aiLanguage.value)
            .onSuccess { plan ->
                val mutated = AiCommandExecutor.execute(project, plan)
                onApplyPlan(mutated, plan.assistantSummary)
                _toast.value = "Applied ${plan.commands.size} reference-matched edits."
            }
            .onFailure { _toast.value = "Reference edit failed: ${it.message}" }
        _isAiBusy.value = false
    }

    fun analyzeFootageAsset(asset: MediaAsset) = viewModelScope.launch {
        _isAiBusy.value = true
        val frame = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(asset.uriString)
                if (asset.mimeType.startsWith("video/")) {
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(app, uri)
                        r.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let {
                            Bitmap.createScaledBitmap(it, 320, 180, true)
                        }
                    } finally { runCatching { r.release() } }
                } else if (asset.mimeType.startsWith("image/")) {
                    app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.let {
                        Bitmap.createScaledBitmap(it, 320, 180, true)
                    }
                } else null
            }.getOrNull()
        }
        aiExpansion.analyzeFootageFrame(asset, frame)
            .onSuccess { res ->
                _footageReports.update { list -> (list.filterNot { it.assetId == res.assetId } + res) }
                _toast.value = "Analyzed ${asset.name}: ${res.qualityScore}/100 · ${res.category}"
            }
            .onFailure { _toast.value = "Footage analysis failed: ${it.message}" }
        _isAiBusy.value = false
    }

    private fun resolveFileName(uri: Uri): String {
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0).orEmpty().ifBlank { "asset" }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "asset"
    }
}
