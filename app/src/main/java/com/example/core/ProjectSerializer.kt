package com.example.core

import com.example.model.AiActivityItem
import com.example.model.CustomLut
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
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object ProjectSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val projectAdapter = moshi.adapter(VyraProject::class.java)
    private val styleAdapter = moshi.adapter(StyleProfile::class.java)
    private val presetAdapter = moshi.adapter(VyraPreset::class.java)
    private val extensionAdapter = moshi.adapter(VyraExtension::class.java)
    private val activityAdapter = moshi.adapter(AiActivityItem::class.java)
    private val panzoidAdapter = moshi.adapter(PanzoidProject::class.java)
    private val folderAdapter = moshi.adapter(ProjectFolder::class.java)
    private val nodeGraphAdapter = moshi.adapter(NodeGraph::class.java)
    private val renderJobAdapter = moshi.adapter(RenderJob::class.java)
    private val recordingAdapter = moshi.adapter(ScreenRecordingItem::class.java)
    private val subtitleTrackAdapter = moshi.adapter(SubtitleTrack::class.java)
    private val workspaceAdapter = moshi.adapter(WorkspaceConfig::class.java)
    private val lutAdapter = moshi.adapter(CustomLut::class.java)

    fun toJson(project: VyraProject): String = projectAdapter.toJson(project)
    fun projectFromJson(json: String): VyraProject? = runCatching { projectAdapter.fromJson(json) }.getOrNull()

    fun toJson(style: StyleProfile): String = styleAdapter.toJson(style)
    fun styleFromJson(json: String): StyleProfile? = runCatching { styleAdapter.fromJson(json) }.getOrNull()

    fun toJson(preset: VyraPreset): String = presetAdapter.toJson(preset)
    fun presetFromJson(json: String): VyraPreset? = runCatching { presetAdapter.fromJson(json) }.getOrNull()

    fun toJson(extension: VyraExtension): String = extensionAdapter.toJson(extension)
    fun extensionFromJson(json: String): VyraExtension? = runCatching { extensionAdapter.fromJson(json) }.getOrNull()

    fun toJson(activity: AiActivityItem): String = activityAdapter.toJson(activity)
    fun activityFromJson(json: String): AiActivityItem? = runCatching { activityAdapter.fromJson(json) }.getOrNull()

    fun toJson(panzoid: PanzoidProject): String = panzoidAdapter.toJson(panzoid)
    fun panzoidFromJson(json: String): PanzoidProject? = runCatching { panzoidAdapter.fromJson(json) }.getOrNull()

    fun toJson(folder: ProjectFolder): String = folderAdapter.toJson(folder)
    fun folderFromJson(json: String): ProjectFolder? = runCatching { folderAdapter.fromJson(json) }.getOrNull()

    fun toJson(graph: NodeGraph): String = nodeGraphAdapter.toJson(graph)
    fun nodeGraphFromJson(json: String): NodeGraph? = runCatching { nodeGraphAdapter.fromJson(json) }.getOrNull()

    fun toJson(job: RenderJob): String = renderJobAdapter.toJson(job)
    fun renderJobFromJson(json: String): RenderJob? = runCatching { renderJobAdapter.fromJson(json) }.getOrNull()

    fun toJson(item: ScreenRecordingItem): String = recordingAdapter.toJson(item)
    fun recordingFromJson(json: String): ScreenRecordingItem? = runCatching { recordingAdapter.fromJson(json) }.getOrNull()

    fun toJson(track: SubtitleTrack): String = subtitleTrackAdapter.toJson(track)
    fun subtitleTrackFromJson(json: String): SubtitleTrack? = runCatching { subtitleTrackAdapter.fromJson(json) }.getOrNull()

    fun toJson(ws: WorkspaceConfig): String = workspaceAdapter.toJson(ws)
    fun workspaceFromJson(json: String): WorkspaceConfig? = runCatching { workspaceAdapter.fromJson(json) }.getOrNull()

    fun toJson(lut: CustomLut): String = lutAdapter.toJson(lut)
    fun lutFromJson(json: String): CustomLut? = runCatching { lutAdapter.fromJson(json) }.getOrNull()
}
