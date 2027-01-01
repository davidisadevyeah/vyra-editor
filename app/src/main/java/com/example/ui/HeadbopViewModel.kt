package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.HeadbopAiDirector
import com.example.engine.CompositionRenderer
import com.example.engine.HeadbopMotionEngine
import com.example.engine.MusicIntelligenceEngine
import com.example.model.HeadbopCategory
import com.example.model.HeadbopClipMoment
import com.example.model.HeadbopConfig
import com.example.model.HeadbopGenerationReport
import com.example.model.HeadbopPreset
import com.example.model.HeadbopPresetsCatalog
import com.example.model.LayerType
import com.example.model.MediaAsset
import com.example.model.MusicIntelReport
import com.example.model.StyleProfile
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

private val Context.headbopPrefs by preferencesDataStore(name = "vyra_headbop_prefs")

class HeadbopViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val aiDirector = HeadbopAiDirector()
    val previewRenderer = CompositionRenderer(application)

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val presetListType = Types.newParameterizedType(List::class.java, HeadbopPreset::class.java)
    private val presetListAdapter = moshi.adapter<List<HeadbopPreset>>(presetListType)
    private val customPresetsKey = stringPreferencesKey("custom_headbop_presets")

    private val _importedClips = MutableStateFlow<List<MediaAsset>>(emptyList())
    val importedClips: StateFlow<List<MediaAsset>> = _importedClips.asStateFlow()

    private val _clipMoments = MutableStateFlow<List<HeadbopClipMoment>>(emptyList())
    val clipMoments: StateFlow<List<HeadbopClipMoment>> = _clipMoments.asStateFlow()

    private val _audioAsset = MutableStateFlow<MediaAsset?>(null)
    val audioAsset: StateFlow<MediaAsset?> = _audioAsset.asStateFlow()

    private val _musicReport = MutableStateFlow<MusicIntelReport?>(null)
    val musicReport: StateFlow<MusicIntelReport?> = _musicReport.asStateFlow()

    private val _customPresets = MutableStateFlow<List<HeadbopPreset>>(emptyList())
    val customPresets: StateFlow<List<HeadbopPreset>> = _customPresets.asStateFlow()

    private val _selectedCategory = MutableStateFlow<HeadbopCategory?>(null)
    val selectedCategory: StateFlow<HeadbopCategory?> = _selectedCategory.asStateFlow()

    private val _selectedPreset = MutableStateFlow(HeadbopPresetsCatalog.builtInPresets.first { it.id == "hb_phonk_drift" })
    val selectedPreset: StateFlow<HeadbopPreset> = _selectedPreset.asStateFlow()

    private val _selectedReferenceStyle = MutableStateFlow<StyleProfile?>(null)
    val selectedReferenceStyle: StateFlow<StyleProfile?> = _selectedReferenceStyle.asStateFlow()

    private val _config = MutableStateFlow(HeadbopConfig())
    val config: StateFlow<HeadbopConfig> = _config.asStateFlow()

    private val _report = MutableStateFlow<HeadbopGenerationReport?>(null)
    val report: StateFlow<HeadbopGenerationReport?> = _report.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _busyLabel = MutableStateFlow("")
    val busyLabel: StateFlow<String> = _busyLabel.asStateFlow()

    private val _aiNote = MutableStateFlow<String?>(null)
    val aiNote: StateFlow<String?> = _aiNote.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private var playJob: Job? = null
    private var lastSeed: Int = 1337

    init {
        viewModelScope.launch {
            val saved = runCatching {
                val json = app.headbopPrefs.data.first()[customPresetsKey]
                if (!json.isNullOrBlank()) presetListAdapter.fromJson(json).orEmpty() else emptyList()
            }.getOrDefault(emptyList())
            _customPresets.value = saved
        }
    }

    fun allPresets(): List<HeadbopPreset> = _customPresets.value + HeadbopPresetsCatalog.builtInPresets

    fun clearToast() { _toast.value = null }
    fun setCategoryFilter(cat: HeadbopCategory?) { _selectedCategory.value = cat }
    fun selectPreset(preset: HeadbopPreset) {
        _selectedPreset.value = preset
        _selectedReferenceStyle.value = null
        if (_report.value != null) regenerate(keepSeed = true)
    }
    fun selectReferenceStyle(style: StyleProfile) {
        _selectedReferenceStyle.value = style
        _selectedPreset.value = HeadbopPresetsCatalog.fromStyleProfile(style)
        _toast.value = "Locked reference style: ${style.name}"
        if (_report.value != null) regenerate(keepSeed = true)
    }
    fun updateConfig(transform: (HeadbopConfig) -> HeadbopConfig) {
        _config.update(transform)
    }

    fun addVisualClips(uris: List<Uri>) = viewModelScope.launch {
        _isBusy.value = true
        _busyLabel.value = "Analyzing ${uris.size} clip(s)…"
        val newAssets = uris.map { uri ->
            val mime = app.contentResolver.getType(uri) ?: "video/mp4"
            val isImage = mime.startsWith("image/")
            MediaAsset(
                id = UUID.randomUUID().toString(),
                name = resolveName(uri),
                uriString = uri.toString(),
                mimeType = mime,
                assetType = if (isImage) LayerType.IMAGE else LayerType.VIDEO,
                durationMs = if (isImage) 4000L else 6000L
            )
        }
        val combined = _importedClips.value + newAssets
        _importedClips.value = combined
        val analyzed = HeadbopMotionEngine.analyzeClips(app, combined)
        _clipMoments.value = analyzed
        _isBusy.value = false
        _busyLabel.value = ""
        _toast.value = "Analyzed ${newAssets.size} clip(s) — best moments detected."
    }

    fun removeClip(assetId: String) {
        _importedClips.update { it.filterNot { a -> a.id == assetId } }
        _clipMoments.update { it.filterNot { m -> m.assetId == assetId } }
    }

    fun importMusicUri(uri: Uri) = viewModelScope.launch {
        _isBusy.value = true
        _busyLabel.value = "Decoding BPM, bass, kicks & drops…"
        val name = resolveName(uri)
        val mime = app.contentResolver.getType(uri) ?: "audio/mpeg"
        _audioAsset.value = MediaAsset(
            id = UUID.randomUUID().toString(),
            name = name,
            uriString = uri.toString(),
            mimeType = mime,
            assetType = LayerType.AUDIO,
            durationMs = 30_000L
        )
        MusicIntelligenceEngine.analyzeAudioUri(app, uri)
            .onSuccess { rep ->
                _musicReport.value = rep
                _toast.value = "Song ready: ${rep.bpm} BPM · ${rep.kicksMs.size} kicks · ${rep.dropsMs.size} drops"
            }
            .onFailure { e ->
                _toast.value = "Audio decode failed (${e.message}). Using Auto Beat Grid."
                _musicReport.value = HeadbopMotionEngine.createAutoBeatGrid(132, _config.value.targetDurationMs)
            }
        _isBusy.value = false
        _busyLabel.value = ""
    }

    fun generateHeadbop(useAiDirector: Boolean = true) = viewModelScope.launch {
        _isBusy.value = true
        _busyLabel.value = if (useAiDirector) "AI Director matching rhythm & style…" else "Building editable timeline…"
        val music = _musicReport.value ?: HeadbopMotionEngine.createAutoBeatGrid(132, _config.value.targetDurationMs).also {
            _musicReport.value = it
        }
        val moments = _clipMoments.value
        var preset = _selectedPreset.value
        var cfg = _config.value

        if (useAiDirector) {
            aiDirector.directHeadbop(music, moments, _selectedReferenceStyle.value, allPresets())
                .onSuccess { dir ->
                    allPresets().firstOrNull { it.id == dir.presetId }?.let {
                        preset = it
                        _selectedPreset.value = it
                    }
                    cfg = cfg.copy(
                        intensity = dir.recommendedIntensity,
                        smoothness = dir.recommendedSmoothness,
                        movementScale = dir.recommendedMovement,
                        bassSyncOnly = dir.bassSyncOnly,
                        typographyHook = dir.typographyHook
                    )
                    _config.value = cfg
                    _aiNote.value = dir.rationale
                }
                .onFailure {
                    _aiNote.value = "Generated locally using music telemetry & ${preset.name} preset."
                }
        }

        lastSeed = Random.nextInt(1, 99999)
        val gen = HeadbopMotionEngine.generateHeadbopProject(
            projectName = "Headbop · ${preset.name}",
            mediaAssets = _importedClips.value,
            musicReport = music,
            clipMoments = moments,
            preset = preset,
            config = cfg,
            audioAsset = _audioAsset.value,
            seed = lastSeed
        )
        _report.value = gen
        _playheadMs.value = 0L
        _isBusy.value = false
        _busyLabel.value = ""
        _toast.value = gen.summary
    }

    fun regenerate(keepSeed: Boolean = false) {
        val music = _musicReport.value ?: HeadbopMotionEngine.createAutoBeatGrid(132, _config.value.targetDurationMs).also {
            _musicReport.value = it
        }
        if (!keepSeed) lastSeed = Random.nextInt(1, 99999)
        val gen = HeadbopMotionEngine.generateHeadbopProject(
            projectName = "Headbop · ${_selectedPreset.value.name}",
            mediaAssets = _importedClips.value,
            musicReport = music,
            clipMoments = _clipMoments.value,
            preset = _selectedPreset.value,
            config = _config.value,
            audioAsset = _audioAsset.value,
            seed = lastSeed
        )
        _report.value = gen
        _playheadMs.value = 0L
    }

    fun makeStronger() {
        _config.update { it.copy(intensity = (it.intensity + 0.18f).coerceAtMost(1.5f), flashOnDrops = true, rgbSplitOnHits = true) }
        regenerate(keepSeed = true)
        _toast.value = "Boosted impact intensity to ${(_config.value.intensity * 100).toInt()}%."
    }

    fun makeSmoother() {
        _config.update { it.copy(smoothness = (it.smoothness + 0.2f).coerceAtMost(1.0f), intensity = (it.intensity - 0.12f).coerceAtLeast(0.2f)) }
        regenerate(keepSeed = true)
        _toast.value = "Smoothed easing curves (${(_config.value.smoothness * 100).toInt()}%)."
    }

    fun moreMovement() {
        _config.update { it.copy(movementScale = (it.movementScale + 0.22f).coerceAtMost(1.5f)) }
        regenerate(keepSeed = true)
        _toast.value = "Increased zoom, shake & tilt movement."
    }

    fun lessMovement() {
        _config.update { it.copy(movementScale = (it.movementScale - 0.2f).coerceAtLeast(0.15f)) }
        regenerate(keepSeed = true)
        _toast.value = "Dialed back movement for cleaner framing."
    }

    fun toggleBassSyncOnly() {
        _config.update { it.copy(bassSyncOnly = !it.bassSyncOnly) }
        regenerate(keepSeed = true)
        _toast.value = if (_config.value.bassSyncOnly) "Locked strictly to bass kicks & drops." else "Synced to all beats, kicks & drops."
    }

    fun cycleStyle() {
        val list = allPresets()
        val idx = list.indexOfFirst { it.id == _selectedPreset.value.id }.coerceAtLeast(0)
        val next = list[(idx + 1) % list.size]
        selectPreset(next)
        _toast.value = "Switched style to ${next.name} (${next.category.label})."
    }

    fun saveCustomPreset(name: String, category: HeadbopCategory) = viewModelScope.launch {
        val base = _selectedPreset.value
        val cfg = _config.value
        val saved = base.copy(
            id = "hb_user_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "${base.name} Custom" },
            category = category,
            description = "Saved user pattern (${(cfg.intensity * 100).toInt()}% power, ${(cfg.smoothness * 100).toInt()}% smooth).",
            zoomAmount = (base.zoomAmount * cfg.movementScale).coerceIn(0.05f, 0.5f),
            shakeIntensity = (base.shakeIntensity * cfg.intensity).coerceIn(0.05f, 1.4f),
            isBuiltIn = false
        )
        val updated = listOf(saved) + _customPresets.value
        _customPresets.value = updated
        _selectedPreset.value = saved
        app.headbopPrefs.edit { prefs -> prefs[customPresetsKey] = presetListAdapter.toJson(updated) }
        _toast.value = "Saved custom preset \"${saved.name}\"."
    }

    fun togglePlay() {
        val proj = _report.value?.project ?: return
        if (_isPlaying.value) {
            playJob?.cancel()
            _isPlaying.value = false
        } else {
            _isPlaying.value = true
            val dur = proj.activeComposition.durationMs.coerceAtLeast(1000L)
            playJob?.cancel()
            playJob = viewModelScope.launch {
                while (isActive) {
                    delay(33L)
                    _playheadMs.update { cur -> if (cur + 33L >= dur) 0L else cur + 33L }
                }
            }
        }
    }

    fun seekTo(ms: Long) {
        val dur = _report.value?.project?.activeComposition?.durationMs ?: 15_000L
        _playheadMs.value = ms.coerceIn(0L, dur)
    }

    fun presetShareJson(): String = runCatching {
        moshi.adapter(HeadbopPreset::class.java).toJson(_selectedPreset.value)
    }.getOrDefault("{}")

    private fun resolveName(uri: Uri): String {
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0).orEmpty().ifBlank { "Clip" }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Clip"
    }

    override fun onCleared() {
        super.onCleared()
        playJob?.cancel()
        previewRenderer.clearCaches()
    }
}
