package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AnimatedProperty
import com.example.model.BlendModeType
import com.example.model.EasingCurve
import com.example.model.EffectsCatalog
import com.example.model.InterpolationType
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.LayerType
import com.example.model.PhysicsConfig
import com.example.ui.components.CurveGraphEditor
import com.example.ui.components.StatusBadge
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun EditorInspectorPanel(
    layer: Layer,
    allLayers: List<Layer>,
    playheadMs: Long,
    hasCopiedEffects: Boolean,
    hasCopiedKeyframe: Boolean,
    onUpdateLayer: (Boolean, (Layer) -> Layer) -> Unit,
    onAddKeyframe: (AnimatedProperty, Float, EasingCurve) -> Unit,
    onUpdateKeyframeEasing: (String, EasingCurve) -> Unit,
    onDeleteKeyframe: (String) -> Unit,
    onCopyKeyframe: (Keyframe) -> Unit,
    onPasteKeyframe: () -> Unit,
    onToggleEffect: (String) -> Unit,
    onRemoveEffect: (String) -> Unit,
    onUpdateEffectParam: (String, String, Float) -> Unit,
    onReorderEffect: (String, Int) -> Unit,
    onCopyEffects: () -> Unit,
    onPasteEffects: () -> Unit,
    onOpenEffectsBrowser: () -> Unit,
    onOpenShapePicker: () -> Unit,
    onSavePreset: (String, String) -> Unit,
    onMoveOrder: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Transform", "Curve", "Effects", "Content", "Physics", "3D/Audio")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(VyraPanel)
            .border(1.dp, VyraBorder)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(title, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedTab) {
                0 -> TransformInspector(layer, allLayers, onUpdateLayer, onAddKeyframe, onMoveOrder)
                1 -> CurveAndKeyframesInspector(
                    layer = layer,
                    hasCopiedKeyframe = hasCopiedKeyframe,
                    onAddKeyframe = onAddKeyframe,
                    onUpdateKeyframeEasing = onUpdateKeyframeEasing,
                    onDeleteKeyframe = onDeleteKeyframe,
                    onCopyKeyframe = onCopyKeyframe,
                    onPasteKeyframe = onPasteKeyframe
                )
                2 -> EffectsStackInspector(
                    layer = layer,
                    hasCopiedEffects = hasCopiedEffects,
                    onToggle = onToggleEffect,
                    onRemove = onRemoveEffect,
                    onUpdateParam = onUpdateEffectParam,
                    onReorder = onReorderEffect,
                    onCopy = onCopyEffects,
                    onPaste = onPasteEffects,
                    onBrowse = onOpenEffectsBrowser,
                    onSavePreset = onSavePreset
                )
                3 -> ContentInspector(layer, onUpdateLayer, onOpenShapePicker)
                4 -> PhysicsInspector(layer, onUpdateLayer)
                5 -> ThreeDAndAudioInspector(layer, onUpdateLayer)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TransformInspector(
    layer: Layer,
    allLayers: List<Layer>,
    onUpdateLayer: (Boolean, (Layer) -> Layer) -> Unit,
    onAddKeyframe: (AnimatedProperty, Float, EasingCurve) -> Unit,
    onMoveOrder: (Int) -> Unit
) {
    val tf = layer.transform
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        StatusBadge("${layer.type.label} · Z:${layer.zOrder}", VyraCyan)
        Row {
            IconButton(onClick = { onMoveOrder(-1) }) { Icon(Icons.Default.ArrowDownward, "Send backward") }
            IconButton(onClick = { onMoveOrder(1) }) { Icon(Icons.Default.ArrowUpward, "Bring forward") }
        }
    }
    InspectorSliderRow("Position X", tf.positionX, -0.8f..0.8f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(positionX = v)) } }) {
        onAddKeyframe(AnimatedProperty.POSITION_X, tf.positionX, EasingCurve())
    }
    InspectorSliderRow("Position Y", tf.positionY, -0.8f..0.8f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(positionY = v)) } }) {
        onAddKeyframe(AnimatedProperty.POSITION_Y, tf.positionY, EasingCurve())
    }
    InspectorSliderRow("Scale", tf.scaleX, 0.1f..3.0f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(scaleX = v, scaleY = v)) } }) {
        onAddKeyframe(AnimatedProperty.SCALE_X, tf.scaleX, EasingCurve())
    }
    InspectorSliderRow("Rotation", tf.rotation, -180f..180f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(rotation = v)) } }) {
        onAddKeyframe(AnimatedProperty.ROTATION, tf.rotation, EasingCurve())
    }
    InspectorSliderRow("Opacity", tf.opacity, 0f..1f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(opacity = v)) } }) {
        onAddKeyframe(AnimatedProperty.OPACITY, tf.opacity, EasingCurve())
    }
    InspectorSliderRow("Skew X", tf.skewX, -45f..45f, onChange = { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(skewX = v)) } }) {
        onAddKeyframe(AnimatedProperty.SKEW_X, tf.skewX, EasingCurve())
    }

    // Blend Mode selector
    Text("Blend Mode", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BlendModeType.entries.forEach { bm ->
            FilterChip(
                selected = layer.blendMode == bm,
                onClick = { onUpdateLayer(true) { it.copy(blendMode = bm) } },
                label = { Text(bm.label, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    // Layer parenting selector
    val parentCandidates = allLayers.filter { it.id != layer.id }
    if (parentCandidates.isNotEmpty()) {
        Text("Parent Layer", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = layer.parentId == null,
                onClick = { onUpdateLayer(true) { it.copy(parentId = null) } },
                label = { Text("None", style = MaterialTheme.typography.labelSmall) }
            )
            parentCandidates.take(6).forEach { cand ->
                FilterChip(
                    selected = layer.parentId == cand.id,
                    onClick = { onUpdateLayer(true) { it.copy(parentId = cand.id) } },
                    label = { Text(cand.name.take(12), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun CurveAndKeyframesInspector(
    layer: Layer,
    hasCopiedKeyframe: Boolean,
    onAddKeyframe: (AnimatedProperty, Float, EasingCurve) -> Unit,
    onUpdateKeyframeEasing: (String, EasingCurve) -> Unit,
    onDeleteKeyframe: (String) -> Unit,
    onCopyKeyframe: (Keyframe) -> Unit,
    onPasteKeyframe: () -> Unit
) {
    var activeCurve by remember { mutableStateOf(layer.keyframes.firstOrNull()?.easing ?: EasingCurve()) }
    var selectedKfId by remember(layer.id) { mutableStateOf(layer.keyframes.firstOrNull()?.id) }

    CurveGraphEditor(
        curve = activeCurve,
        onCurveChange = { updated ->
            activeCurve = updated
            selectedKfId?.let { onUpdateKeyframeEasing(it, updated) }
        }
    )

    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            InterpolationType.LINEAR,
            InterpolationType.EASE_IN,
            InterpolationType.EASE_OUT,
            InterpolationType.EASE_IN_OUT,
            InterpolationType.OVERSHOOT,
            InterpolationType.BOUNCE,
            InterpolationType.HOLD
        ).forEach { t ->
            FilterChip(
                selected = activeCurve.type == t,
                onClick = {
                    val next = activeCurve.copy(type = t)
                    activeCurve = next
                    selectedKfId?.let { onUpdateKeyframeEasing(it, next) }
                },
                label = { Text(t.label, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onAddKeyframe(AnimatedProperty.SCALE_X, layer.transform.scaleX, activeCurve) }) {
            Icon(Icons.Default.Diamond, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Key Scale")
        }
        if (hasCopiedKeyframe) {
            OutlinedButton(onClick = onPasteKeyframe) {
                Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Paste")
            }
        }
    }

    if (layer.keyframes.isEmpty()) {
        Text("No keyframes on this layer yet. Tap any diamond icon in Transform to animate.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
    } else {
        layer.keyframes.sortedBy { it.timeMs }.forEach { kf ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (kf.id == selectedKfId) VyraViolet.copy(alpha = 0.2f) else VyraPanelElevated)
                    .clickable {
                        selectedKfId = kf.id
                        activeCurve = kf.easing
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${kf.property.label} = ${"%.2f".format(kf.value)}", style = MaterialTheme.typography.labelMedium)
                    Text("${kf.timeMs}ms · ${kf.easing.type.label}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                }
                Row {
                    IconButton(onClick = { onCopyKeyframe(kf) }) { Icon(Icons.Default.ContentCopy, "Copy keyframe", modifier = Modifier.size(16.dp)) }
                    IconButton(onClick = { onDeleteKeyframe(kf.id) }) { Icon(Icons.Default.DeleteOutline, "Delete keyframe", modifier = Modifier.size(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun EffectsStackInspector(
    layer: Layer,
    hasCopiedEffects: Boolean,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
    onUpdateParam: (String, String, Float) -> Unit,
    onReorder: (String, Int) -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onBrowse: () -> Unit,
    onSavePreset: (String, String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onBrowse) {
            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Effect")
        }
        IconButton(onClick = onCopy) { Icon(Icons.Default.ContentCopy, "Copy effect stack") }
        if (hasCopiedEffects) IconButton(onClick = onPaste) { Icon(Icons.Default.ContentPaste, "Paste effect stack") }
        IconButton(onClick = { onSavePreset("${layer.name} FX", "Effect") }) {
            Icon(Icons.Default.BookmarkAdd, "Save FX preset", tint = VyraAmber)
        }
    }
    if (layer.effects.isEmpty()) {
        Text("No effects applied. Browse 50+ GPU effects to stack glow, shake, RGB split, blurs, and color grading.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
    } else {
        layer.effects.forEach { fx ->
            val def = EffectsCatalog.findById(fx.effectId)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, if (fx.enabled) VyraCyan.copy(alpha = 0.4f) else VyraBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fx.name, style = MaterialTheme.typography.titleSmall)
                    Row {
                        IconButton(onClick = { onReorder(fx.id, -1) }) { Icon(Icons.Default.ArrowUpward, "Move up", modifier = Modifier.size(16.dp)) }
                        IconButton(onClick = { onToggle(fx.id) }) {
                            Icon(if (fx.enabled) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Toggle effect", tint = if (fx.enabled) VyraCyan else VyraTextSecondary)
                        }
                        IconButton(onClick = { onRemove(fx.id) }) { Icon(Icons.Default.DeleteOutline, "Remove effect") }
                    }
                }
                fx.params.forEach { p ->
                    val spec = def?.params?.firstOrNull { it.key == p.key }
                    val minV = spec?.min ?: 0f
                    val maxV = spec?.max ?: 2f
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(spec?.label ?: p.key, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        Text("${"%.2f".format(p.value)}${spec?.unit.orEmpty()}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                    }
                    Slider(
                        value = p.value.coerceIn(minV, maxV),
                        onValueChange = { nv -> onUpdateParam(fx.id, p.key, nv) },
                        valueRange = minV..maxV
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentInspector(
    layer: Layer,
    onUpdateLayer: (Boolean, (Layer) -> Layer) -> Unit,
    onOpenShapePicker: () -> Unit
) {
    when (layer.type) {
        LayerType.TEXT -> {
            val tp = layer.textProps ?: return
            OutlinedTextField(
                value = tp.text,
                onValueChange = { str -> onUpdateLayer(false) { it.copy(textProps = it.textProps?.copy(text = str)) } },
                label = { Text("Text Content") },
                modifier = Modifier.fillMaxWidth()
            )
            InspectorSliderRow("Font Size", tp.fontSizeSp, 16f..96f, { v -> onUpdateLayer(false) { it.copy(textProps = it.textProps?.copy(fontSizeSp = v)) } }) {}
            InspectorSliderRow("Glow", tp.glowIntensity, 0f..1.5f, { v -> onUpdateLayer(false) { it.copy(textProps = it.textProps?.copy(glowIntensity = v)) } }) {}
            InspectorSliderRow("3D Extrude", tp.extrudeDepth, 0f..10f, { v -> onUpdateLayer(false) { it.copy(textProps = it.textProps?.copy(extrudeDepth = v)) } }) {}
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("NONE", "TYPEWRITER", "CHAR_POP", "GLITCH_TEXT").forEach { anim ->
                    FilterChip(
                        selected = tp.animatorType == anim,
                        onClick = { onUpdateLayer(true) { it.copy(textProps = it.textProps?.copy(animatorType = anim)) } },
                        label = { Text(anim, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        LayerType.SHAPE -> {
            val sp = layer.shapeProps ?: return
            Button(onClick = onOpenShapePicker) {
                Icon(Icons.Default.Category, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Browse 260+ Shapes")
            }
            InspectorSliderRow("Width", sp.widthRatio, 0.1f..1.2f, { v -> onUpdateLayer(false) { it.copy(shapeProps = it.shapeProps?.copy(widthRatio = v)) } }) {}
            InspectorSliderRow("Height", sp.heightRatio, 0.1f..0.9f, { v -> onUpdateLayer(false) { it.copy(shapeProps = it.shapeProps?.copy(heightRatio = v)) } }) {}
            InspectorSliderRow("Stroke", sp.strokeWidth, 0f..16f, { v -> onUpdateLayer(false) { it.copy(shapeProps = it.shapeProps?.copy(strokeWidth = v)) } }) {}
            InspectorSliderRow("Corners", sp.cornerRadius, 0f..1f, { v -> onUpdateLayer(false) { it.copy(shapeProps = it.shapeProps?.copy(cornerRadius = v)) } }) {}
        }
        else -> {
            Text("Layer properties for ${layer.type.label} (${layer.name})", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("#0B0D14", "#1D4ED8", "#7C3AED", "#BE185D", "#047857").forEach { hex ->
                    FilterChip(
                        selected = layer.solidColorHex == hex,
                        onClick = { onUpdateLayer(true) { it.copy(solidColorHex = hex) } },
                        label = { Text(hex, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhysicsInspector(
    layer: Layer,
    onUpdateLayer: (Boolean, (Layer) -> Layer) -> Unit
) {
    val phys = layer.physics ?: PhysicsConfig(enabled = false)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Enable 2D Physics & Puppet Bones", style = MaterialTheme.typography.titleSmall)
        Switch(
            checked = phys.enabled,
            onCheckedChange = { en -> onUpdateLayer(true) { it.copy(physics = (it.physics ?: PhysicsConfig()).copy(enabled = en)) } }
        )
    }
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("SPRING", "HAIR", "TAIL", "PUPPET").forEach { mode ->
            FilterChip(
                selected = phys.mode == mode,
                onClick = { onUpdateLayer(true) { it.copy(physics = phys.copy(enabled = true, mode = mode)) } },
                label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
    InspectorSliderRow("Gravity", phys.gravity, 0f..25f, { v -> onUpdateLayer(false) { it.copy(physics = phys.copy(gravity = v)) } }) {}
    InspectorSliderRow("Stiffness", phys.stiffness, 20f..400f, { v -> onUpdateLayer(false) { it.copy(physics = phys.copy(stiffness = v)) } }) {}
    InspectorSliderRow("Damping", phys.damping, 2f..40f, { v -> onUpdateLayer(false) { it.copy(physics = phys.copy(damping = v)) } }) {}
    InspectorSliderRow("Wind", phys.wind, -10f..10f, { v -> onUpdateLayer(false) { it.copy(physics = phys.copy(wind = v)) } }) {}
}

@Composable
private fun ThreeDAndAudioInspector(
    layer: Layer,
    onUpdateLayer: (Boolean, (Layer) -> Layer) -> Unit
) {
    val m3d = layer.model3D
    if (m3d != null) {
        Text("3D Primitive / Model", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("CUBE", "PYRAMID", "TORUS", "SPHERE").forEach { prim ->
                FilterChip(
                    selected = m3d.primitiveType == prim,
                    onClick = { onUpdateLayer(true) { it.copy(model3D = m3d.copy(primitiveType = prim)) } },
                    label = { Text(prim, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Wireframe Render", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = m3d.wireframe, onCheckedChange = { wf -> onUpdateLayer(true) { it.copy(model3D = m3d.copy(wireframe = wf)) } })
        }
        InspectorSliderRow("Rotation X", layer.transform.rotationX, -180f..180f, { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(rotationX = v)) } }) {}
        InspectorSliderRow("Rotation Y", layer.transform.rotationY, -180f..180f, { v -> onUpdateLayer(false) { it.copy(transform = it.transform.copy(rotationY = v)) } }) {}
    }

    val aud = layer.audio
    if (aud != null) {
        Text("Audio Mixing & EQ", style = MaterialTheme.typography.titleSmall)
        InspectorSliderRow("Volume", aud.volume, 0f..2f, { v -> onUpdateLayer(false) { it.copy(audio = aud.copy(volume = v)) } }) {}
        InspectorSliderRow("Speed", aud.speed, 0.25f..2.5f, { v -> onUpdateLayer(false) { it.copy(audio = aud.copy(speed = v)) } }) {}
        InspectorSliderRow("EQ Low", aud.eqLowDb, -12f..12f, { v -> onUpdateLayer(false) { it.copy(audio = aud.copy(eqLowDb = v)) } }) {}
        InspectorSliderRow("EQ Mid", aud.eqMidDb, -12f..12f, { v -> onUpdateLayer(false) { it.copy(audio = aud.copy(eqMidDb = v)) } }) {}
        InspectorSliderRow("EQ High", aud.eqHighDb, -12f..12f, { v -> onUpdateLayer(false) { it.copy(audio = aud.copy(eqHighDb = v)) } }) {}
    }

    if (m3d == null && aud == null) {
        Text(
            "Select a 3D Model or Audio layer (or add one with + Add Layer) to edit mesh geometry, lighting, or EQ.",
            style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
        )
    }
}

@Composable
private fun InspectorSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onAddKey: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                if (onAddKey != null) {
                    IconButton(onClick = onAddKey) {
                        Icon(Icons.Default.Diamond, "Add keyframe for $label", tint = VyraAmber, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
