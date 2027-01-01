package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatchPrediction
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloud.CloudViewModel
import com.example.cloud.GoogleAuthManager
import com.example.cloud.VyraCloudRepository
import com.example.core.configureAppCheck
import com.example.model.LayerType
import com.example.model.VyraProject
import com.example.ui.ExpansionViewModel
import com.example.ui.HeadbopViewModel
import com.example.ui.MainViewModel
import com.example.ui.StudioDestination
import com.example.ui.components.VyraWordmark
import com.example.ui.screens.AddLayerDialog
import com.example.ui.screens.AeCompanionScriptDialog
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.AutoHeadbopScreen
import com.example.ui.screens.BatchProcessorScreen
import com.example.ui.screens.CloudSignInGate
import com.example.ui.screens.CollaborationScreen
import com.example.ui.screens.ColorLabScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.ExportDialog
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.GreenScreenStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportReportDialog
import com.example.ui.screens.MediaScreen
import com.example.ui.screens.MotionTrackerScreen
import com.example.ui.screens.NewProjectDialog
import com.example.ui.screens.NodeCompositorScreen
import com.example.ui.screens.PanzoidImportReportDialog
import com.example.ui.screens.PanzoidScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RenderManagerScreen
import com.example.ui.screens.RotoStudioScreen
import com.example.ui.screens.ScreenRecorderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShapePickerDialog
import com.example.ui.screens.StyleLabScreen
import com.example.ui.screens.StyleLibraryScreen
import com.example.ui.screens.SubtitleStudioScreen
import com.example.ui.screens.TitleDesignerScreen
import com.example.ui.screens.VelocityStudioScreen
import com.example.ui.screens.VyraAiScreen
import com.example.ui.screens.VyraCloudScreen
import com.example.ui.screens.VyraCommunityScreen
import com.example.ui.screens.VyraMarketScreen
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraStudioTheme
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            VyraStudioTheme {
                VyraStudioApp()
            }
        }
    }
}

private fun destIcon(dest: StudioDestination): ImageVector = when (dest) {
    StudioDestination.HOME -> Icons.Default.Home
    StudioDestination.PROJECTS -> Icons.Default.FolderOpen
    StudioDestination.EDITOR -> Icons.Default.VideoSettings
    StudioDestination.MEDIA -> Icons.Default.PermMedia
    StudioDestination.EFFECTS -> Icons.Default.AutoFixHigh
    StudioDestination.PANZOID -> Icons.Default.ViewInAr
    StudioDestination.AI -> Icons.Default.AutoAwesome
    StudioDestination.STYLE_LAB -> Icons.Default.ColorLens
    StudioDestination.STYLE_LIBRARY -> Icons.Default.Style
    StudioDestination.PRESETS -> Icons.Default.Bookmarks
    StudioDestination.EXTENSIONS -> Icons.Default.Extension
    StudioDestination.SETTINGS -> Icons.Default.Settings
    StudioDestination.MARKET -> Icons.Default.Storefront
    StudioDestination.COMMUNITY -> Icons.Default.Public
    StudioDestination.COLLABORATION -> Icons.Default.Group
    StudioDestination.CLOUD -> Icons.Default.Cloud
    StudioDestination.COLOR_LAB -> Icons.Default.Palette
    StudioDestination.GREEN_SCREEN -> Icons.Default.Colorize
    StudioDestination.AUDIO_STUDIO -> Icons.Default.GraphicEq
    StudioDestination.NODE_COMPOSITOR -> Icons.Default.Hub
    StudioDestination.MOTION_TRACKER -> Icons.Default.TrackChanges
    StudioDestination.ROTO_STUDIO -> Icons.Default.Brush
    StudioDestination.VELOCITY_STUDIO -> Icons.Default.Speed
    StudioDestination.TITLE_DESIGNER -> Icons.Default.TextFields
    StudioDestination.SUBTITLE_STUDIO -> Icons.Default.Subtitles
    StudioDestination.SCREEN_RECORDER -> Icons.Default.RadioButtonChecked
    StudioDestination.BATCH_PROCESSOR -> Icons.Default.BatchPrediction
    StudioDestination.RENDER_MANAGER -> Icons.Default.MovieCreation
    StudioDestination.AUTO_HEADBOP -> Icons.Default.Bolt
}

