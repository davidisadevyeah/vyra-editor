package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

// ---------------- Project Folders & Workspace Management ----------------

@JsonClass(generateAdapter = true)
data class ProjectFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#00E5FF",
    val createdAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class WorkspaceConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "Custom panel layout",
    val timelineHeightFraction: Float = 0.42f,
    val inspectorDefaultOpen: Boolean = false,
    val showScopesOverlay: Boolean = false,
    val showAudioMeters: Boolean = true,
    val compactToolbar: Boolean = false,
    val shortcutMapJson: String = """{"play":"SPACE","split":"S","undo":"CTRL+Z","redo":"CTRL+Y","export":"CTRL+E"}""",
    val isBuiltIn: Boolean = false
)

// ---------------- Color Lab & LUTs ----------------

@JsonClass(generateAdapter = true)
data class RgbPoint(val x: Float, val y: Float)

@JsonClass(generateAdapter = true)
data class ColorGradeSettings(
    val exposure: Float = 0f,        // -2..2
    val contrast: Float = 1f,        // 0.2..2.2
    val saturation: Float = 1f,      // 0..2.5
    val temperature: Float = 0f,     // -1..1 (cool..warm)
    val tint: Float = 0f,            // -1..1 (green..magenta)
    val highlights: Float = 0f,      // -1..1
    val shadows: Float = 0f,         // -1..1
    val liftR: Float = 0f, val liftG: Float = 0f, val liftB: Float = 0f,
    val gammaR: Float = 0f, val gammaG: Float = 0f, val gammaB: Float = 0f,
    val gainR: Float = 0f, val gainG: Float = 0f, val gainB: Float = 0f,
    val hslHueShift: Float = 0f,     // -180..180
    val hslSatScale: Float = 1f,     // 0..2
    val hslLumShift: Float = 0f,     // -0.5..0.5
    val curveMidMaster: Float = 0.5f,
    val curveMidRed: Float = 0.5f,
    val curveMidGreen: Float = 0.5f,
    val curveMidBlue: Float = 0.5f,
    val activeLutId: String? = null,
    val lutIntensity: Float = 1f,
    val compareBeforeAfter: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CustomLut(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val size: Int,
    val sourceFileName: String,
    val title: String = name,
    // Compact sampled 3D LUT summary (e.g. average RGB tint/contrast/gain extracted from .cube file)
    val redGain: Float = 1f,
    val greenGain: Float = 1f,
    val blueGain: Float = 1f,
    val redOffset: Float = 0f,
    val greenOffset: Float = 0f,
    val blueOffset: Float = 0f,
    val contrastHint: Float = 1f,
    val rawCubeContent: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ChromaKeySettings(
    val enabled: Boolean = true,
    val keyColorHex: String = "#00FF00",
    val similarity: Float = 0.34f,       // 0..1
    val smoothness: Float = 0.14f,       // 0..1
    val spillSuppression: Float = 0.65f, // 0..1
    val edgeFeatherPx: Float = 1.5f,
    val mattePreview: Boolean = false,
    val replacementBgHex: String = "#111319",
    val replacementGradientHex: String = "#1D4ED8",
    val useGradientBg: Boolean = true
)

// ---------------- Audio Studio & Music Intelligence ----------------

@JsonClass(generateAdapter = true)
data class AudioMixSettings(
    val masterGainDb: Float = 0f,
    val eqLowDb: Float = 0f,
    val eqLowMidDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val compressorThresholdDb: Float = -18f,
    val compressorRatio: Float = 3.0f,
    val compressorEnabled: Boolean = false,
    val reverbWet: Float = 0f,
    val delayWet: Float = 0f,
    val delayTimeMs: Int = 240,
    val stereoWidth: Float = 1f,         // 0 mono .. 2 wide
    val noiseReduction: Float = 0f,      // 0..1
    val duckingAmount: Float = 0f,       // 0..1
    val normalized: Boolean = false,
    val sfxPreset: String = "Clean"
)

@JsonClass(generateAdapter = true)
data class MusicEnergyPoint(
    val timeMs: Long,
    val energy: Float,      // 0..1
    val bass: Float,        // 0..1
    val mid: Float,         // 0..1
    val treble: Float       // 0..1
)

@JsonClass(generateAdapter = true)
data class MusicIntelReport(
    val sourceName: String,
    val durationMs: Long,
    val bpm: Int,
    val confidence: Float,
    val beatsMs: List<Long>,
    val kicksMs: List<Long>,
    val snaresMs: List<Long>,
    val dropsMs: List<Long>,
    val buildUpsMs: List<Long>,
    val pausesMs: List<Long>,
    val vocalSegmentsMs: List<Long>,
    val energyCurve: List<MusicEnergyPoint>,
    val peakRms: Float,
    val averageRms: Float
)

// ---------------- Subtitles & SRT ----------------

@JsonClass(generateAdapter = true)
data class SubtitleCue(
    val id: String = UUID.randomUUID().toString(),
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val translatedText: String? = null
)

@JsonClass(generateAdapter = true)
data class SubtitleTrack(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String = "Main Subtitles",
    val language: String = "en",
    val styleName: String = "Kinetic Pop",
    val animationStyle: String = "WORD_HIGHLIGHT", // NONE, WORD_HIGHLIGHT, FADE_UP, POP_IN, TYPEWRITER
    val fontSizeSp: Float = 26f,
    val colorHex: String = "#FFFFFF",
    val highlightHex: String = "#00E5FF",
    val cues: List<SubtitleCue> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

// ---------------- Motion Tracking & Rotoscoping ----------------

@JsonClass(generateAdapter = true)
data class TrackPoint(
    val timeMs: Long,
    val x: Float,      // 0..1 normalized
    val y: Float,      // 0..1 normalized
    val confidence: Float
)

@JsonClass(generateAdapter = true)
data class MotionTrackData(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Track 1",
    val attachedLayerId: String? = null,
    val stabilized: Boolean = false,
    val smoothing: Float = 0.35f,
    val points: List<TrackPoint> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RotoVertex(val x: Float, val y: Float)

@JsonClass(generateAdapter = true)
data class RotoMaskData(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Subject Mask",
    val mode: String = "ADD", // ADD, SUBTRACT, INTERSECT
    val feather: Float = 0.15f,
    val expansion: Float = 0f,
    val edgeRefinement: Float = 0.5f,
    val inverted: Boolean = false,
    val vertices: List<RotoVertex> = listOf(
        RotoVertex(0.28f, 0.22f),
        RotoVertex(0.72f, 0.22f),
        RotoVertex(0.78f, 0.78f),
        RotoVertex(0.22f, 0.78f)
    )
)

// ---------------- Node-Based Compositor ----------------

enum class NodeType(val label: String, val badge: String, val accentHex: String) {
    VIDEO("Video Input", "VID", "#3B82F6"),
    IMAGE("Image Input", "IMG", "#0891B2"),
    TEXT("Text Gen", "TXT", "#8B5CF6"),
    TRANSFORM("Transform", "XFM", "#6366F1"),
    COLOR("Color Grade", "CLR", "#F59E0B"),
    MASK("Mask / Roto", "MSK", "#EC4899"),
    BLEND("Blend", "BLD", "#14B8A6"),
    EFFECT("FX Node", "FX", "#00E5FF"),
    AUDIO_REACTIVE("Audio React", "AUD", "#10B981"),
    MATH("Math Expr", "MTH", "#A855F7"),
    OUTPUT("Comp Output", "OUT", "#EF4444")
}

@JsonClass(generateAdapter = true)
data class CompositorNode(
    val id: String = UUID.randomUUID().toString(),
    val type: NodeType,
    val label: String,
    val x: Float,
    val y: Float,
    val paramA: Float = 1f,
    val paramB: Float = 0f,
    val stringParam: String = "",
    val enabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class NodeConnection(
    val id: String = UUID.randomUUID().toString(),
    val fromNodeId: String,
    val toNodeId: String,
    val channel: String = "RGBA"
)

@JsonClass(generateAdapter = true)
data class NodeGraph(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String = "Main Comp Graph",
    val nodes: List<CompositorNode> = emptyList(),
    val connections: List<NodeConnection> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

// ---------------- Velocity / Time Remap ----------------

@JsonClass(generateAdapter = true)
data class VelocityKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val position: Float,   // 0..1 normalized clip time
    val speed: Float,      // -2f (reverse) .. 6f (fast forward), 0 = freeze frame
    val isFreeze: Boolean = false
)

// ---------------- Render Manager, Batch Processing & Screen Recordings ----------------

enum class RenderJobStatus(val label: String) {
    QUEUED("Queued"),
    RENDERING("Rendering"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

@JsonClass(generateAdapter = true)
data class RenderJob(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val projectName: String,
    val presetName: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrateMbps: Int,
    val codec: String = "H.264",
    val includeAlpha: Boolean = false,
    val status: RenderJobStatus = RenderJobStatus.QUEUED,
    val progress: Float = 0f,
    val outputPath: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val completedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class ScreenRecordingItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val filePath: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val fps: Int,
    val sizeBytes: Long,
    val hasAudio: Boolean,
    val createdAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class BatchTaskItem(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val sourceUri: String,
    val operation: String, // RESIZE, RENAME, CONVERT, PRESET
    val targetValue: String,
    val status: String = "READY", // READY, RUNNING, DONE, FAILED
    val outputPath: String? = null
)

// ---------------- Footage Intelligence ----------------

@JsonClass(generateAdapter = true)
data class FootageAnalysisResult(
    val assetId: String,
    val assetName: String,
    val qualityScore: Int,         // 0..100
    val motionLevel: String,       // Low, Medium, High
    val sceneCount: Int,
    val category: String,          // Action, Portrait, Landscape, Graphic, Audio
    val subjectTags: List<String>,
    val bestMomentsMs: List<Long>,
    val isPossibleDuplicate: Boolean = false,
    val duplicateOfName: String? = null,
    val notes: String = ""
)

// ---------------- AI Reference-Based Edit Plan & Transitions ----------------

@JsonClass(generateAdapter = true)
data class AiAuditIssue(
    val severity: String, // CRITICAL, WARNING, TIP
    val title: String,
    val detail: String,
    val fixSuggestion: String
)

@JsonClass(generateAdapter = true)
data class AiTransitionDesign(
    val name: String,
    val category: String,
    val durationMs: Long,
    val easing: String,
    val effectIds: List<String>,
    val description: String,
    val beatSynced: Boolean
)
