package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import com.example.model.CompositorNode
import com.example.model.NodeConnection
import com.example.model.NodeGraph
import com.example.model.NodeType
import java.util.UUID
import kotlin.math.sin

/**
 * Real Directed Acyclic Graph (DAG) node compositor evaluator.
 * Evaluates connected Video/Image/Text/Transform/Color/Mask/Blend/FX/Audio-Reactive/Math -> Output nodes
 * into a live preview Bitmap.
 */
object NodeCompositorEngine {

    fun createDefaultGraph(projectId: String): NodeGraph {
        val vid = CompositorNode(id = "n_vid", type = NodeType.VIDEO, label = "Source Footage", x = 0.08f, y = 0.25f)
        val txt = CompositorNode(id = "n_txt", type = NodeType.TEXT, label = "Title Overlay", x = 0.08f, y = 0.68f, stringParam = "VYRA")
        val clr = CompositorNode(id = "n_clr", type = NodeType.COLOR, label = "Contrast Grade", x = 0.36f, y = 0.25f, paramA = 1.25f, paramB = 1.15f)
        val aud = CompositorNode(id = "n_aud", type = NodeType.AUDIO_REACTIVE, label = "Bass Pulse", x = 0.36f, y = 0.68f, paramA = 0.7f, paramB = 132f)
        val bld = CompositorNode(id = "n_bld", type = NodeType.BLEND, label = "Screen Blend", x = 0.64f, y = 0.44f, stringParam = "SCREEN")
        val out = CompositorNode(id = "n_out", type = NodeType.OUTPUT, label = "Comp Output", x = 0.88f, y = 0.44f)
        return NodeGraph(
            projectId = projectId,
            name = "Cinema Node Graph",
            nodes = listOf(vid, txt, clr, aud, bld, out),
            connections = listOf(
                NodeConnection(fromNodeId = vid.id, toNodeId = clr.id),
                NodeConnection(fromNodeId = clr.id, toNodeId = bld.id),
                NodeConnection(fromNodeId = txt.id, toNodeId = aud.id),
                NodeConnection(fromNodeId = aud.id, toNodeId = bld.id),
                NodeConnection(fromNodeId = bld.id, toNodeId = out.id)
            )
        )
    }

