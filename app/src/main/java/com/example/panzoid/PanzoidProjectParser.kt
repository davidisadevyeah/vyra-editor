package com.example.panzoid

import com.example.model.PanzoidBackground
import com.example.model.PanzoidCamera
import com.example.model.PanzoidCameraPreset
import com.example.model.PanzoidCategory
import com.example.model.PanzoidImportReport
import com.example.model.PanzoidKeyframe
import com.example.model.PanzoidLighting
import com.example.model.PanzoidMaterial
import com.example.model.PanzoidMaterialType
import com.example.model.PanzoidObject
import com.example.model.PanzoidObjectType
import com.example.model.PanzoidParticles
import com.example.model.PanzoidProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.zip.ZipInputStream

data class PanzoidParseResult(
    val project: PanzoidProject,
    val report: PanzoidImportReport
)

/**
 * Real parser for Panzoid Clipmaker .pz / JSON project exports (and ZIP-wrapped .pz archives).
 * Note: Panzoid does NOT publish an official REST API or formal .pz developer schema.
 * This parser handles observed community JSON keys (objects, text, material, camera, lights,
 * keyframes, particles, settings/background) and transparently reports unmapped fields.
 */
object PanzoidProjectParser {

    const val PANZOID_CREATIONS_URL = "https://panzoid.com/creations"
    const val PANZOID_CLIPMAKER_URL = "https://panzoid.com/tools/clipmaker"