@Composable
private fun VyraStudioApp(
    vm: MainViewModel = viewModel(),
    expVm: ExpansionViewModel = viewModel(),
    hbVm: HeadbopViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Reactive Firebase Auth state — local editing always remains available offline
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }
    LaunchedEffect(Unit) {
        GoogleAuthManager.attemptSilentAutoSignIn(context, scope, onSignedIn = {}, onSignedOut = {})
    }
    val cloudRepo = remember(context) { VyraCloudRepository(context.applicationContext) }

    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val activeProject by vm.activeProject.collectAsStateWithLifecycle()
    val selectedLayerId by vm.selectedLayerId.collectAsStateWithLifecycle()
    val playheadMs by vm.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val copiedEffects by vm.copiedEffects.collectAsStateWithLifecycle()
    val copiedKeyframe by vm.copiedKeyframe.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()
    val expToast by expVm.toast.collectAsStateWithLifecycle()
    val importReport by vm.importReport.collectAsStateWithLifecycle()
    val showAeScript by vm.showAeScriptDialog.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val aiActivity by vm.aiActivity.collectAsStateWithLifecycle()
    val styleLabState by vm.styleLabState.collectAsStateWithLifecycle()
    val styleProfiles by vm.styleProfiles.collectAsStateWithLifecycle()
    val presets by vm.presets.collectAsStateWithLifecycle()
    val extensions by vm.extensions.collectAsStateWithLifecycle()
    val isExporting by vm.isExporting.collectAsStateWithLifecycle()
    val exportProgress by vm.exportProgress.collectAsStateWithLifecycle()
    val exportResult by vm.exportResult.collectAsStateWithLifecycle()
    val panzoidProjects by vm.panzoidProjects.collectAsStateWithLifecycle()
    val activePanzoid by vm.activePanzoid.collectAsStateWithLifecycle()
    val panzoidPlayheadMs by vm.panzoidPlayheadMs.collectAsStateWithLifecycle()
    val panzoidPlaying by vm.panzoidPlaying.collectAsStateWithLifecycle()
    val panzoidCanUndo by vm.panzoidCanUndo.collectAsStateWithLifecycle()
    val panzoidCanRedo by vm.panzoidCanRedo.collectAsStateWithLifecycle()
    val panzoidImportReport by vm.panzoidImportReport.collectAsStateWithLifecycle()
    val panzoidAiState by vm.panzoidAiState.collectAsStateWithLifecycle()
    val isPanzoidExporting by vm.isPanzoidExporting.collectAsStateWithLifecycle()
    val panzoidExportProgress by vm.panzoidExportProgress.collectAsStateWithLifecycle()
    val panzoidExportResult by vm.panzoidExportResult.collectAsStateWithLifecycle()

    // Expansion states
    val colorFrame by expVm.colorFrame.collectAsStateWithLifecycle()
    val customLuts by expVm.customLuts.collectAsStateWithLifecycle()
    val musicReport by expVm.musicReport.collectAsStateWithLifecycle()
    val isAnalyzingAudio by expVm.isAnalyzingAudio.collectAsStateWithLifecycle()
    val nodeGraph by expVm.nodeGraph.collectAsStateWithLifecycle()
    val motionTrack by expVm.motionTrack.collectAsStateWithLifecycle()
    val isTracking by expVm.isTracking.collectAsStateWithLifecycle()
    val subtitleTrack by expVm.subtitleTrack.collectAsStateWithLifecycle()
    val isTranslating by expVm.isTranslating.collectAsStateWithLifecycle()
    val recordings by expVm.recordings.collectAsStateWithLifecycle()
    val batchItems by expVm.batchItems.collectAsStateWithLifecycle()
    val isBatchRunning by expVm.isBatchRunning.collectAsStateWithLifecycle()
    val renderJobs by expVm.renderJobs.collectAsStateWithLifecycle()

    // Auto Headbop states
    val hbClips by hbVm.importedClips.collectAsStateWithLifecycle()
    val hbClipMoments by hbVm.clipMoments.collectAsStateWithLifecycle()
    val hbAudioAsset by hbVm.audioAsset.collectAsStateWithLifecycle()
    val hbMusicReport by hbVm.musicReport.collectAsStateWithLifecycle()
    val hbCustomPresets by hbVm.customPresets.collectAsStateWithLifecycle()
    val hbCategory by hbVm.selectedCategory.collectAsStateWithLifecycle()
    val hbPreset by hbVm.selectedPreset.collectAsStateWithLifecycle()
    val hbRefStyle by hbVm.selectedReferenceStyle.collectAsStateWithLifecycle()
    val hbConfig by hbVm.config.collectAsStateWithLifecycle()
    val hbReport by hbVm.report.collectAsStateWithLifecycle()
    val hbPlayheadMs by hbVm.playheadMs.collectAsStateWithLifecycle()
    val hbIsPlaying by hbVm.isPlaying.collectAsStateWithLifecycle()
    val hbIsBusy by hbVm.isBusy.collectAsStateWithLifecycle()
    val hbBusyLabel by hbVm.busyLabel.collectAsStateWithLifecycle()
    val hbAiNote by hbVm.aiNote.collectAsStateWithLifecycle()
    val hbToast by hbVm.toast.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        banner?.let { snackbarHostState.showSnackbar(it); vm.dismissBanner() }
    }
    LaunchedEffect(expToast) {
        expToast?.let { snackbarHostState.showSnackbar(it); expVm.clearToast() }
    }
    LaunchedEffect(hbToast) {
        hbToast?.let { snackbarHostState.showSnackbar(it); hbVm.clearToast() }
    }

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(800L); showSplash = false }

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showAddLayerDialog by remember { mutableStateOf(false) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<VyraProject?>(null) }
    var relinkAssetId by remember { mutableStateOf<String?>(null) }
    var pendingTrackTarget by remember { mutableStateOf(0.5f to 0.45f) }
    var pendingBatchSpec by remember { mutableStateOf("RESIZE" to "1080x1920") }

    // Zero-permission Photo Picker & SAF pickers
    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { vm.importMediaUri(it) } }
    val relinkPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = relinkAssetId
        if (uri != null && id != null) vm.relinkMediaAsset(id, uri)
        relinkAssetId = null
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importMediaUri(it, LayerType.AUDIO) } }
    val audioIntelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { expVm.analyzeAudioUri(it) } }
    val model3dPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importMediaUri(it, LayerType.MODEL_3D) } }
    val projectImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importProjectFile(it) } }
    val panzoidImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importPanzoidFile(it) } }
    val extensionImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { vm.importExtensionJson(it) } }
    val styleVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { vm.loadStyleLabVideo(it) } }
    val styleImagesPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris -> if (uris.isNotEmpty()) vm.addStyleLabImages(uris) }
    val aiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.runAiEditPrompt("Analyze this reference image and apply its visual mood and effects to my edit.", uri)
    }
    val colorFramePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { expVm.loadColorFrame(it) } }
    val lutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { expVm.importCubeLut(it) } }
    val trackVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { expVm.trackVideo(it, pendingTrackTarget.first, pendingTrackTarget.second) }
    }
    val srtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { expVm.importSrtUri(it, activeProject?.id ?: "default") }
    }
    val batchImagesPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty()) expVm.enqueueBatchImages(uris, pendingBatchSpec.first, pendingBatchSpec.second)
    }
    val headbopClipsPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(12)) { uris ->
        if (uris.isNotEmpty()) hbVm.addVisualClips(uris)
    }
    val headbopMusicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { hbVm.importMusicUri(it) }
    }

    if (destination != StudioDestination.HOME) {
        BackHandler { vm.navigate(StudioDestination.HOME) }
    }

    val startGoogleSignIn = {
        GoogleAuthManager.launchInteractiveSignIn(
            context = context,
            scope = scope,
            onSuccess = { vm.showToast("Signed in with Google.") },
            onCancelled = { vm.showToast("Sign-in cancelled.") },
            onError = { msg -> vm.showToast(msg) }
        )
    }

    val primaryTabs = listOf(
        StudioDestination.HOME,
        StudioDestination.PROJECTS,
        StudioDestination.EDITOR,
        StudioDestination.AI,
        StudioDestination.MARKET
    )
    // All remaining top-level 12 sections + pro studios
    val secondaryTabs = listOf(
        StudioDestination.AUTO_HEADBOP,
        StudioDestination.STYLE_LAB,
        StudioDestination.MEDIA,
        StudioDestination.COMMUNITY,
        StudioDestination.COLLABORATION,
        StudioDestination.EXTENSIONS,
        StudioDestination.CLOUD,
        StudioDestination.SETTINGS,
        StudioDestination.PANZOID,
        StudioDestination.COLOR_LAB,
        StudioDestination.AUDIO_STUDIO,
        StudioDestination.NODE_COMPOSITOR,
        StudioDestination.GREEN_SCREEN,
        StudioDestination.ROTO_STUDIO,
        StudioDestination.MOTION_TRACKER,
        StudioDestination.VELOCITY_STUDIO,
        StudioDestination.TITLE_DESIGNER,
        StudioDestination.SUBTITLE_STUDIO,
        StudioDestination.SCREEN_RECORDER,
        StudioDestination.BATCH_PROCESSOR,
        StudioDestination.RENDER_MANAGER,
        StudioDestination.EFFECTS,
        StudioDestination.STYLE_LIBRARY,
        StudioDestination.PRESETS
    )

    val railDestinations = listOf(
        StudioDestination.HOME,
        StudioDestination.PROJECTS,
        StudioDestination.EDITOR,
        StudioDestination.AI,
        StudioDestination.STYLE_LAB,
        StudioDestination.MEDIA,
        StudioDestination.MARKET,
        StudioDestination.COMMUNITY,
        StudioDestination.COLLABORATION,
        StudioDestination.EXTENSIONS,
        StudioDestination.CLOUD,
        StudioDestination.SETTINGS
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VyraObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWide = maxWidth >= 720.dp

        val screenContent: @Composable (Modifier) -> Unit = { mod ->
            when (destination) {
                StudioDestination.HOME -> HomeScreen(
                    recentProjects = projects,
                    signedInName = currentUser?.displayName,
                    onNewProject = { showNewProjectDialog = true },
                    onOpenProject = { vm.openProject(it) },
                    onNavigate = { vm.navigate(it) },
                    modifier = mod
                )
                StudioDestination.PROJECTS -> ProjectsScreen(
                    projects = projects,
                    backups = backups,
                    onNewProjectClick = { showNewProjectDialog = true },
                    onImportFileClick = { projectImportPicker.launch(arrayOf("*/*")) },
                    onOpenAeBridgeClick = { vm.setShowAeScriptDialog(true) },
                    onOpenStyleLabClick = { vm.navigate(StudioDestination.STYLE_LAB) },
                    onOpenAiClick = { vm.navigate(StudioDestination.AI) },
                    onOpenProject = { vm.openProject(it) },
                    onRenameProject = { renameTarget = it },
                    onDuplicateProject = { vm.duplicateProject(it) },
                    onDeleteProject = { vm.deleteProject(it) },
                    onRestoreBackup = { vm.restoreBackup(it) },
                    modifier = mod
                )
                StudioDestination.EDITOR -> {
                    val proj = activeProject ?: projects.firstOrNull()
                    if (proj != null) {
                        EditorScreen(
                            project = proj,
                            renderer = vm.renderer,
                            selectedLayerId = selectedLayerId,
                            playheadMs = playheadMs,
                            isPlaying = isPlaying,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            showSafeArea = settings.showSafeArea,
                            hasCopiedEffects = copiedEffects.isNotEmpty(),
                            hasCopiedKeyframe = copiedKeyframe != null,
                            onBackToProjects = { vm.navigate(StudioDestination.PROJECTS) },
                            onUndo = { vm.undo() },
                            onRedo = { vm.redo() },
                            onSave = { vm.saveNow() },
                            onOpenExport = { showExportDialog = true },
                            onTogglePlay = { vm.togglePlayback() },
                            onStepFrame = { vm.stepFrame(it) },
                            onSeek = { vm.seekTo(it) },
                            onToggleSafeArea = { vm.updateSettings { s -> s.copy(showSafeArea = !s.showSafeArea) } },
                            onSelectLayer = { vm.selectLayer(it) },
                            onOpenAddLayer = { showAddLayerDialog = true },
                            onSplitLayer = { vm.splitSelectedLayer() },
                            onDuplicateLayer = { vm.duplicateSelectedLayer() },
                            onDeleteLayer = { vm.deleteSelectedLayer() },
                            onSyncBeats = { vm.regenerateBeatGrid(134) },
                            onUpdateLayer = { id, rec, fn -> vm.updateLayer(id, rec, fn) },
                            onAddKeyframe = { id, p, v, c -> vm.addKeyframeAtPlayhead(id, p, v, c) },
                            onUpdateKeyframeEasing = { id, k, c -> vm.updateKeyframeEasing(id, k, c) },
                            onDeleteKeyframe = { id, k -> vm.deleteKeyframe(id, k) },
                            onCopyKeyframe = { vm.copyKeyframe(it) },
                            onPasteKeyframe = { vm.pasteKeyframe(it) },
                            onToggleEffect = { id, fx -> vm.toggleEffect(id, fx) },
                            onRemoveEffect = { id, fx -> vm.removeEffect(id, fx) },
                            onUpdateEffectParam = { id, fx, k, v -> vm.updateEffectParam(id, fx, k, v) },
                            onReorderEffect = { id, fx, d -> vm.reorderEffect(id, fx, d) },
                            onCopyEffects = { vm.copyEffectsFromLayer(it) },
                            onPasteEffects = { vm.pasteEffectsToLayer(it) },
                            onOpenEffectsBrowser = { vm.navigate(StudioDestination.EFFECTS) },
                            onOpenShapePicker = { showShapePicker = true },
                            onSavePreset = { n, c -> vm.saveCurrentLayerAsPreset(n, c) },
                            onMoveOrder = { id, d -> vm.moveLayerOrder(id, d) },
                            rippleEnabled = settings.rippleEditEnabled,
                            onToggleRipple = { vm.updateSettings { s -> s.copy(rippleEditEnabled = !s.rippleEditEnabled) } },
                            onOpenStudio = { vm.navigate(it) },
                            modifier = mod
                        )
                    }
                }
                StudioDestination.AUTO_HEADBOP -> AutoHeadbopScreen(
                    renderer = hbVm.previewRenderer,
                    clips = hbClips,
                    clipMoments = hbClipMoments,
                    audioAsset = hbAudioAsset,
                    musicReport = hbMusicReport,
                    allPresets = remember(hbCustomPresets) { hbVm.allPresets() },
                    selectedCategory = hbCategory,
                    selectedPreset = hbPreset,
                    referenceProfiles = styleProfiles,
                    selectedReferenceStyle = hbRefStyle,
                    config = hbConfig,
                    report = hbReport,
                    playheadMs = hbPlayheadMs,
                    isPlaying = hbIsPlaying,
                    isBusy = hbIsBusy,
                    busyLabel = hbBusyLabel,
                    aiNote = hbAiNote,
                    onPickClips = { headbopClipsPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                    onRemoveClip = { hbVm.removeClip(it) },
                    onPickMusic = { headbopMusicPicker.launch(arrayOf("audio/*")) },
                    onSelectCategory = { hbVm.setCategoryFilter(it) },
                    onSelectPreset = { hbVm.selectPreset(it) },
                    onSelectReferenceStyle = { hbVm.selectReferenceStyle(it) },
                    onUpdateConfig = { hbVm.updateConfig(it) },
                    onGenerate = { hbVm.generateHeadbop(it) },
                    onRegenerate = { hbVm.regenerate() },
                    onMakeStronger = { hbVm.makeStronger() },
                    onMakeSmoother = { hbVm.makeSmoother() },
                    onMoreMovement = { hbVm.moreMovement() },
                    onLessMovement = { hbVm.lessMovement() },
                    onToggleBassSync = { hbVm.toggleBassSyncOnly() },
                    onCycleStyle = { hbVm.cycleStyle() },
                    onTogglePlay = { hbVm.togglePlay() },
                    onSeek = { hbVm.seekTo(it) },
                    onSaveCustomPreset = { n, c -> hbVm.saveCustomPreset(n, c) },
                    onSharePresetJson = { hbVm.presetShareJson() },
                    onApplyToTimeline = { proj ->
                        vm.openAndSaveGeneratedProject(proj, "Opened editable Auto Headbop edit in Timeline")
                    },
                    modifier = mod
                )
                StudioDestination.PANZOID -> PanzoidScreen(
                    renderer = vm.panzoidRenderer,
                    activeProject = activePanzoid,
                    savedProjects = panzoidProjects,
                    playheadMs = panzoidPlayheadMs,
                    isPlaying = panzoidPlaying,
                    canUndo = panzoidCanUndo,
                    canRedo = panzoidCanRedo,
                    aiState = panzoidAiState,
                    isExporting = isPanzoidExporting,
                    exportProgress = panzoidExportProgress,
                    exportResult = panzoidExportResult,
                    onImportFile = { panzoidImportPicker.launch(arrayOf("*/*")) },
                    onOpenProject = { p, copy -> vm.openPanzoidProject(p, copy) },
                    onMutate = { rec, fn -> vm.mutatePanzoid(rec, fn) },
                    onUndo = { vm.panzoidUndo() },
                    onRedo = { vm.panzoidRedo() },
                    onSaveVersion = { vm.savePanzoidVersion() },
                    onDuplicateProject = { vm.duplicatePanzoidProject(it) },
                    onDeleteProject = { vm.deletePanzoidProject(it) },
                    onTogglePlay = { vm.togglePanzoidPlay() },
                    onSeek = { vm.seekPanzoid(it) },
                    onRunAiPrompt = { vm.runPanzoidAiPrompt(it) },
                    onStartExport = { fmt, sc -> vm.exportPanzoid(fmt, sc) },
                    onCancelExport = { vm.cancelPanzoidExport() },
                    onClearExportResult = { vm.clearPanzoidExportResult() },
                    onSendToTimeline = { vm.sendPanzoidToTimeline() },
                    modifier = mod
                )
                StudioDestination.MEDIA -> MediaScreen(
                    assets = activeProject?.mediaAssets.orEmpty(),
                    onPickVisualMedia = { visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                    onPickAudio = { audioPicker.launch(arrayOf("audio/*")) },
                    onPick3DModel = { model3dPicker.launch(arrayOf("*/*")) },
                    onRelinkAsset = { id ->
                        relinkAssetId = id
                        relinkPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    onAddAssetToTimeline = { asset -> vm.addLayer(asset.assetType, mediaAsset = asset) },
                    modifier = mod
                )
                StudioDestination.EFFECTS -> EffectsScreen(
                    selectedLayerName = activeProject?.activeComposition?.layers?.firstOrNull { it.id == selectedLayerId }?.name,
                    onApplyEffect = { fxId -> vm.addEffectToSelected(fxId); vm.navigate(StudioDestination.EDITOR) },
                    modifier = mod
                )
                StudioDestination.AI -> VyraAiScreen(
                    projectName = activeProject?.name ?: "Active Project",
                    aiState = aiState,
                    activityHistory = aiActivity.filter { it.projectId == activeProject?.id },
                    onSendPrompt = { vm.runAiEditPrompt(it) },
                    onAttachImage = { aiImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onAcceptActivity = { vm.acceptAiActivity(it) },
                    onRejectActivity = { vm.rejectAiActivity(it) },
                    onOpenEditor = { vm.navigate(StudioDestination.EDITOR) },
                    modifier = mod
                )
                StudioDestination.STYLE_LAB -> StyleLabScreen(
                    state = styleLabState,
                    onFieldsChange = { u, r, n -> vm.updateStyleLabFields(u, r, n) },
                    onCheckUrl = { vm.inspectReferenceUrl() },
                    onUploadVideo = { styleVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    onUploadImages = { styleImagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onRunAnalysis = { vm.runStyleLabAnalysis() },
                    onApplyGenerated = { vm.applyStyleToActiveProject(it) },
                    modifier = mod
                )
                StudioDestination.STYLE_LIBRARY -> StyleLibraryScreen(
                    profiles = styleProfiles,
                    onApplyStyle = { vm.applyStyleToActiveProject(it) },
                    onDuplicateStyle = { vm.duplicateStyleProfile(it) },
                    onDeleteStyle = { vm.deleteStyleProfile(it) },
                    onOpenStyleLab = { p -> vm.updateStyleLabFields(url = p.referenceUrl, name = p.name); vm.navigate(StudioDestination.STYLE_LAB) },
                    modifier = mod
                )
                StudioDestination.PRESETS -> PresetsScreen(
                    presets = presets,
                    onToggleFavorite = { vm.togglePresetFavorite(it) },
                    onApplyPreset = { vm.applyPreset(it) },
                    modifier = mod
                )
                StudioDestination.EXTENSIONS -> ExtensionsScreen(
                    extensions = extensions,
                    onToggleExtension = { vm.toggleExtension(it) },
                    onRemoveExtension = { vm.removeExtension(it) },
                    onImportExtension = { extensionImportPicker.launch(arrayOf("application/json", "text/*")) },
                    onOpenAeBridge = { vm.setShowAeScriptDialog(true) },
                    modifier = mod
                )
                StudioDestination.SETTINGS -> SettingsScreen(
                    settings = settings,
                    backups = backups,
                    onUpdateSettings = { vm.updateSettings(it) },
                    onRestoreBackup = { vm.restoreBackup(it) },
                    onClearCaches = { vm.renderer.clearCaches(); vm.showToast("Frame cache cleared") },
                    modifier = mod
                )
                StudioDestination.COLOR_LAB -> ColorLabScreen(
                    sourceBitmap = colorFrame,
                    customLuts = customLuts,
                    onPickImage = { colorFramePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onImportLut = { lutPicker.launch(arrayOf("*/*")) },
                    onApplyToProject = { vm.applyColorGradeToSelected(it); vm.navigate(StudioDestination.EDITOR) },
                    modifier = mod
                )
                StudioDestination.GREEN_SCREEN -> GreenScreenStudioScreen(
                    sourceBitmap = colorFrame,
                    onPickImage = { colorFramePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onApplyChroma = { vm.applyChromaToSelected(it); vm.navigate(StudioDestination.EDITOR) },
                    modifier = mod
                )
                StudioDestination.AUDIO_STUDIO -> AudioStudioScreen(
                    musicReport = musicReport,
                    isAnalyzingAudio = isAnalyzingAudio,
                    onAnalyzeAudioFile = { audioIntelPicker.launch(arrayOf("audio/*")) },
                    onSyncBeatsToTimeline = { rep -> vm.applyBeatMarkersFromReport(rep.beatsMs, rep.bpm) },
                    onApplyMix = { vm.applyAudioMixToSelected(it) },
                    modifier = mod
                )
                StudioDestination.NODE_COMPOSITOR -> NodeCompositorScreen(
                    graph = nodeGraph,
                    onUpdateGraph = { expVm.updateNodeGraph(it) },
                    modifier = mod
                )
                StudioDestination.MOTION_TRACKER -> MotionTrackerScreen(
                    trackData = motionTrack,
                    isTracking = isTracking,
                    onRunTrackOnVideo = { x, y ->
                        pendingTrackTarget = x to y
                        trackVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onSmoothTrack = { expVm.smoothTrack(it) },
                    onAttachToLayer = { vm.attachMotionTrackToSelected(it) },
                    modifier = mod
                )
                StudioDestination.ROTO_STUDIO -> RotoStudioScreen(
                    onApplyMask = { vm.applyRotoMaskToSelected(it) },
                    modifier = mod
                )
                StudioDestination.VELOCITY_STUDIO -> VelocityStudioScreen(
                    onApplyVelocityCurve = { pts, name -> vm.applyVelocityToSelected(pts, name) },
                    modifier = mod
                )
                StudioDestination.TITLE_DESIGNER -> TitleDesignerScreen(
                    onAddTitleToTimeline = { vm.addTitleFromDesigner(it) },
                    modifier = mod
                )
                StudioDestination.SUBTITLE_STUDIO -> SubtitleStudioScreen(
                    track = subtitleTrack,
                    isTranslating = isTranslating,
                    onUpdateTrack = { expVm.updateSubtitleTrack(it) },
                    onImportSrt = { srtPicker.launch(arrayOf("*/*")) },
                    onExportSrt = { t, tr -> expVm.exportSrt(t, tr) },
                    onTranslateCues = { expVm.translateSubtitles(it) },
                    onApplySubtitlesToTimeline = { vm.syncSubtitlesToTimeline(it) },
                    modifier = mod
                )
                StudioDestination.SCREEN_RECORDER -> ScreenRecorderScreen(
                    recordings = recordings,
                    onImportToTimeline = { vm.importRecordingToTimeline(it) },
                    onDeleteRecording = { expVm.deleteRecording(it) },
                    modifier = mod
                )
                StudioDestination.BATCH_PROCESSOR -> BatchProcessorScreen(
                    items = batchItems,
                    isRunning = isBatchRunning,
                    onPickBatchImages = { op, target ->
                        pendingBatchSpec = op to target
                        batchImagesPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRunBatch = { expVm.runBatchQueue() },
                    onClearBatch = { expVm.clearBatchQueue() },
                    modifier = mod
                )
                StudioDestination.RENDER_MANAGER -> RenderManagerScreen(
                    jobs = renderJobs,
                    onEnqueuePreset = { name, w, h, fps, mbps, alpha ->
                        val p = activeProject ?: projects.firstOrNull()
                        if (p != null) expVm.enqueueRenderJob(p, name, w, h, fps, mbps, alpha)
                    },
                    onStartQueue = { expVm.processRenderQueue(projects) },
                    onRetryJob = { expVm.retryRenderJob(it) },
                    onDeleteJob = { expVm.deleteRenderJob(it) },
                    modifier = mod
                )
                StudioDestination.CLOUD, StudioDestination.COMMUNITY, StudioDestination.MARKET, StudioDestination.COLLABORATION -> {
                    val user = currentUser
                    if (user == null) {
                        CloudSignInGate(
                            title = destination.label,
                            subtitle = "Sign in with Google to access ${destination.label}, sync editable projects, publish assets, and collaborate live.",
                            onSignInClick = startGoogleSignIn,
                            modifier = mod
                        )
                    } else {
                        // Strict auth-gated ViewModel lifecycle keyed by uid
                        key(user.uid) {
                            val cloudVm: CloudViewModel = viewModel(
                                key = user.uid,
                                factory = CloudViewModel.Factory(cloudRepo, user.uid)
                            )
                            when (destination) {
                                StudioDestination.CLOUD -> VyraCloudScreen(
                                    cloudVm = cloudVm,
                                    activeProject = activeProject,
                                    userEmail = user.email,
                                    onRestoreCloudJson = { vm.restoreProjectFromCloudJson(it) },
                                    onSignOut = { GoogleAuthManager.signOut(context, scope) { vm.showToast("Signed out.") } },
                                    modifier = mod
                                )
                                StudioDestination.COMMUNITY -> VyraCommunityScreen(cloudVm = cloudVm, modifier = mod)
                                StudioDestination.MARKET -> VyraMarketScreen(cloudVm = cloudVm, modifier = mod)
                                else -> CollaborationScreen(
                                    cloudVm = cloudVm,
                                    activeProject = activeProject,
                                    currentPlayheadMs = playheadMs,
                                    modifier = mod
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(containerColor = VyraPanel) {
                    Spacer(Modifier.height(6.dp))
                    railDestinations.forEach { dest ->
                        NavigationRailItem(
                            selected = destination == dest,
                            onClick = { vm.navigate(dest) },
                            icon = { Icon(destIcon(dest), contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    screenContent(Modifier.fillMaxSize())
                    SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
                }
            }
        } else {
            Scaffold(
                containerColor = VyraObsidian,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VyraPanel)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            secondaryTabs.forEach { dest ->
                                val active = destination == dest
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) VyraViolet.copy(alpha = 0.25f) else Color.Transparent)
                                        .clickable { vm.navigate(dest) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(destIcon(dest), contentDescription = dest.label, modifier = Modifier.size(14.dp), tint = if (active) VyraCyan else VyraTextSecondary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(dest.label, style = MaterialTheme.typography.labelSmall.copy(color = if (active) VyraCyan else VyraTextSecondary))
                                }
                            }
                        }
                        NavigationBar(containerColor = VyraPanel, tonalElevation = 0.dp) {
                            primaryTabs.forEach { dest ->
                                NavigationBarItem(
                                    selected = destination == dest,
                                    onClick = { vm.navigate(dest) },
                                    icon = { Icon(destIcon(dest), contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                screenContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }

        AnimatedVisibility(visible = showSplash, exit = fadeOut()) {
            Box(
                modifier = Modifier.fillMaxSize().background(VyraObsidian),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VyraWordmark()
                    Spacer(Modifier.height(10.dp))
                    Text("AI-Powered Motion Graphics Engine", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(onDismiss = { showNewProjectDialog = false }, onCreate = { n, w, h, f, d -> vm.createNewProject(n, w, h, f, d) })
    }
    if (showAddLayerDialog) {
        AddLayerDialog(onDismiss = { showAddLayerDialog = false }, onSelectType = { t -> if (t == LayerType.SHAPE) showShapePicker = true else vm.addLayer(t) })
    }
    if (showShapePicker) {
        ShapePickerDialog(
            onDismiss = { showShapePicker = false },
            onSelectShape = { id, cat ->
                val active = activeProject?.activeComposition?.layers?.firstOrNull { it.id == selectedLayerId }
                if (active != null && active.type == LayerType.SHAPE && destination == StudioDestination.EDITOR) {
                    vm.updateLayer(active.id, true) { it.copy(shapeProps = it.shapeProps?.copy(shapeId = id, category = cat)) }
                } else {
                    vm.addLayer(LayerType.SHAPE, shapeId = id)
                }
            }
        )
    }
    if (showExportDialog) {
        ExportDialog(
            isExporting = isExporting,
            progress = exportProgress,
            result = exportResult,
            onStartExport = { vm.startExport(it) },
            onCancel = { vm.cancelExport() },
            onDismiss = { vm.clearExportResult(); showExportDialog = false }
        )
    }
    importReport?.let { rep -> ImportReportDialog(report = rep, onDismiss = { vm.dismissImportReport() }) }
    panzoidImportReport?.let { rep -> PanzoidImportReportDialog(report = rep, onDismiss = { vm.dismissPanzoidImportReport() }) }
    if (showAeScript) AeCompanionScriptDialog(onDismiss = { vm.setShowAeScriptDialog(false) })
    renameTarget?.let { target ->
        var txt by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = { OutlinedTextField(value = txt, onValueChange = { txt = it }, singleLine = true) },
            confirmButton = { Button(onClick = { vm.renameProject(target, txt); renameTarget = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}