    fun evaluateGraph(graph: NodeGraph, width: Int = 360, height: Int = 202, timeMs: Long = 1200L): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.parseColor("#0A0B0E"))

        val nodeMap = graph.nodes.associateBy { it.id }
        val outNode = graph.nodes.firstOrNull { it.type == NodeType.OUTPUT } ?: return output
        val cache = mutableMapOf<String, Bitmap>()

        fun eval(nodeId: String, visited: MutableSet<String>): Bitmap {
            cache[nodeId]?.let { return it }
            if (!visited.add(nodeId)) return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val node = nodeMap[nodeId] ?: return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val upstream = graph.connections
                .filter { it.toNodeId == nodeId }
                .mapNotNull { nodeMap[it.fromNodeId]?.let { n -> eval(n.id, visited.toMutableSet()) } }

            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)

            if (!node.enabled && upstream.isNotEmpty()) {
                c.drawBitmap(upstream.first(), 0f, 0f, null)
                cache[nodeId] = bmp
                return bmp
            }

            when (node.type) {
                NodeType.VIDEO, NodeType.IMAGE -> {
                    val grad = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, width.toFloat(), height.toFloat(),
                            intArrayOf(Color.parseColor("#0B132B"), Color.parseColor("#1C2541"), Color.parseColor("#007EA7")),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), grad)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B82F6"); alpha = 140 }
                    c.drawCircle(width * 0.32f, height * 0.45f, height * 0.28f, p)
                }
                NodeType.TEXT -> {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = height * 0.28f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        setShadowLayer(12f, 0f, 0f, Color.parseColor("#00E5FF"))
                    }
                    c.drawText(node.stringParam.ifBlank { "VYRA" }, width / 2f, height * 0.6f, p)
                }
                NodeType.COLOR -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        val contrast = node.paramA.coerceIn(0.4f, 2.2f)
                        val sat = node.paramB.coerceIn(0f, 2.5f)
                        val t = (-0.5f * contrast + 0.5f) * 255f
                        val cm = ColorMatrix().apply { setSaturation(sat) }
                        cm.postConcat(ColorMatrix(floatArrayOf(contrast,0f,0f,0f,t, 0f,contrast,0f,0f,t, 0f,0f,contrast,0f,t, 0f,0f,0f,1f,0f)))
                        c.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
                    }
                }
                NodeType.TRANSFORM -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        c.save()
                        val sc = node.paramA.coerceIn(0.3f, 2.2f)
                        c.scale(sc, sc, width / 2f, height / 2f)
                        c.rotate(node.paramB * 45f, width / 2f, height / 2f)
                        c.drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                        c.restore()
                    }
                }
                NodeType.MASK -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        val path = Path().apply {
                            addCircle(width / 2f, height / 2f, height * (0.25f + node.paramA.coerceIn(0.1f, 0.9f) * 0.3f), Path.Direction.CW)
                        }
                        c.clipPath(path)
                        c.drawBitmap(src, 0f, 0f, null)
                    }
                }
                NodeType.AUDIO_REACTIVE -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        val bpm = node.paramB.coerceIn(70f, 180f)
                        val phase = ((timeMs / 1000f) * (bpm / 60f) * Math.PI * 2).toFloat()
                        val pulse = 1f + (sin(phase) * 0.5f + 0.5f) * 0.16f * node.paramA.coerceIn(0f, 1.5f)
                        c.save()
                        c.scale(pulse, pulse, width / 2f, height / 2f)
                        c.drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                        c.restore()
                    }
                }
                NodeType.EFFECT -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        c.drawBitmap(src, 0f, 0f, null)
                        val tint = Paint().apply {
                            color = Color.parseColor("#00E5FF")
                            alpha = (node.paramA.coerceIn(0f, 1f) * 90).toInt()
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
                        }
                        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tint)
                    }
                }
                NodeType.MATH -> {
                    val src = upstream.firstOrNull()
                    if (src != null) {
                        val gain = node.paramA.coerceIn(0.2f, 2f)
                        val cm = ColorMatrix(floatArrayOf(gain,0f,0f,0f,0f, 0f,gain,0f,0f,0f, 0f,0f,gain,0f,0f, 0f,0f,0f,1f,0f))
                        c.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
                    }
                }
                NodeType.BLEND -> {
                    upstream.firstOrNull()?.let { c.drawBitmap(it, 0f, 0f, null) }
                    if (upstream.size >= 2) {
                        val mode = when (node.stringParam.uppercase()) {
                            "MULTIPLY" -> PorterDuff.Mode.MULTIPLY
                            "ADD" -> PorterDuff.Mode.ADD
                            "DARKEN" -> PorterDuff.Mode.DARKEN
                            "LIGHTEN" -> PorterDuff.Mode.LIGHTEN
                            else -> PorterDuff.Mode.SCREEN
                        }
                        c.drawBitmap(upstream[1], 0f, 0f, Paint().apply {
                            xfermode = PorterDuffXfermode(mode)
                        })
                    }
                }
                NodeType.OUTPUT -> {
                    upstream.firstOrNull()?.let { c.drawBitmap(it, 0f, 0f, null) }
                }
            }
            cache[nodeId] = bmp
            return bmp
        }

        val result = eval(outNode.id, mutableSetOf())
        canvas.drawBitmap(result, 0f, 0f, null)
        cache.values.distinct().forEach { if (it != output) it.recycle() }
        return output
    }

    fun addNode(graph: NodeGraph, type: NodeType): NodeGraph {
        val count = graph.nodes.size
        val node = CompositorNode(
            id = "n_${UUID.randomUUID().toString().take(6)}",
            type = type,
            label = type.label,
            x = (0.18f + (count % 4) * 0.2f).coerceIn(0.1f, 0.85f),
            y = (0.22f + ((count / 4) % 3) * 0.26f).coerceIn(0.15f, 0.82f),
            paramA = 1.0f,
            paramB = if (type == NodeType.AUDIO_REACTIVE) 130f else 0f,
            stringParam = if (type == NodeType.TEXT) "NODE TXT" else if (type == NodeType.BLEND) "SCREEN" else ""
        )
        return graph.copy(nodes = graph.nodes + node, updatedAtMs = System.currentTimeMillis())
    }
}
