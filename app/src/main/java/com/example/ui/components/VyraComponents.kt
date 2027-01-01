package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CompositionRenderer
import com.example.model.Composition
import com.example.model.EasingCurve
import com.example.model.InterpolationType
import com.example.model.LayerType
import com.example.model.MediaAsset
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCanvasVoid
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraTrack3D
import com.example.ui.theme.VyraTrackAdjust
import com.example.ui.theme.VyraTrackAudio
import com.example.ui.theme.VyraTrackCamera
import com.example.ui.theme.VyraTrackGroup
import com.example.ui.theme.VyraTrackImage
import com.example.ui.theme.VyraTrackNull
import com.example.ui.theme.VyraTrackShape
import com.example.ui.theme.VyraTrackSolid
import com.example.ui.theme.VyraTrackText
import com.example.ui.theme.VyraTrackVideo
import com.example.ui.theme.VyraViolet

fun layerTrackColor(type: LayerType): Color = when (type) {
    LayerType.VIDEO -> VyraTrackVideo
    LayerType.AUDIO -> VyraTrackAudio
    LayerType.IMAGE -> VyraTrackImage
    LayerType.TEXT -> VyraTrackText
    LayerType.SHAPE -> VyraTrackShape
    LayerType.SOLID -> VyraTrackSolid
    LayerType.ADJUSTMENT -> VyraTrackAdjust
    LayerType.NULL -> VyraTrackNull
    LayerType.GROUP -> VyraTrackGroup
    LayerType.MODEL_3D -> VyraTrack3D
    LayerType.CAMERA -> VyraTrackCamera
}

fun parseHexColor(hex: String, fallback: Color = VyraCyan): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun VyraWordmark(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(VyraCyan, VyraViolet))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "V",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF06070A)
                )
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "VYRA",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = VyraTextPrimary
            )
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "STUDIO",
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.6.sp,
                color = VyraCyan
            )
        )
    }
}

@Composable
fun StatusBadge(
    label: String,
    accent: Color = VyraCyan,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = accent),
            maxLines = 1
        )
    }
}

/**
 * Live Hardware-Accelerated Canvas Viewport powered by CompositionRenderer (1:1 parity with MP4 export).
 */
@Composable
fun CompositionViewport(
    renderer: CompositionRenderer,
    composition: Composition,
    assets: List<MediaAsset>,
    timeMs: Long,
    beatMarkersMs: List<Long>,
    selectedLayerId: String?,
    showSafeArea: Boolean,
    modifier: Modifier = Modifier
) {
    val aspect = (composition.width.toFloat() / composition.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.0f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(VyraCanvasVoid)
            .padding(vertical = 6.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, VyraBorder, RoundedCornerShape(8.dp))
        ) {
            val w = size.width.toInt().coerceAtLeast(1)
            val h = size.height.toInt().coerceAtLeast(1)
            renderer.renderFrame(
                canvas = drawContext.canvas.nativeCanvas,
                width = w,
                height = h,
                comp = composition,
                assets = assets,
                timeMs = timeMs,
                beatMarkersMs = beatMarkersMs,
                showOverlays = true,
                showSafeArea = showSafeArea,
                selectedLayerId = selectedLayerId
            )
        }
    }
}

/**
 * Interactive Cubic Bézier Graph Editor with draggable control handles.
 */
@Composable
fun CurveGraphEditor(
    curve: EasingCurve,
    onCurveChange: (EasingCurve) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VyraPanelElevated)
            .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Easing Curve · ${curve.type.label}", style = MaterialTheme.typography.titleSmall)
            Text(
                "(${"%.2f".format(curve.x1)}, ${"%.2f".format(curve.y1)}, ${"%.2f".format(curve.x2)}, ${"%.2f".format(curve.y2)})",
                style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan)
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(VyraCanvasVoid)
                .pointerInput(curve) {
                    detectDragGestures { change, _ ->
                        val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val d1 = (nx - curve.x1) * (nx - curve.x1) + (ny - curve.y1) * (ny - curve.y1)
                        val d2 = (nx - curve.x2) * (nx - curve.x2) + (ny - curve.y2) * (ny - curve.y2)
                        if (d1 <= d2) {
                            onCurveChange(curve.copy(type = InterpolationType.BEZIER, x1 = nx, y1 = ny))
                        } else {
                            onCurveChange(curve.copy(type = InterpolationType.BEZIER, x2 = nx, y2 = ny))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val w = size.width
                val h = size.height
                // Subtle grid
                for (i in 1..3) {
                    val f = i / 4f
                    drawLine(VyraBorder, Offset(w * f, 0f), Offset(w * f, h), 1f)
                    drawLine(VyraBorder, Offset(0f, h * f), Offset(w, h * f), 1f)
                }
                val start = Offset(0f, h)
                val end = Offset(w, 0f)
                val c1 = Offset(curve.x1 * w, (1f - curve.y1) * h)
                val c2 = Offset(curve.x2 * w, (1f - curve.y2) * h)

                drawLine(VyraViolet.copy(alpha = 0.6f), start, c1, 2f)
                drawLine(VyraCyan.copy(alpha = 0.6f), end, c2, 2f)

                val p = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                }
                drawPath(p, color = VyraCyan, style = Stroke(width = 4f))
                drawCircle(VyraViolet, 8f, c1)
                drawCircle(Color.White, 4f, c1)
                drawCircle(VyraCyan, 8f, c2)
                drawCircle(Color.White, 4f, c2)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Drag handles to sculpt velocity acceleration",
            style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
        )
    }
}