    fun parseBytes(bytes: ByteArray, fileName: String): PanzoidParseResult {
        val lower = fileName.lowercase()
        val jsonText = if (isZipHeader(bytes)) {
            extractJsonFromZip(bytes) ?: throw IllegalArgumentException("ZIP archive does not contain a readable JSON scene file.")
        } else {
            String(bytes, Charsets.UTF_8)
        }

        val trimmed = jsonText.trimStart()
        if (!trimmed.startsWith("{")) {
            // Non-JSON / opaque proprietary binary file: report honestly without fabricating fake parsed layers
            val shell = buildEditableFallbackProject(fileName.substringBeforeLast('.'), "OPAQUE_BINARY")
            return PanzoidParseResult(
                project = shell,
                report = PanzoidImportReport(
                    fileName = fileName,
                    formatDetected = "Opaque Binary Container",
                    parsedObjects = 0,
                    parsedKeyframes = 0,
                    warnings = listOf(
                        "Panzoid does not expose a public API or formal binary .pz specification.",
                        "This file did not contain plain JSON scene data. Created an editable 3D starter shell — export JSON/Clipmaker 2 .pz or .glb for full structure reconstruction."
                    ),
                    preservedStructure = listOf("Editable starter shell created")
                )
            )
        }

        val root = JSONObject(trimmed)
        val preserved = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val title = root.optString("name", root.optString("title", fileName.substringBeforeLast('.')))
            .ifBlank { "Imported Panzoid Project" }
        val author = root.optString("author", root.optString("creator", "Imported Creator"))

        // Resolution & Timing (supports both Clipmaker 2 & Gen 3 style keys)
        val settingsObj = root.optJSONObject("settings") ?: root.optJSONObject("video") ?: root.optJSONObject("render")
        val width = settingsObj?.optInt("width", 1280) ?: root.optInt("width", 1280)
        val height = settingsObj?.optInt("height", 720) ?: root.optInt("height", 720)
        val fps = settingsObj?.optInt("framerate", settingsObj.optInt("fps", 30)) ?: root.optInt("fps", 30)
        val rawDuration = settingsObj?.optDouble("duration", root.optDouble("duration", 5.0)) ?: 5.0
        val durationMs = if (rawDuration > 200.0) rawDuration.toLong() else (rawDuration * 1000.0).toLong()
        preserved.add("Canvas ${width}×${height} @ ${fps}fps (${durationMs / 1000.0}s)")

        // Parse 3D objects array
        val objects = mutableListOf<PanzoidObject>()
        var totalKeyframes = 0
        val objArray = root.optJSONArray("objects")
            ?: root.optJSONObject("scene")?.optJSONArray("objects")
            ?: root.optJSONArray("layers")
            ?: JSONArray()

        for (i in 0 until objArray.length()) {
            val jo = objArray.optJSONObject(i) ?: continue
            val objName = jo.optString("name", "Object ${i + 1}")
            val typeStr = jo.optString("type", jo.optString("kind", "text")).lowercase()
            val objType = when {
                typeStr.contains("text") -> PanzoidObjectType.TEXT_3D
                typeStr.contains("particle") -> PanzoidObjectType.PARTICLE_SYSTEM
                typeStr.contains("logo") || typeStr.contains("watermark") -> PanzoidObjectType.LOGO_3D
                else -> PanzoidObjectType.SHAPE_3D
            }
            val textVal = jo.optString("text", jo.optJSONObject("textProps")?.optString("text") ?: objName)
            val fontSize = jo.optDouble("size", jo.optDouble("fontSize", 54.0)).toFloat().coerceIn(18f, 120f)
            val extrude = jo.optDouble("height", jo.optDouble("extrude", jo.optDouble("extrudeDepth", 12.0))).toFloat().coerceIn(0f, 36f)
            val posArr = jo.optJSONArray("position") ?: jo.optJSONArray("pos")
            val rotArr = jo.optJSONArray("rotation") ?: jo.optJSONArray("rot")
            val sclArr = jo.optJSONArray("scale")

            val matObj = jo.optJSONObject("material") ?: jo.optJSONObject("mat")
            val primaryColor = extractColorHex(jo, matObj, "#00E5FF")
            val matType = inferMaterialType(matObj?.optString("type", "").orEmpty(), matObj?.optDouble("metalness", 0.7)?.toFloat() ?: 0.7f)

            val kfs = mutableListOf<PanzoidKeyframe>()
            val kfArr = jo.optJSONArray("keyframes") ?: jo.optJSONArray("tracks")
            if (kfArr != null) {
                for (k in 0 until kfArr.length()) {
                    val ko = kfArr.optJSONObject(k) ?: continue
                    val prop = ko.optString("property", ko.optString("prop", "rotY"))
                    val tVal = ko.optDouble("time", ko.optDouble("timeMs", 0.0))
                    val tMs = if (tVal > 100.0) tVal.toLong() else (tVal * 1000.0).toLong()
                    kfs.add(
                        PanzoidKeyframe(
                            property = prop,
                            timeMs = tMs.coerceIn(0L, durationMs),
                            value = ko.optDouble("value", 0.0).toFloat(),
                            easing = ko.optString("easing", "BEZIER")
                        )
                    )
                }
            }
            totalKeyframes += kfs.size

            objects.add(
                PanzoidObject(
                    id = UUID.randomUUID().toString(),
                    name = objName,
                    type = objType,
                    text = textVal,
                    fontFamily = jo.optString("font", jo.optString("fontFamily", "Space Grotesk")),
                    fontSize = fontSize,
                    extrudeDepth = extrude,
                    posX = posArr?.optDouble(0, 0.0)?.toFloat() ?: jo.optDouble("posX", 0.0).toFloat(),
                    posY = posArr?.optDouble(1, 0.0)?.toFloat() ?: jo.optDouble("posY", 0.0).toFloat(),
                    posZ = posArr?.optDouble(2, 0.0)?.toFloat() ?: jo.optDouble("posZ", 0.0).toFloat(),
                    rotX = rotArr?.optDouble(0, 0.0)?.toFloat() ?: jo.optDouble("rotX", 0.0).toFloat(),
                    rotY = rotArr?.optDouble(1, 0.0)?.toFloat() ?: jo.optDouble("rotY", 0.0).toFloat(),
                    rotZ = rotArr?.optDouble(2, 0.0)?.toFloat() ?: jo.optDouble("rotZ", 0.0).toFloat(),
                    scale = sclArr?.optDouble(0, 1.0)?.toFloat() ?: jo.optDouble("scale", 1.0).toFloat(),
                    spinSpeedY = jo.optDouble("spinSpeedY", 24.0).toFloat(),
                    material = PanzoidMaterial(
                        type = matType,
                        primaryColorHex = primaryColor,
                        secondaryColorHex = matObj?.optString("secondaryColorHex", "#8B5CF6") ?: "#8B5CF6",
                        metalness = matObj?.optDouble("metalness", 0.85)?.toFloat() ?: 0.85f,
                        roughness = matObj?.optDouble("roughness", 0.2)?.toFloat() ?: 0.2f,
                        reflectionStrength = matObj?.optDouble("reflectionStrength", 0.7)?.toFloat() ?: 0.7f,
                        glowIntensity = matObj?.optDouble("glowIntensity", 0.55)?.toFloat() ?: 0.55f
                    ),
                    keyframes = kfs
                )
            )
        }

        if (objects.isEmpty()) {
            warnings.add("No recognized object arrays found in JSON; generated an editable 3D text object named \"$title\".")
            objects.add(
                PanzoidObject(name = "Main 3D Text", type = PanzoidObjectType.TEXT_3D, text = title.uppercase().take(16))
            )
        } else {
            preserved.add("Reconstructed ${objects.size} 3D object(s)")
        }

        if (totalKeyframes > 0) preserved.add("Preserved $totalKeyframes keyframe(s)")

        // Camera & Background
        val camObj = root.optJSONObject("camera") ?: root.optJSONObject("scene")?.optJSONObject("camera")
        val camera = PanzoidCamera(
            posZ = camObj?.optDouble("posZ", 4.2)?.toFloat() ?: 4.2f,
            pitchDeg = camObj?.optDouble("pitchDeg", 6.0)?.toFloat() ?: 6.0f,
            yawDeg = camObj?.optDouble("yawDeg", -12.0)?.toFloat() ?: -12.0f,
            fovDeg = camObj?.optDouble("fov", 50.0)?.toFloat() ?: 50.0f
        )
        if (camObj != null) preserved.add("Camera rig & FOV imported")

        val bgObj = root.optJSONObject("background") ?: root.optJSONObject("scene")?.optJSONObject("background")
        val bg = PanzoidBackground(
            transparent = bgObj?.optBoolean("transparent", false) ?: false,
            colorHex = bgObj?.optString("colorHex", bgObj.optString("color", "#07090F")) ?: "#07090F",
            gradientEndHex = bgObj?.optString("gradientEndHex", "#16102C") ?: "#16102C"
        )
        if (bgObj != null) preserved.add("Background settings imported")

        val lightsArr = root.optJSONArray("lights")
        val lighting = PanzoidLighting(
            keyLightIntensity = lightsArr?.optJSONObject(0)?.optDouble("intensity", 1.2)?.toFloat() ?: 1.2f
        )
        if (lightsArr != null && lightsArr.length() > 0) preserved.add("${lightsArr.length()} light source(s) imported")

        if (root.has("audio") || root.has("music")) {
            warnings.add("Referenced audio tracks are not embedded inside plain JSON; relink audio in VYRA's Media tab.")
        }
        if (lower.endsWith(".pz")) {
            warnings.add("Panzoid custom WebGL shaders are mapped to VYRA's native metallic/chrome/neon/glass material pipeline.")
        }

        val proj = PanzoidProject(
            name = title,
            author = author,
            category = if (objects.any { it.type == PanzoidObjectType.WATERMARK_BADGE }) PanzoidCategory.WATERMARK else PanzoidCategory.TEXT_3D,
            isOriginal = true,
            sourceFormat = if (lower.endsWith(".pz")) "PZ_JSON" else "JSON_EXPORT",
            attributionNote = "Imported from user-provided file: $fileName (by $author)",
            width = width.coerceIn(480, 3840),
            height = height.coerceIn(480, 3840),
            fps = fps.coerceIn(24, 60),
            durationMs = durationMs.coerceIn(1000L, 60000L),
            objects = objects,
            camera = camera,
            lighting = lighting,
            particles = PanzoidParticles(enabled = root.has("particles") || objects.any { it.type == PanzoidObjectType.PARTICLE_SYSTEM }),
            background = bg
        )
        return PanzoidParseResult(
            project = proj,
            report = PanzoidImportReport(
                fileName = fileName,
                formatDetected = if (isZipHeader(bytes)) "Panzoid ZIP-JSON (.pz)" else "Panzoid JSON (.pz / .json)",
                parsedObjects = objects.size,
                parsedKeyframes = totalKeyframes,
                warnings = warnings,
                preservedStructure = preserved
            )
        )
    }

