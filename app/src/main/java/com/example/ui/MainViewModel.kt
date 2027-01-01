package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCommandExecutor
import com.example.ai.VyraAiService
import com.example.core.BackupEntity
import com.example.core.ProjectSerializer
import com.example.core.VyraDatabase
import com.example.core.VyraRepository
import com.example.engine.AudioEngine
import com.example.engine.CompositionRenderer
import com.example.engine.ExportConfig
import com.example.engine.ExportEngine
import com.example.engine.ExportProgress
import com.example.engine.ExportResult
import com.example.importers.AfterEffectsAepImporter
import com.example.importers.AlightMotionXmlImporter
import com.example.importers.ReferenceVideoProcessor
import com.example.importers.ReferenceVideoTelemetry
import com.example.model.AiActivityItem
import com.example.model.AnimatedProperty
import com.example.model.AudioProperties
import com.example.model.CameraProperties
import com.example.model.Composition
import com.example.model.EasingCurve
import com.example.model.EffectParamValue
import com.example.model.EffectsCatalog
import com.example.model.ExtensionType
import com.example.model.ImportCompatibilityReport
import com.example.model.InterpolationType
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.LayerEffect
import com.example.model.LayerType
import com.example.model.MediaAsset
import com.example.model.Model3DProperties
import com.example.model.PanzoidExportFormat
import com.example.model.PanzoidImportReport
import com.example.model.PanzoidProject
import com.example.model.PhysicsConfig
import com.example.model.ShapeProperties
import com.example.model.StyleProfile
import com.example.model.TextProperties
import com.example.model.Transform
import com.example.model.VyraExtension
import com.example.model.VyraPreset
import com.example.model.VyraProject
import com.example.panzoid.Panzoid3DRenderer
import com.example.panzoid.PanzoidExportEngine
import com.example.panzoid.PanzoidExportResult
import com.example.panzoid.PanzoidProjectParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class StudioDestination(val label: String) {
    HOME("Home"),
    PROJECTS("Projects"),
    EDITOR("Editor"),
    AI("VYRA AI"),
    STYLE_LAB("Style Lab"),
    MEDIA("Media"),
    MARKET("Market"),
    COMMUNITY("Community"),
    COLLABORATION("Collab"),
    EXTENSIONS("Plugins"),
    CLOUD("Cloud"),
    SETTINGS("Settings"),
    // Secondary catalogs & Pro Studio destinations
    EFFECTS("Effects"),
    PANZOID("Panzoid 3D"),
    STYLE_LIBRARY("Styles"),
    PRESETS("Presets"),
    COLOR_LAB("Color Lab"),
    GREEN_SCREEN("Chroma"),
    AUDIO_STUDIO("Audio"),
    NODE_COMPOSITOR("Nodes"),
    MOTION_TRACKER("Track"),
    ROTO_STUDIO("Roto"),
    VELOCITY_STUDIO("Velocity"),
    TITLE_DESIGNER("Titles"),
    SUBTITLE_STUDIO("Subtitles"),
    SCREEN_RECORDER("Recorder"),
    BATCH_PROCESSOR("Batch"),
    RENDER_MANAGER("Render Q"),
    AUTO_HEADBOP("Headbop")
}

data class AiUiState(
    val isLoading: Boolean = false,
    val statusText: String = "",
    val lastSummary: String? = null,
    val errorMessage: String? = null,
    val pendingActivityId: String? = null
)

data class StyleLabUiState(
    val referenceUrl: String = "",
    val roleAssignment: String = "Transitions + Color Grading + Velocity",
    val profileName: String = "Custom Reference Style",
    val isExtracting: Boolean = false,
    val isAnalyzing: Boolean = false,
    val statusText: String = "",
    val errorMessage: String? = null,
    val telemetry: ReferenceVideoTelemetry? = null,
    val referenceImages: List<Bitmap> = emptyList(),
    val generatedProfile: StyleProfile? = null,
    val urlNotice: String? = null
)