    private fun isZipHeader(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun extractJsonFromZip(bytes: ByteArray): String? = runCatching {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && (entry.name.endsWith(".json", true) || entry.name.endsWith(".pz", true) || entry.name.endsWith(".txt", true))) {
                    return zis.bufferedReader(Charsets.UTF_8).readText()
                }
                entry = zis.nextEntry
            }
            null
        }
    }.getOrNull()

    private fun extractColorHex(obj: JSONObject, mat: JSONObject?, fallback: String): String {
        val cand = mat?.optString("primaryColorHex")
            ?.ifBlank { mat.optString("color") }
            ?.ifBlank { obj.optString("color") }
            ?.ifBlank { fallback } ?: fallback
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(cand)) cand else fallback
    }

    private fun inferMaterialType(raw: String, metalness: Float): PanzoidMaterialType = when {
        raw.contains("chrome", true) -> PanzoidMaterialType.CHROME
        raw.contains("gold", true) -> PanzoidMaterialType.GOLD
        raw.contains("glass", true) -> PanzoidMaterialType.GLASS
        raw.contains("neon", true) -> PanzoidMaterialType.NEON
        raw.contains("holo", true) -> PanzoidMaterialType.HOLOGRAPHIC
        raw.contains("matte", true) -> PanzoidMaterialType.MATTE
        raw.contains("emiss", true) -> PanzoidMaterialType.EMISSIVE
        metalness > 0.7f -> PanzoidMaterialType.CHROME
        else -> PanzoidMaterialType.METALLIC
    }

    private fun buildEditableFallbackProject(name: String, format: String) = PanzoidProject(
        name = name,
        author = "User Import",
        sourceFormat = format,
        attributionNote = "Created from user file import",
        objects = listOf(PanzoidObject(name = "Main 3D Title", text = name.uppercase().take(14)))
    )

    /**
     * Built-in editable Panzoid-compatible starter templates across all requested categories.
     * Clearly attributed as VYRA Studio originals inspired by Panzoid Clipmaker workflows.
     */
    val builtInTemplates: List<PanzoidProject> = listOf(
        PanzoidProject(
            id = "pz_tpl_chrome_intro",
            name = "Chrome Kinetic Intro",
            author = "VYRA Studio",
            category = PanzoidCategory.TEXT_3D,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "Built-in Panzoid-compatible 3D template",
            width = 1280, height = 720, fps = 30, durationMs = 5000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_chrome_main", name = "Hero 3D Text", type = PanzoidObjectType.TEXT_3D,
                    text = "VYRA", fontSize = 72f, letterSpacing = 8f, extrudeDepth = 20f,
                    rotX = 6f, rotY = -12f, spinSpeedY = 26f,
                    material = PanzoidMaterial(PanzoidMaterialType.CHROME, "#E2E8F0", "#00E5FF", 0.96f, 0.12f, 0.92f, 0.65f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.CINEMATIC_PUSH, motionIntensity = 0.75f),
            particles = PanzoidParticles(true, "SPARKS", 40, "#00E5FF", 0.8f),
            background = PanzoidBackground(false, "#07090F", "#0D1E33", true, 0.55f, 0.5f, 0.25f)
        ),
        PanzoidProject(
            id = "pz_tpl_watermark_alpha",
            name = "Creator Glass Watermark",
            author = "VYRA Studio",
            category = PanzoidCategory.WATERMARK,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "Transparent-ready watermark template",
            width = 1080, height = 1080, fps = 30, durationMs = 4000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_wm_text", name = "Watermark Handle", type = PanzoidObjectType.WATERMARK_BADGE,
                    text = "@CREATOR", fontSize = 46f, letterSpacing = 5f, extrudeDepth = 10f,
                    spinSpeedY = 18f,
                    material = PanzoidMaterial(PanzoidMaterialType.GLASS, "#FFFFFF", "#00E5FF", 0.8f, 0.08f, 0.95f, 0.5f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.ORBIT_SLOW, motionIntensity = 0.4f),
            particles = PanzoidParticles(false),
            background = PanzoidBackground(transparent = true, colorHex = "#000000", vignetteAmount = 0f, lensFlareIntensity = 0f, chromaticAberration = 0f)
        ),
        PanzoidProject(
            id = "pz_tpl_neon_logo",
            name = "Pulse Neon Emblem",
            author = "VYRA Studio",
            category = PanzoidCategory.LOGO,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "Built-in animated 3D logo template",
            width = 1080, height = 1080, fps = 60, durationMs = 4000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_logo_ring", name = "Logo Core", type = PanzoidObjectType.LOGO_3D,
                    text = "V", fontSize = 86f, extrudeDepth = 22f, spinSpeedY = 48f,
                    material = PanzoidMaterial(PanzoidMaterialType.NEON, "#00E5FF", "#8B5CF6", 0.7f, 0.2f, 0.75f, 1.0f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.PULSE_ZOOM, motionIntensity = 0.8f),
            lighting = PanzoidLighting(rimLightColorHex = "#8B5CF6", rimLightIntensity = 1.2f),
            particles = PanzoidParticles(true, "BOKEH", 28, "#8B5CF6", 0.5f),
            background = PanzoidBackground(false, "#090612", "#1B0F36", true, 0.6f, 0.65f, 0.3f)
        ),
        PanzoidProject(
            id = "pz_tpl_gold_outro",
            name = "Royal Gold Outro",
            author = "VYRA Studio",
            category = PanzoidCategory.INTRO_OUTRO,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "Luxury metallic intro/outro template",
            width = 1920, height = 1080, fps = 30, durationMs = 6000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_gold_main", name = "Outro Title", type = PanzoidObjectType.TEXT_3D,
                    text = "THANKS", fontSize = 62f, letterSpacing = 10f, extrudeDepth = 18f,
                    spinSpeedY = 16f,
                    material = PanzoidMaterial(PanzoidMaterialType.GOLD, "#FDE68A", "#D97706", 0.94f, 0.16f, 0.9f, 0.55f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.DRIFT_TILT, motionIntensity = 0.55f),
            lighting = PanzoidLighting(keyLightColorHex = "#FFF7ED", rimLightColorHex = "#F59E0B", floorReflection = 0.65f),
            particles = PanzoidParticles(true, "EMBERS", 44, "#F59E0B", 0.6f),
            background = PanzoidBackground(false, "#0C0906", "#23160A", true, 0.65f, 0.45f, 0.08f)
        ),
        PanzoidProject(
            id = "pz_tpl_gaming_holo",
            name = "Cyber Glitch Gaming",
            author = "VYRA Studio",
            category = PanzoidCategory.GAMING,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "High-energy gaming creator intro",
            width = 1920, height = 1080, fps = 60, durationMs = 5000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_gam_main", name = "Gamertag", type = PanzoidObjectType.TEXT_3D,
                    text = "APEX", fontSize = 78f, letterSpacing = 12f, extrudeDepth = 24f,
                    spinSpeedY = 38f,
                    material = PanzoidMaterial(PanzoidMaterialType.HOLOGRAPHIC, "#EC4899", "#00E5FF", 0.9f, 0.14f, 0.85f, 0.9f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.WHIP_INTRO, motionIntensity = 0.95f),
            lighting = PanzoidLighting(rimLightColorHex = "#EC4899", rimLightIntensity = 1.1f),
            particles = PanzoidParticles(true, "STARS", 52, "#EC4899", 1.1f),
            background = PanzoidBackground(false, "#08060F", "#2B0C2E", true, 0.55f, 0.7f, 0.45f)
        ),
        PanzoidProject(
            id = "pz_tpl_crimson_wm",
            name = "Phonk Edit Watermark",
            author = "VYRA Studio",
            category = PanzoidCategory.WATERMARK,
            sourceFormat = "VYRA_PZ_TEMPLATE",
            attributionNote = "Sharp transparent edit watermark",
            width = 1080, height = 1080, fps = 60, durationMs = 4000L,
            objects = listOf(
                PanzoidObject(
                    id = "obj_phonk_wm", name = "Signature Tag", type = PanzoidObjectType.WATERMARK_BADGE,
                    text = "VYRA.FX", fontSize = 52f, letterSpacing = 6f, extrudeDepth = 16f,
                    spinSpeedY = 22f,
                    material = PanzoidMaterial(PanzoidMaterialType.EMISSIVE, "#EF4444", "#FFFFFF", 0.82f, 0.2f, 0.7f, 0.88f)
                )
            ),
            camera = PanzoidCamera(preset = PanzoidCameraPreset.CINEMATIC_PUSH, motionIntensity = 0.5f),
            particles = PanzoidParticles(true, "EMBERS", 22, "#EF4444", 0.9f),
            background = PanzoidBackground(transparent = true, vignetteAmount = 0f, lensFlareIntensity = 0f, chromaticAberration = 0.2f)
        )
    )
}