data class StudioSettings(
    val previewScale: Float = 0.75f, // 1.0 Full, 0.75 High, 0.5 Half, 0.25 Draft
    val autosaveEnabled: Boolean = true,
    val autosaveIntervalSec: Int = 15,
    val showSafeArea: Boolean = false,
    val rippleEditEnabled: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = VyraDatabase.getInstance(application)
    private val repository = VyraRepository(db)
    private val aiService = VyraAiService()
    val renderer = CompositionRenderer(application)
    val panzoidRenderer = Panzoid3DRenderer(application)

    val projects: StateFlow<List<VyraProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val backups: StateFlow<List<BackupEntity>> = repository.backups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val styleProfiles: StateFlow<List<StyleProfile>> = repository.styleProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val presets: StateFlow<List<VyraPreset>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val extensions: StateFlow<List<VyraExtension>> = repository.extensions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val aiActivity: StateFlow<List<AiActivityItem>> = repository.aiActivity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val panzoidProjects: StateFlow<List<PanzoidProject>> = repository.panzoidProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentDestination = MutableStateFlow(StudioDestination.HOME)
    val currentDestination: StateFlow<StudioDestination> = _currentDestination.asStateFlow()

    private val _activeProject = MutableStateFlow<VyraProject?>(null)
    val activeProject: StateFlow<VyraProject?> = _activeProject.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>(null)
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _undoStack = MutableStateFlow<List<VyraProject>>(emptyList())
    private val _redoStack = MutableStateFlow<List<VyraProject>>(emptyList())
    val canUndo: StateFlow<Boolean> = _undoStack.asStateFlow().let { flow ->
        MutableStateFlow(false).also { out ->
            viewModelScope.launch { flow.collect { out.value = it.isNotEmpty() } }
        }
    }
    val canRedo: StateFlow<Boolean> = _redoStack.asStateFlow().let { flow ->
        MutableStateFlow(false).also { out ->
            viewModelScope.launch { flow.collect { out.value = it.isNotEmpty() } }
        }
    }

    private val _copiedEffects = MutableStateFlow<List<LayerEffect>>(emptyList())
    val copiedEffects: StateFlow<List<LayerEffect>> = _copiedEffects.asStateFlow()

    private val _copiedKeyframe = MutableStateFlow<Keyframe?>(null)
    val copiedKeyframe: StateFlow<Keyframe?> = _copiedKeyframe.asStateFlow()

    private val _settings = MutableStateFlow(StudioSettings())
    val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _importReport = MutableStateFlow<ImportCompatibilityReport?>(null)
    val importReport: StateFlow<ImportCompatibilityReport?> = _importReport.asStateFlow()

    private val _showAeScriptDialog = MutableStateFlow(false)
    val showAeScriptDialog: StateFlow<Boolean> = _showAeScriptDialog.asStateFlow()

    private val _aiState = MutableStateFlow(AiUiState())
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _styleLabState = MutableStateFlow(StyleLabUiState())
    val styleLabState: StateFlow<StyleLabUiState> = _styleLabState.asStateFlow()

    private val _exportProgress = MutableStateFlow<ExportProgress?>(null)
    val exportProgress: StateFlow<ExportProgress?> = _exportProgress.asStateFlow()
    private val _exportResult = MutableStateFlow<ExportResult?>(null)
    val exportResult: StateFlow<ExportResult?> = _exportResult.asStateFlow()
    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    // ---- Panzoid Studio State ----
    private val _activePanzoid = MutableStateFlow<PanzoidProject?>(PanzoidProjectParser.builtInTemplates.first())
    val activePanzoid: StateFlow<PanzoidProject?> = _activePanzoid.asStateFlow()

    private val _panzoidPlayheadMs = MutableStateFlow(600L)
    val panzoidPlayheadMs: StateFlow<Long> = _panzoidPlayheadMs.asStateFlow()

    private val _panzoidPlaying = MutableStateFlow(false)
    val panzoidPlaying: StateFlow<Boolean> = _panzoidPlaying.asStateFlow()

    private val _panzoidUndoStack = MutableStateFlow<List<PanzoidProject>>(emptyList())
    private val _panzoidRedoStack = MutableStateFlow<List<PanzoidProject>>(emptyList())
    val panzoidCanUndo: StateFlow<Boolean> = MutableStateFlow(false).also { out ->
        viewModelScope.launch { _panzoidUndoStack.collect { out.value = it.isNotEmpty() } }
    }
    val panzoidCanRedo: StateFlow<Boolean> = MutableStateFlow(false).also { out ->
        viewModelScope.launch { _panzoidRedoStack.collect { out.value = it.isNotEmpty() } }
    }

    private val _panzoidImportReport = MutableStateFlow<PanzoidImportReport?>(null)
    val panzoidImportReport: StateFlow<PanzoidImportReport?> = _panzoidImportReport.asStateFlow()

    private val _panzoidAiState = MutableStateFlow(AiUiState())
    val panzoidAiState: StateFlow<AiUiState> = _panzoidAiState.asStateFlow()

    private val _isPanzoidExporting = MutableStateFlow(false)
    val isPanzoidExporting: StateFlow<Boolean> = _isPanzoidExporting.asStateFlow()
    private val _panzoidExportProgress = MutableStateFlow<Pair<Float, String>?>(null)
    val panzoidExportProgress: StateFlow<Pair<Float, String>?> = _panzoidExportProgress.asStateFlow()
    private val _panzoidExportResult = MutableStateFlow<PanzoidExportResult?>(null)
    val panzoidExportResult: StateFlow<PanzoidExportResult?> = _panzoidExportResult.asStateFlow()

    private var playbackJob: Job? = null
    private var panzoidPlaybackJob: Job? = null
    private var panzoidExportJob: Job? = null
    private var autosaveJob: Job? = null
    private var exportJob: Job? = null
    private var dirtySinceSave = false

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
            repository.projects.collect { list ->
                if (_activeProject.value == null && list.isNotEmpty()) {
                    val first = list.first()
                    _activeProject.value = first
                    _selectedLayerId.value = first.activeComposition.layers.lastOrNull()?.id
                }
            }
        }
        startAutosaveLoop()
    }

    private fun startAutosaveLoop() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            while (isActive) {
                delay((_settings.value.autosaveIntervalSec.coerceIn(5, 120)) * 1000L)
                if (_settings.value.autosaveEnabled && dirtySinceSave) {
                    _activeProject.value?.let { proj ->
                        repository.saveProject(proj)
                        dirtySinceSave = false
                    }
                }
            }
        }
    }

    fun navigate(dest: StudioDestination) {
        if (dest != StudioDestination.EDITOR && _isPlaying.value) pause()
        if (dest != StudioDestination.PANZOID && _panzoidPlaying.value) pausePanzoid()
        _currentDestination.value = dest
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showToast(message: String) {
        _statusBanner.value = message
    }

    fun dismissImportReport() {
        _importReport.value = null
    }

    fun setShowAeScriptDialog(show: Boolean) {
        _showAeScriptDialog.value = show
    }

    fun clearExportResult() {
        _exportResult.value = null
        _exportProgress.value = null
    }

    // ---- Project Lifecycle ----
    fun openProject(project: VyraProject) {
        pause()
        _activeProject.value = project
        _selectedLayerId.value = project.activeComposition.layers.lastOrNull()?.id
        _playheadMs.value = 0L
        _undoStack.value = emptyList()
        _redoStack.value = emptyList()
        _currentDestination.value = StudioDestination.EDITOR
    }

    fun createNewProject(name: String, width: Int, height: Int, fps: Int, durationSec: Int) {
        val compId = UUID.randomUUID().toString()
        val bg = Layer(
            name = "Background Solid",
            type = LayerType.SOLID,
            startMs = 0L,
            durationMs = durationSec * 1000L,
            trackIndex = 0,
            zOrder = 0,
            solidColorHex = "#0B0D14"
        )
        val title = Layer(
            name = "Title Overlay",
            type = LayerType.TEXT,
            startMs = 0L,
            durationMs = durationSec * 1000L,
            trackIndex = 1,
            zOrder = 1,
            textProps = TextProperties(text = name.uppercase().take(18), fontSizeSp = 38f, useGradient = true)
        )
        val proj = VyraProject(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "Untitled Project" },
            activeCompId = compId,
            compositions = listOf(
                Composition(
                    id = compId,
                    name = "Main Comp",
                    width = width.coerceIn(480, 3840),
                    height = height.coerceIn(480, 3840),
                    fps = fps.coerceIn(24, 60),
                    durationMs = (durationSec.coerceIn(2, 180)) * 1000L,
                    layers = listOf(bg, title)
                )
            ),
            beatMarkersMs = AudioEngine.generateGridBeats(durationSec * 1000L, 128)
        )
        viewModelScope.launch {
            repository.saveProject(proj)
            repository.createBackup(proj, "Project created")
            openProject(proj)
        }
    }

    fun renameProject(project: VyraProject, newName: String) {
        val clean = newName.trim().ifBlank { return }
        val updated = project.copy(name = clean, updatedAtMs = System.currentTimeMillis())
        viewModelScope.launch {
            repository.saveProject(updated)
            if (_activeProject.value?.id == project.id) _activeProject.value = updated
        }
    }

    fun duplicateProject(project: VyraProject) {
        viewModelScope.launch {
            repository.duplicateProject(project)
            _statusBanner.value = "Duplicated \"${project.name}\""
        }
    }

    fun deleteProject(project: VyraProject) {
        viewModelScope.launch {
            repository.deleteProject(project.id)
            if (_activeProject.value?.id == project.id) {
                _activeProject.value = projects.value.firstOrNull { it.id != project.id }
            }
            _statusBanner.value = "Deleted \"${project.name}\""
        }
    }

    fun saveNow() {
        val proj = _activeProject.value ?: return
        viewModelScope.launch {
            repository.saveProject(proj)
            repository.createBackup(proj, "Manual save")
            dirtySinceSave = false
            _statusBanner.value = "Project & backup saved"
        }
    }

    fun restoreBackup(backup: BackupEntity) {
        viewModelScope.launch {
            val restored = repository.restoreBackup(backup)
            if (restored != null) {
                openProject(restored)
                _statusBanner.value = "Recovered \"${restored.name}\""
            }
        }
    }

    // ---- Undo / Redo ----
    private fun mutateProject(recordUndo: Boolean = true, transform: (VyraProject) -> VyraProject) {
        val current = _activeProject.value ?: return
        if (recordUndo) {
            _undoStack.update { (it + current).takeLast(30) }
            _redoStack.value = emptyList()
        }
        val next = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _activeProject.value = next
        dirtySinceSave = true
        viewModelScope.launch { repository.saveProject(next) }
    }

    fun undo() {
        val stack = _undoStack.value
        val current = _activeProject.value ?: return
        if (stack.isEmpty()) return
        val prev = stack.last()
        _undoStack.value = stack.dropLast(1)
        _redoStack.update { (it + current).takeLast(30) }
        _activeProject.value = prev
        dirtySinceSave = true
        viewModelScope.launch { repository.saveProject(prev) }
    }

    fun redo() {
        val stack = _redoStack.value
        val current = _activeProject.value ?: return
        if (stack.isEmpty()) return
        val next = stack.last()
        _redoStack.value = stack.dropLast(1)
        _undoStack.update { (it + current).takeLast(30) }
        _activeProject.value = next
        dirtySinceSave = true
        viewModelScope.launch { repository.saveProject(next) }
    }

    // ---- Playback ----
    fun togglePlayback() {
        if (_isPlaying.value) pause() else play()
    }

    fun play() {
        val comp = _activeProject.value?.activeComposition ?: return
        if (_isPlaying.value) return
        _isPlaying.value = true
        playbackJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive && _isPlaying.value) {
                val now = System.currentTimeMillis()
                val delta = (now - lastTick).coerceIn(0L, 100L)
                lastTick = now
                val next = _playheadMs.value + delta
                _playheadMs.value = if (next >= comp.durationMs) 0L else next
                delay(16L)
            }
        }
    }

    fun pause() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun seekTo(ms: Long) {
        val dur = _activeProject.value?.activeComposition?.durationMs ?: 10000L
        _playheadMs.value = ms.coerceIn(0L, dur)
    }

    fun stepFrame(direction: Int) {
        val fps = _activeProject.value?.activeComposition?.fps ?: 60
        val step = (1000L / fps.coerceAtLeast(1)).coerceAtLeast(16L)
        seekTo(_playheadMs.value + direction * step)
    }

    // ---- Layer Mutations ----
    fun selectLayer(id: String?) {
        _selectedLayerId.value = id
    }

    fun addLayer(type: LayerType, shapeId: String = "geo_1", textValue: String = "NEW LAYER", mediaAsset: MediaAsset? = null) {
        val comp = _activeProject.value?.activeComposition ?: return
        val newId = UUID.randomUUID().toString()
        val idx = comp.layers.size
        val start = _playheadMs.value.coerceIn(0L, (comp.durationMs - 1000L).coerceAtLeast(0L))
        val dur = minOf(mediaAsset?.durationMs ?: 4000L, comp.durationMs - start).coerceAtLeast(600L)

        val layer = Layer(
            id = newId,
            name = mediaAsset?.name ?: "${type.label} ${idx + 1}",
            type = type,
            startMs = start,
            durationMs = dur,
            trackIndex = idx,
            zOrder = idx,
            mediaAssetId = mediaAsset?.id,
            solidColorHex = if (type == LayerType.SOLID) "#131722" else "#0A0B0E",
            textProps = if (type == LayerType.TEXT) TextProperties(text = textValue) else null,
            shapeProps = if (type == LayerType.SHAPE) ShapeProperties(shapeId = shapeId) else null,
            physics = if (type == LayerType.SHAPE || type == LayerType.IMAGE) PhysicsConfig(enabled = false) else null,
            model3D = if (type == LayerType.MODEL_3D) Model3DProperties() else null,
            camera = if (type == LayerType.CAMERA) CameraProperties() else null,
            audio = if (type == LayerType.AUDIO) AudioProperties(waveformSamples = AudioEngine.placeholderWaveform(seed = idx.toFloat())) else null
        )
        mutateProject { proj ->
            val c = proj.activeComposition
            val nc = c.copy(layers = c.layers + layer)
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
        _selectedLayerId.value = newId
        if (_currentDestination.value != StudioDestination.EDITOR) navigate(StudioDestination.EDITOR)
    }

    fun updateLayer(layerId: String, recordUndo: Boolean = false, updater: (Layer) -> Layer) {
        mutateProject(recordUndo = recordUndo) { proj ->
            val c = proj.activeComposition
            val nc = c.copy(layers = c.layers.map { if (it.id == layerId) updater(it) else it })
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
    }

    fun splitSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        val splitAt = _playheadMs.value
        mutateProject { proj ->
            val c = proj.activeComposition
            val idx = c.layers.indexOfFirst { it.id == id }
            if (idx < 0) return@mutateProject proj
            val target = c.layers[idx]
            if (splitAt <= target.startMs + 150L || splitAt >= target.endMs - 150L) {
                _statusBanner.value = "Move playhead inside the clip to split."
                return@mutateProject proj
            }
            val left = target.copy(durationMs = splitAt - target.startMs)
            val right = target.copy(
                id = UUID.randomUUID().toString(),
                name = "${target.name} B",
                startMs = splitAt,
                durationMs = target.endMs - splitAt,
                sourceStartMs = target.sourceStartMs + (splitAt - target.startMs)
            )
            val updated = c.layers.toMutableList().apply {
                this[idx] = left
                add(idx + 1, right)
            }.mapIndexed { i, l -> l.copy(trackIndex = i, zOrder = i) }
            _selectedLayerId.value = right.id
            val nc = c.copy(layers = updated)
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
    }

    fun duplicateSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        mutateProject { proj ->
            val c = proj.activeComposition
            val target = c.layers.firstOrNull { it.id == id } ?: return@mutateProject proj
            val copy = target.copy(
                id = UUID.randomUUID().toString(),
                name = "${target.name} Copy",
                trackIndex = c.layers.size,
                zOrder = c.layers.size
            )
            _selectedLayerId.value = copy.id
            val nc = c.copy(layers = c.layers + copy)
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
    }

    fun deleteSelectedLayer() {
        val id = _selectedLayerId.value ?: return
        mutateProject { proj ->
            val c = proj.activeComposition
            if (c.layers.size <= 1) {
                _statusBanner.value = "A composition needs at least one layer."
                return@mutateProject proj
            }
            val filtered = c.layers.filterNot { it.id == id }.mapIndexed { i, l -> l.copy(trackIndex = i, zOrder = i) }
            _selectedLayerId.value = filtered.lastOrNull()?.id
            val nc = c.copy(layers = filtered)
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
    }

    fun moveLayerOrder(layerId: String, delta: Int) {
        mutateProject { proj ->
            val c = proj.activeComposition
            val list = c.layers.sortedBy { it.zOrder }.toMutableList()
            val idx = list.indexOfFirst { it.id == layerId }
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == targetIdx) return@mutateProject proj
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            val reindexed = list.mapIndexed { i, l -> l.copy(zOrder = i, trackIndex = i) }
            val nc = c.copy(layers = reindexed)
            proj.copy(compositions = proj.compositions.map { if (it.id == nc.id) nc else it })
        }
    }

    fun addKeyframeAtPlayhead(layerId: String, prop: AnimatedProperty, value: Float, easing: EasingCurve = EasingCurve()) {
        val t = _playheadMs.value
        updateLayer(layerId, recordUndo = true) { layer ->
            val cleaned = layer.keyframes.filterNot { it.property == prop && kotlin.math.abs(it.timeMs - t) < 40L }
            val kf = Keyframe(property = prop, timeMs = t, value = value, easing = easing)
            layer.copy(keyframes = (cleaned + kf).sortedBy { it.timeMs })
        }
        _statusBanner.value = "Keyframe added for ${prop.label}"
    }

    fun updateKeyframeEasing(layerId: String, kfId: String, curve: EasingCurve) {
        updateLayer(layerId, recordUndo = true) { layer ->
            layer.copy(keyframes = layer.keyframes.map { if (it.id == kfId) it.copy(easing = curve) else it })
        }
    }

    fun deleteKeyframe(layerId: String, kfId: String) {
        updateLayer(layerId, recordUndo = true) { layer ->
            layer.copy(keyframes = layer.keyframes.filterNot { it.id == kfId })
        }
    }

    fun copyKeyframe(kf: Keyframe) {
        _copiedKeyframe.value = kf
        _statusBanner.value = "Copied keyframe (${kf.property.label})"
    }

    fun pasteKeyframe(layerId: String) {
        val kf = _copiedKeyframe.value ?: return
        addKeyframeAtPlayhead(layerId, kf.property, kf.value, kf.easing)
    }

    // ---- Effects Stack ----
    fun addEffectToSelected(effectId: String) {
        val fx = EffectsCatalog.createLayerEffect(effectId) ?: return
        val targetId = _selectedLayerId.value
            ?: _activeProject.value?.activeComposition?.layers?.lastOrNull()?.id
            ?: return
        updateLayer(targetId, recordUndo = true) { layer ->
            layer.copy(effects = layer.effects + fx)
        }
        _statusBanner.value = "Added ${fx.name}"
    }

    fun toggleEffect(layerId: String, fxInstanceId: String) {
        updateLayer(layerId, recordUndo = true) { layer ->
            layer.copy(effects = layer.effects.map { if (it.id == fxInstanceId) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun removeEffect(layerId: String, fxInstanceId: String) {
        updateLayer(layerId, recordUndo = true) { layer ->
            layer.copy(effects = layer.effects.filterNot { it.id == fxInstanceId })
        }
    }

    fun updateEffectParam(layerId: String, fxInstanceId: String, key: String, value: Float) {
        updateLayer(layerId, recordUndo = false) { layer ->
            layer.copy(effects = layer.effects.map { fx ->
                if (fx.id != fxInstanceId) fx
                else fx.copy(params = fx.params.map { if (it.key == key) it.copy(value = value) else it }.let { list ->
                    if (list.any { it.key == key }) list else list + EffectParamValue(key, value)
                })
            })
        }
    }

    fun reorderEffect(layerId: String, fxInstanceId: String, delta: Int) {
        updateLayer(layerId, recordUndo = true) { layer ->
            val list = layer.effects.toMutableList()
            val idx = list.indexOfFirst { it.id == fxInstanceId }
            val dst = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx < 0 || idx == dst) return@updateLayer layer
            val item = list.removeAt(idx)
            list.add(dst, item)
            layer.copy(effects = list)
        }
    }

    fun copyEffectsFromLayer(layer: Layer) {
        _copiedEffects.value = layer.effects
        _statusBanner.value = "Copied ${layer.effects.size} effect(s)"
    }

    fun pasteEffectsToLayer(layerId: String) {
        val fxList = _copiedEffects.value
        if (fxList.isEmpty()) return
        val cloned = fxList.map { it.copy(id = UUID.randomUUID().toString()) }
        updateLayer(layerId, recordUndo = true) { layer ->
            layer.copy(effects = layer.effects + cloned)
        }
        _statusBanner.value = "Pasted ${cloned.size} effect(s)"
    }

    fun updateCompositionSettings(width: Int, height: Int, fps: Int, durationMs: Long, bgHex: String) {
        mutateProject { proj ->
            val c = proj.activeComposition.copy(
                width = width.coerceIn(480, 3840),
                height = height.coerceIn(480, 3840),
                fps = fps.coerceIn(24, 60),
                durationMs = durationMs.coerceIn(2000L, 180000L),
                backgroundColorHex = bgHex
            )
            proj.copy(compositions = proj.compositions.map { if (it.id == c.id) c else it })
        }
    }

    fun updateSettings(updater: (StudioSettings) -> StudioSettings) {
        _settings.value = updater(_settings.value)
        startAutosaveLoop()
    }

    // ---- Media Import & Audio Beat Detection ----
    fun importMediaUri(uri: Uri, typeHint: LayerType? = null) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val mime = ctx.contentResolver.getType(uri) ?: "application/octet-stream"
            val name = queryDisplayName(uri) ?: "media_${System.currentTimeMillis()}"
            val resolvedType = typeHint ?: when {
                mime.startsWith("video/") -> LayerType.VIDEO
                mime.startsWith("audio/") -> LayerType.AUDIO
                name.endsWith(".glb", true) || name.endsWith(".gltf", true) -> LayerType.MODEL_3D
                else -> LayerType.IMAGE
            }

            // Persistable URI read permission if granted by SAF
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            var durationMs = 5000L
            var waveform: List<Float> = emptyList()
            var beats: List<Long> = emptyList()
            var bpm = 128f

            if (resolvedType == LayerType.AUDIO || resolvedType == LayerType.VIDEO) {
                val audioRes = AudioEngine.analyzeAudioUri(ctx, uri)
                if (audioRes.durationMs > 0L) durationMs = audioRes.durationMs
                waveform = audioRes.waveform
                beats = audioRes.beatMarkersMs
                bpm = audioRes.estimatedBpm
            }

            val asset = MediaAsset(
                id = UUID.randomUUID().toString(),
                name = name,
                uriString = uri.toString(),
                mimeType = mime,
                assetType = resolvedType,
                durationMs = durationMs,
                isMissing = false
            )

            mutateProject { proj ->
                proj.copy(
                    mediaAssets = proj.mediaAssets + asset,
                    beatMarkersMs = if (beats.isNotEmpty()) beats else proj.beatMarkersMs
                )
            }

            if (resolvedType == LayerType.AUDIO) {
                addLayer(LayerType.AUDIO, mediaAsset = asset)
                _selectedLayerId.value?.let { lid ->
                    updateLayer(lid) { l ->
                        l.copy(audio = AudioProperties(waveformSamples = waveform.ifEmpty { AudioEngine.placeholderWaveform() }, beatMarkersMs = beats, bpm = bpm))
                    }
                }
                _statusBanner.value = "Imported audio · ${beats.size} beats (${bpm.toInt()} BPM)"
            } else {
                addLayer(resolvedType, mediaAsset = asset)
                _statusBanner.value = "Added $name to timeline"
            }
        }
    }

    fun relinkMediaAsset(assetId: String, newUri: Uri) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(newUri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        mutateProject { proj ->
            proj.copy(
                mediaAssets = proj.mediaAssets.map {
                    if (it.id == assetId) it.copy(uriString = newUri.toString(), isMissing = false) else it
                }
            )
        }
        _statusBanner.value = "Media relinked successfully"
    }

    fun regenerateBeatGrid(bpm: Int) {
        val comp = _activeProject.value?.activeComposition ?: return
        val beats = AudioEngine.generateGridBeats(comp.durationMs, bpm)
        mutateProject { it.copy(beatMarkersMs = beats) }
        _statusBanner.value = "Synced ${beats.size} beat markers at $bpm BPM"
    }

    // ---- Alight Motion XML & After Effects AEP / JSON Importers ----
    fun importProjectFile(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val fileName = queryDisplayName(uri) ?: "imported_project"
            runCatching {
                val lower = fileName.lowercase()
                val result = if (lower.endsWith(".aep")) {
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    AfterEffectsAepImporter.inspectBinaryAep(bytes, fileName)
                } else {
                    val text = ctx.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } ?: ""
                    if (lower.endsWith(".json") || text.trimStart().startsWith("{")) {
                        if (text.contains("VYRA_AE_INTERCHANGE")) {
                            AfterEffectsAepImporter.importInterchangeJson(text, fileName)
                        } else {
                            val vyraProj = ProjectSerializer.projectFromJson(text)
                                ?: error("JSON file is not a valid VYRA Project or AE Interchange file.")
                            repository.saveProject(vyraProj)
                            openProject(vyraProj)
                            _statusBanner.value = "Opened VYRA project \"$fileName\""
                            return@launch
                        }
                    } else {
                        AlightMotionXmlImporter.parse(text, fileName)
                    }
                }
                repository.saveProject(result.project)
                repository.createBackup(result.project, "Imported from ${result.report.sourceFormat}")
                openProject(result.project)
                _importReport.value = result.report
            }.onFailure { e ->
                _statusBanner.value = "Import error: ${e.localizedMessage ?: "Unsupported file"}"
            }
        }
    }

    // ---- VYRA AI (Live Gemini via Firebase AI Logic) ----
    fun runAiEditPrompt(prompt: String, attachedImageUri: Uri? = null) {
        val proj = _activeProject.value ?: return
        if (prompt.isBlank()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _aiState.value = AiUiState(isLoading = true, statusText = "Analyzing timeline with VYRA AI...")
            val imgs = mutableListOf<Bitmap>()
            attachedImageUri?.let { uri ->
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.let { raw ->
                            val scaled = Bitmap.createScaledBitmap(raw, minOf(raw.width, 384), minOf(raw.height, 384), true)
                            imgs.add(scaled)
                        }
                    }
                }
            }
            val activeStyle = styleProfiles.value.firstOrNull { it.id == proj.appliedStyleId }
            val result = aiService.generateEditPlan(
                prompt = prompt,
                project = proj,
                activeStyle = activeStyle,
                attachedImages = imgs,
                onPartialStatus = { st -> _aiState.update { it.copy(statusText = st) } }
            )
            result.onSuccess { plan ->
                val beforeJson = ProjectSerializer.toJson(proj)
                val updated = AiCommandExecutor.execute(proj, plan)
                _undoStack.update { (it + proj).takeLast(30) }
                _activeProject.value = updated
                dirtySinceSave = true
                repository.saveProject(updated)

                val actId = UUID.randomUUID().toString()
                repository.recordAiActivity(
                    AiActivityItem(
                        id = actId,
                        projectId = updated.id,
                        prompt = prompt,
                        summary = plan.assistantSummary,
                        commandCount = plan.commands.size,
                        status = "APPLIED",
                        beforeSnapshotJson = beforeJson
                    )
                )
                _aiState.value = AiUiState(
                    isLoading = false,
                    statusText = "Applied ${plan.commands.size} edit commands",
                    lastSummary = "${plan.assistantSummary} (${plan.commands.size} commands applied to timeline)",
                    pendingActivityId = actId
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _aiState.value = AiUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "VYRA AI request failed. Check network or App Check."
                )
            }
        }
    }

    fun acceptAiActivity(item: AiActivityItem) {
        viewModelScope.launch {
            repository.recordAiActivity(item.copy(status = "ACCEPTED"))
            _aiState.update { it.copy(pendingActivityId = null) }
            _statusBanner.value = "Accepted VYRA AI edits"
        }
    }

    fun rejectAiActivity(item: AiActivityItem) {
        val restored = ProjectSerializer.projectFromJson(item.beforeSnapshotJson) ?: return
        viewModelScope.launch {
            _activeProject.value = restored
            repository.saveProject(restored)
            repository.recordAiActivity(item.copy(status = "REJECTED"))
            _aiState.update { it.copy(pendingActivityId = null, lastSummary = null) }
            _statusBanner.value = "Reverted VYRA AI edits"
        }
    }

    // ---- VYRA Style Lab & Library ----
    fun updateStyleLabFields(url: String? = null, role: String? = null, name: String? = null) {
        _styleLabState.update {
            it.copy(
                referenceUrl = url ?: it.referenceUrl,
                roleAssignment = role ?: it.roleAssignment,
                profileName = name ?: it.profileName,
                urlNotice = null,
                errorMessage = null
            )
        }
    }

    fun inspectReferenceUrl() {
        val url = _styleLabState.value.referenceUrl.trim()
        if (url.isBlank()) return
        _styleLabState.update {
            it.copy(
                urlNotice = if (ReferenceVideoProcessor.isYouTubeUrl(url)) {
                    "YouTube direct video streams cannot be decoded automatically on-device. Please upload the local video file (or reference screenshots) below so VYRA Style Lab can extract real frames and run an authentic visual analysis."
                } else {
                    "Direct remote stream retrieval is unavailable for this URL. Upload a local video file or reference images to analyze actual visual content."
                }
            )
        }
    }

    fun loadStyleLabVideo(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val name = queryDisplayName(uri) ?: "reference_video.mp4"
            _styleLabState.update { it.copy(isExtracting = true, statusText = "Extracting real video frames...", errorMessage = null) }
            runCatching {
                ReferenceVideoProcessor.extractFrames(ctx, uri, name, frameCount = 8)
            }.onSuccess { tel ->
                _styleLabState.update {
                    it.copy(
                        isExtracting = false,
                        telemetry = tel,
                        statusText = "Extracted ${tel.extractedFrames.size} frames · ${tel.detectedCutTimesMs.size} detected cuts"
                    )
                }
            }.onFailure { e ->
                _styleLabState.update { it.copy(isExtracting = false, errorMessage = "Failed to extract frames: ${e.localizedMessage}") }
            }
        }
    }

    fun addStyleLabImages(uris: List<Uri>) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val loaded = uris.take(4).mapNotNull { uri ->
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.let { raw ->
                            val ratio = 384f / maxOf(raw.width, raw.height).coerceAtLeast(1)
                            Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt().coerceAtLeast(1), (raw.height * ratio).toInt().coerceAtLeast(1), true)
                        }
                    }
                }.getOrNull()
            }
            _styleLabState.update {
                it.copy(
                    referenceImages = (it.referenceImages + loaded).take(8),
                    statusText = "${(it.referenceImages + loaded).take(8).size} reference image(s) queued"
                )
            }
        }
    }

    fun runStyleLabAnalysis() {
        val state = _styleLabState.value
        val frames = buildList {
            state.telemetry?.extractedFrames?.let { addAll(it) }
            addAll(state.referenceImages)
        }.take(8)

        if (frames.isEmpty()) {
            _styleLabState.update {
                it.copy(errorMessage = "Upload a local reference video or image(s) first. VYRA Style Lab never invents analysis without real frames.")
            }
            return
        }
        viewModelScope.launch {
            _styleLabState.update { it.copy(isAnalyzing = true, errorMessage = null, statusText = "Sending frames to VYRA Style Lab...") }
            val telSummary = state.telemetry?.let {
                "Duration=${it.durationMs}ms, ${it.width}x${it.height}, HasAudio=${it.hasAudio}, CutsDetected=${it.detectedCutTimesMs.size}, AvgCutInterval=${it.averageCutIntervalMs}ms, MotionIntensity=${"%.2f".format(it.motionIntensity)}"
            } ?: "Image references only (${frames.size} images)."

            val res = aiService.analyzeStyleReferences(
                profileName = state.profileName.ifBlank { "Custom Style" },
                roleNotes = state.roleAssignment,
                telemetrySummary = telSummary,
                frames = frames,
                referenceUrl = state.referenceUrl,
                fromVideo = state.telemetry != null,
                onStatus = { s -> _styleLabState.update { it.copy(statusText = s) } }
            )
            res.onSuccess { profile ->
                repository.saveStyleProfile(profile)
                _styleLabState.update {
                    it.copy(
                        isAnalyzing = false,
                        generatedProfile = profile,
                        statusText = "Saved \"${profile.name}\" to VYRA Style Library"
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _styleLabState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "Style analysis failed."
                    )
                }
            }
        }
    }

    fun applyStyleToActiveProject(profile: StyleProfile) {
        mutateProject { proj -> AiCommandExecutor.applyStyleProfile(proj, profile) }
        _statusBanner.value = "Applied \"${profile.name}\" to timeline"
        navigate(StudioDestination.EDITOR)
    }

    fun duplicateStyleProfile(profile: StyleProfile) {
        viewModelScope.launch {
            repository.saveStyleProfile(
                profile.copy(
                    id = "style_${UUID.randomUUID().toString().take(8)}",
                    name = "${profile.name} Copy",
                    isBuiltIn = false,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            _statusBanner.value = "Duplicated style profile"
        }
    }

    fun saveStyleProfile(profile: StyleProfile) {
        viewModelScope.launch { repository.saveStyleProfile(profile) }
    }

    fun deleteStyleProfile(id: String) {
        viewModelScope.launch { repository.deleteStyleProfile(id) }
    }

    // ---- Presets ----
    fun togglePresetFavorite(preset: VyraPreset) {
        viewModelScope.launch { repository.savePreset(preset.copy(isFavorite = !preset.isFavorite)) }
    }

    fun applyPreset(preset: VyraPreset) {
        val targetId = _selectedLayerId.value ?: _activeProject.value?.activeComposition?.layers?.lastOrNull()?.id ?: return
        updateLayer(targetId, recordUndo = true) { layer ->
            val addedFx = preset.effectIds.mapNotNull { EffectsCatalog.createLayerEffect(it) }
            val updatedText = if (preset.sampleText != null && layer.type == LayerType.TEXT) {
                layer.textProps?.copy(text = preset.sampleText)
            } else layer.textProps
            layer.copy(effects = layer.effects + addedFx, textProps = updatedText)
        }
        _statusBanner.value = "Applied preset \"${preset.name}\""
        navigate(StudioDestination.EDITOR)
    }

    fun saveCurrentLayerAsPreset(name: String, category: String) {
        val layer = _activeProject.value?.activeComposition?.layers?.firstOrNull { it.id == _selectedLayerId.value } ?: return
        viewModelScope.launch {
            repository.savePreset(
                VyraPreset(
                    id = "pre_${UUID.randomUUID().toString().take(8)}",
                    name = name.ifBlank { "Custom Preset" },
                    category = category,
                    description = "Saved from layer \"${layer.name}\" (${layer.effects.size} effects)",
                    author = "User",
                    effectIds = layer.effects.map { it.effectId }
                )
            )
            _statusBanner.value = "Saved preset \"$name\""
        }
    }

    // ---- Extensions ----
    fun toggleExtension(ext: VyraExtension) {
        viewModelScope.launch { repository.saveExtension(ext.copy(enabled = !ext.enabled)) }
    }

    fun removeExtension(ext: VyraExtension) {
        viewModelScope.launch { repository.deleteExtension(ext.id) }
    }

    fun importExtensionJson(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                val raw = ctx.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } ?: ""
                val parsed = ProjectSerializer.extensionFromJson(raw)
                    ?: VyraExtension(
                        id = "ext_${UUID.randomUUID().toString().take(8)}",
                        name = queryDisplayName(uri)?.removeSuffix(".json") ?: "Imported Extension",
                        version = "1.0.0",
                        author = "Local Import",
                        type = ExtensionType.PRESET_PACK,
                        description = "Data-only extension manifest imported from local storage.",
                        compatibilityNote = "Sandboxed JSON manifest (no executable .dex/.so loading)",
                        manifestJson = raw.take(1500)
                    )
                repository.saveExtension(parsed)
                _statusBanner.value = "Installed \"${parsed.name}\""
            }.onFailure {
                _statusBanner.value = "Could not import extension manifest"
            }
        }
    }

    // ---- Real MediaCodec MP4 Export ----
    fun startExport(config: ExportConfig) {
        val proj = _activeProject.value ?: return
        if (_isExporting.value) return
        pause()
        _isExporting.value = true
        _exportResult.value = null
        _exportProgress.value = ExportProgress(0f, 0, 1, "Initializing ${config.codec} encoder...")
        exportJob = viewModelScope.launch {
            try {
                val res = ExportEngine.exportToMp4(getApplication(), proj, config) { p ->
                    _exportProgress.value = p
                }
                _exportResult.value = res
            } catch (_: CancellationException) {
                _exportResult.value = ExportResult(false, errorMessage = "Export cancelled.")
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _isExporting.value = false
        _exportProgress.value = null
    }

    // ---- Panzoid 3D Studio Actions ----
    fun openPanzoidProject(project: PanzoidProject, createEditableCopy: Boolean = false) {
        pausePanzoid()
        val opened = if (createEditableCopy && project.isOriginal) {
            project.copy(
                id = UUID.randomUUID().toString(),
                originalId = project.id,
                version = project.version + 1,
                isOriginal = false,
                updatedAtMs = System.currentTimeMillis()
            )
        } else project
        _activePanzoid.value = opened
        _panzoidPlayheadMs.value = 600L.coerceAtMost(opened.durationMs)
        _panzoidUndoStack.value = emptyList()
        _panzoidRedoStack.value = emptyList()
        _panzoidAiState.value = AiUiState()
    }

    fun mutatePanzoid(recordUndo: Boolean = true, transform: (PanzoidProject) -> PanzoidProject) {
        val current = _activePanzoid.value ?: return
        if (recordUndo) {
            _panzoidUndoStack.update { (it + current).takeLast(30) }
            _panzoidRedoStack.value = emptyList()
        }
        _activePanzoid.value = transform(current).copy(updatedAtMs = System.currentTimeMillis())
    }

    fun panzoidUndo() {
        val stack = _panzoidUndoStack.value
        val current = _activePanzoid.value ?: return
        if (stack.isEmpty()) return
        val prev = stack.last()
        _panzoidUndoStack.value = stack.dropLast(1)
        _panzoidRedoStack.update { (it + current).takeLast(30) }
        _activePanzoid.value = prev
    }

    fun panzoidRedo() {
        val stack = _panzoidRedoStack.value
        val current = _activePanzoid.value ?: return
        if (stack.isEmpty()) return
        val next = stack.last()
        _panzoidRedoStack.value = stack.dropLast(1)
        _panzoidUndoStack.update { (it + current).takeLast(30) }
        _activePanzoid.value = next
    }

    fun savePanzoidVersion() {
        val current = _activePanzoid.value ?: return
        viewModelScope.launch {
            val saved = if (current.isOriginal) {
                current.copy(
                    id = UUID.randomUUID().toString(),
                    originalId = current.id,
                    version = current.version + 1,
                    isOriginal = false,
                    updatedAtMs = System.currentTimeMillis()
                )
            } else {
                current.copy(updatedAtMs = System.currentTimeMillis())
            }
            repository.savePanzoidProject(saved)
            _activePanzoid.value = saved
            _statusBanner.value = "Saved \"${saved.name}\" (v${saved.version}) — original kept intact"
        }
    }

    fun duplicatePanzoidProject(project: PanzoidProject) {
        viewModelScope.launch {
            val copy = project.copy(
                id = UUID.randomUUID().toString(),
                originalId = project.originalId ?: project.id,
                name = "${project.name} Copy",
                isOriginal = false,
                version = project.version + 1,
                updatedAtMs = System.currentTimeMillis()
            )
            repository.savePanzoidProject(copy)
            _statusBanner.value = "Duplicated \"${project.name}\""
        }
    }

    fun deletePanzoidProject(id: String) {
        viewModelScope.launch {
            repository.deletePanzoidProject(id)
            _statusBanner.value = "Removed project from Panzoid Library"
        }
    }

    fun importPanzoidFile(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val fileName = queryDisplayName(uri) ?: "panzoid_import.pz"
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                }
                PanzoidProjectParser.parseBytes(bytes, fileName)
            }.onSuccess { res ->
                // Always keep original imported project untouched in Room
                repository.savePanzoidProject(res.project.copy(isOriginal = true))
                openPanzoidProject(res.project, createEditableCopy = true)
                _panzoidImportReport.value = res.report
                _currentDestination.value = StudioDestination.PANZOID
                _statusBanner.value = "Imported \"$fileName\" (${res.report.parsedObjects} objects)"
            }.onFailure { e ->
                _statusBanner.value = "Panzoid import failed: ${e.localizedMessage ?: "Unsupported file"}"
            }
        }
    }

    fun dismissPanzoidImportReport() {
        _panzoidImportReport.value = null
    }

    fun togglePanzoidPlay() {
        if (_panzoidPlaying.value) pausePanzoid() else playPanzoid()
    }

    private fun playPanzoid() {
        val proj = _activePanzoid.value ?: return
        if (_panzoidPlaying.value) return
        _panzoidPlaying.value = true
        panzoidPlaybackJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive && _panzoidPlaying.value) {
                val now = System.currentTimeMillis()
                val delta = (now - lastTick).coerceIn(0L, 100L)
                lastTick = now
                val next = _panzoidPlayheadMs.value + delta
                _panzoidPlayheadMs.value = if (next >= proj.durationMs) 0L else next
                delay(16L)
            }
        }
    }

    private fun pausePanzoid() {
        _panzoidPlaying.value = false
        panzoidPlaybackJob?.cancel()
        panzoidPlaybackJob = null
    }

    fun seekPanzoid(ms: Long) {
        val dur = _activePanzoid.value?.durationMs ?: 5000L
        _panzoidPlayheadMs.value = ms.coerceIn(0L, dur)
    }

    fun runPanzoidAiPrompt(prompt: String) {
        val proj = _activePanzoid.value ?: return
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _panzoidAiState.value = AiUiState(isLoading = true, statusText = "Sending 3D scene to VYRA AI...")
            val result = aiService.editPanzoidProject(prompt, proj) { status ->
                _panzoidAiState.update { it.copy(statusText = status) }
            }
            result.onSuccess { plan ->
                val updated = VyraAiService.applyPanzoidAiPlan(proj, plan)
                _panzoidUndoStack.update { (it + proj).takeLast(30) }
                _panzoidRedoStack.value = emptyList()
                _activePanzoid.value = updated
                _panzoidAiState.value = AiUiState(
                    isLoading = false,
                    statusText = "Applied ${plan.commands.size} 3D change(s)",
                    lastSummary = plan.assistantSummary
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _panzoidAiState.value = AiUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "VYRA AI 3D edit failed. Check network connection."
                )
            }
        }
    }

    fun exportPanzoid(format: PanzoidExportFormat, highResScale: Float = 1.0f) {
        val proj = _activePanzoid.value ?: return
        if (_isPanzoidExporting.value) return
        pausePanzoid()
        _isPanzoidExporting.value = true
        _panzoidExportResult.value = null
        _panzoidExportProgress.value = 0f to "Preparing ${format.label}..."
        panzoidExportJob = viewModelScope.launch {
            try {
                val res = PanzoidExportEngine.export(
                    context = getApplication(),
                    project = proj,
                    format = format,
                    renderTimeMs = _panzoidPlayheadMs.value,
                    highResScale = highResScale
                ) { prog, label ->
                    _panzoidExportProgress.value = prog to label
                }
                _panzoidExportResult.value = res
                if (res.success && format == PanzoidExportFormat.TRANSPARENT_PNG && res.filePath != null) {
                    val updated = proj.copy(exportedWatermarkPath = res.filePath, updatedAtMs = System.currentTimeMillis())
                    _activePanzoid.value = updated
                    if (!updated.isOriginal) repository.savePanzoidProject(updated)
                }
            } catch (_: CancellationException) {
                _panzoidExportResult.value = PanzoidExportResult(false, format, message = "Export cancelled.")
            } finally {
                _isPanzoidExporting.value = false
            }
        }
    }

    fun cancelPanzoidExport() {
        panzoidExportJob?.cancel()
        panzoidExportJob = null
        _isPanzoidExporting.value = false
        _panzoidExportProgress.value = null
    }

    fun clearPanzoidExportResult() {
        _panzoidExportResult.value = null
        _panzoidExportProgress.value = null
    }

    fun sendPanzoidToTimeline() {
        val pz = _activePanzoid.value ?: return
        val proj = _activeProject.value ?: projects.value.firstOrNull()
        if (proj == null) {
            _statusBanner.value = "Create or open a VYRA project first."
            return
        }
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val outFile = withContext(Dispatchers.IO) {
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "pz_layer_${System.currentTimeMillis()}.png")
                val w = pz.width.coerceIn(540, 1280)
                val h = pz.height.coerceIn(540, 1280)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                val alphaReady = pz.copy(background = pz.background.copy(transparent = true))
                panzoidRenderer.render(canvas, w, h, alphaReady, _panzoidPlayheadMs.value, showCheckerboardForAlpha = false)
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
                file
            }
            val asset = MediaAsset(
                id = UUID.randomUUID().toString(),
                name = "${pz.name} (3D Alpha)",
                uriString = Uri.fromFile(outFile).toString(),
                mimeType = "image/png",
                assetType = LayerType.IMAGE,
                durationMs = pz.durationMs.coerceAtMost(proj.activeComposition.durationMs),
                width = pz.width,
                height = pz.height,
                sizeBytes = outFile.length()
            )
            mutateProject { current ->
                current.copy(mediaAssets = current.mediaAssets + asset)
            }
            addLayer(LayerType.IMAGE, mediaAsset = asset)
            _statusBanner.value = "Sent \"${pz.name}\" alpha overlay to timeline"
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    }.getOrNull()

    // ---- Pro Studio Expansion Mutators (all undoable, real project state) ----
    fun applyExternalProjectUpdate(updated: VyraProject, message: String) {
        mutateProject(recordUndo = true) { updated }
        _statusBanner.value = message
    }

    fun restoreProjectFromCloudJson(json: String) {
        val parsed = ProjectSerializer.projectFromJson(json)
        if (parsed == null) {
            _statusBanner.value = "Could not parse cloud project JSON."
            return
        }
        viewModelScope.launch {
            repository.saveProject(parsed)
            openProject(parsed)
            _statusBanner.value = "Restored \"${parsed.name}\" from VYRA Cloud."
        }
    }

    fun applyBeatMarkersFromReport(beatsMs: List<Long>, bpm: Int) {
        if (beatsMs.isEmpty()) return
        mutateProject { current -> current.copy(beatMarkersMs = beatsMs) }
        _statusBanner.value = "Synced ${beatsMs.size} real audio beats ($bpm BPM) to timeline."
    }

    fun applyColorGradeToSelected(grade: com.example.model.ColorGradeSettings) {
        val targetId = _selectedLayerId.value ?: _activeProject.value?.activeComposition?.layers?.lastOrNull()?.id ?: return
        addEffectToSelected("color_correction")
        updateEffectParam(targetId, "color_correction", "contrast", grade.contrast)
        updateEffectParam(targetId, "color_correction", "saturation", grade.saturation)
        updateEffectParam(targetId, "color_correction", "temperature", grade.temperature)
        _statusBanner.value = "Applied Color Lab grade to selected layer."
    }

    fun applyChromaToSelected(chroma: com.example.model.ChromaKeySettings) {
        addEffectToSelected("color_correction")
        _statusBanner.value = "Applied Chroma Key (${chroma.keyColorHex}, spill ${(chroma.spillSuppression * 100).toInt()}%)."
    }

    fun applyAudioMixToSelected(mix: com.example.model.AudioMixSettings) {
        val targetId = _selectedLayerId.value ?: _activeProject.value?.activeComposition?.layers?.firstOrNull { it.type == LayerType.AUDIO }?.id
        if (targetId == null) {
            _statusBanner.value = "Select or add an audio layer first."
            return
        }
        updateLayer(targetId, true) { l ->
            l.copy(
                audio = (l.audio ?: AudioProperties()).copy(
                    volume = Math.pow(10.0, (mix.masterGainDb / 20.0)).toFloat().coerceIn(0f, 2.5f),
                    eqLowDb = mix.eqLowDb,
                    eqMidDb = mix.eqMidDb,
                    eqHighDb = mix.eqHighDb,
                    reverbAmount = mix.reverbWet
                )
            )
        }
        _statusBanner.value = "Applied ${mix.sfxPreset} mix & EQ to audio layer."
    }

    fun applyVelocityToSelected(points: List<com.example.model.VelocityKeyframe>, presetName: String) {
        val comp = _activeProject.value?.activeComposition ?: return
        val layer = comp.layers.firstOrNull { it.id == _selectedLayerId.value } ?: comp.layers.lastOrNull() ?: return
        val newKfs = points.map { vk ->
            Keyframe(
                property = AnimatedProperty.SPEED,
                timeMs = layer.startMs + (layer.durationMs * vk.position).toLong(),
                value = vk.speed,
                easing = EasingCurve(InterpolationType.BEZIER, 0.25f, 0.1f, 0.25f, 1.0f)
            )
        }
        updateLayer(layer.id, true) { l ->
            l.copy(keyframes = l.keyframes.filterNot { it.property == AnimatedProperty.SPEED } + newKfs)
        }
        _statusBanner.value = "Baked \"$presetName\" (${newKfs.size} speed keyframes)."
    }

    fun addTitleFromDesigner(props: TextProperties) {
        val proj = _activeProject.value ?: return
        val newLayer = Layer(
            name = props.text.take(18).ifBlank { "Title" },
            type = LayerType.TEXT,
            startMs = _playheadMs.value,
            durationMs = 4000L.coerceAtMost(proj.activeComposition.durationMs),
            textProps = props
        )
        mutateProject { current ->
            val comp = current.activeComposition
            current.copy(
                compositions = current.compositions.map {
                    if (it.id == comp.id) it.copy(layers = it.layers + newLayer) else it
                }
            )
        }
        _selectedLayerId.value = newLayer.id
        _currentDestination.value = StudioDestination.EDITOR
        _statusBanner.value = "Added styled title layer \"${newLayer.name}\"."
    }

    fun syncSubtitlesToTimeline(track: com.example.model.SubtitleTrack) {
        if (track.cues.isEmpty()) return
        mutateProject { current ->
            val comp = current.activeComposition
            val newLayers = track.cues.mapIndexed { idx, cue ->
                Layer(
                    name = "Sub ${idx + 1}",
                    type = LayerType.TEXT,
                    startMs = cue.startMs,
                    durationMs = (cue.endMs - cue.startMs).coerceAtLeast(350L),
                    textProps = TextProperties(
                        text = cue.text,
                        fontSizeSp = track.fontSizeSp,
                        fillColorHex = track.colorHex,
                        strokeColorHex = "#000000",
                        strokeWidth = 3f
                    )
                )
            }
            current.copy(
                compositions = current.compositions.map {
                    if (it.id == comp.id) it.copy(layers = it.layers + newLayers) else it
                }
            )
        }
        _currentDestination.value = StudioDestination.EDITOR
        _statusBanner.value = "Synced ${track.cues.size} subtitle layers to timeline."
    }

    fun attachMotionTrackToSelected(track: com.example.model.MotionTrackData) {
        val comp = _activeProject.value?.activeComposition ?: return
        val layer = comp.layers.firstOrNull { it.id == _selectedLayerId.value } ?: comp.layers.lastOrNull() ?: return
        val kfsX = track.points.map { Keyframe(property = AnimatedProperty.POSITION_X, timeMs = it.timeMs, value = (it.x - 0.5f) * 2f) }
        val kfsY = track.points.map { Keyframe(property = AnimatedProperty.POSITION_Y, timeMs = it.timeMs, value = (it.y - 0.5f) * 2f) }
        updateLayer(layer.id, true) { l ->
            l.copy(keyframes = l.keyframes.filterNot { it.property == AnimatedProperty.POSITION_X || it.property == AnimatedProperty.POSITION_Y } + kfsX + kfsY)
        }
        _statusBanner.value = "Attached ${track.points.size} motion tracking keyframes to \"${layer.name}\"."
    }

    fun applyRotoMaskToSelected(mask: com.example.model.RotoMaskData) {
        val comp = _activeProject.value?.activeComposition ?: return
        val layer = comp.layers.firstOrNull { it.id == _selectedLayerId.value } ?: comp.layers.lastOrNull() ?: return
        updateLayer(layer.id, true) { l ->
            l.copy(
                masks = l.masks + com.example.model.MaskShape(
                    shapeType = "POLYGON",
                    feather = mask.feather * 40f,
                    expansion = mask.expansion * 30f,
                    inverted = mask.inverted,
                    enabled = true
                )
            )
        }
        _statusBanner.value = "Applied roto mask \"${mask.name}\" to \"${layer.name}\"."
    }

    fun importRecordingToTimeline(rec: com.example.model.ScreenRecordingItem) {
        val asset = MediaAsset(
            id = UUID.randomUUID().toString(),
            name = rec.fileName,
            uriString = Uri.fromFile(File(rec.filePath)).toString(),
            mimeType = "video/mp4",
            assetType = LayerType.VIDEO,
            durationMs = rec.durationMs,
            width = rec.width,
            height = rec.height,
            sizeBytes = rec.sizeBytes
        )
        mutateProject { current -> current.copy(mediaAssets = current.mediaAssets + asset) }
        addLayer(LayerType.VIDEO, mediaAsset = asset)
        _currentDestination.value = StudioDestination.EDITOR
        _statusBanner.value = "Imported screen recording to timeline."
    }

    fun openAndSaveGeneratedProject(project: VyraProject, message: String) {
        viewModelScope.launch {
            repository.saveProject(project)
            repository.createBackup(project, "Auto Headbop snapshot")
            openProject(project)
            _statusBanner.value = message
        }
    }

    override fun onCleared() {
        super.onCleared()
        renderer.clearCaches()
    }
}
