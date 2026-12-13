package app.absentmotion.library

import app.absentmotion.model.XmlNode
import app.absentmotion.model.formatColor
import app.absentmotion.model.formatFloats
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

private val NovaExplicitEffectMap = mapOf(
    "nova.effect.glitch" to "absent.glitch",
    "nova.effect.rgb" to "absent.rgbsplit",
    "nova.effect.rgbsplit" to "absent.rgbsplit",
    "nova.effect.gaussianblur" to "absent.gaussianblur",
    "nova.effect.gaussian_blur" to "absent.gaussianblur",
    "nova.effect.blur" to "absent.gaussianblur",
    "nova.effect.glow" to "absent.glow",
    "nova.effect.deep_glow" to "absent.aedeepglow",
    "nova.effect.ae.deep_glow" to "absent.aedeepglow",
    "nova.effect.ae_deep_glow" to "absent.aedeepglow",
    "nova.effect.ultramotion.pixel_explosion" to "absent.textexplosion",
    "nova.effect.text_explosion" to "absent.textexplosion",
    "nova.effect.blurr.explosion" to "absent.novablurrexplosion",
    "nova.effect.stextureflux" to "absent.sapphiretextureflux",
    "nova.effect.sapphire.texture_flux" to "absent.sapphiretextureflux",
    "nova.effect.stextureplasma" to "absent.novaplasma",
    "nova.effect.sapphire.texture_plasma" to "absent.novaplasma",
    "nova.effect.crt" to "absent.gmcrt",
    "nova.effect.drop_shadow" to "absent.aedropshadow",
    "nova.effect.ae.drop_shadow" to "absent.aedropshadow",
    "nova.effect.vignette" to "absent.vignette",
    "nova.effect.motion_blur" to "absent.motionblur",
    "nova.effect.directional_blur" to "absent.directionalblur",
    "nova.effect.radial_blur" to "absent.radialblur",
    "nova.effect.chromatic_aberration" to "absent.nvblurrrchromaticab",
    "nova.effect.shake" to "absent.nvblurrrshake",
    "nova.effect.exposure" to "absent.exposuregamma",
    "nova.effect.hue_saturation" to "absent.huesaturation",
    "nova.effect.brightness_contrast" to "absent.brightnesscontrast",
    "nova.effect.invert" to "absent.invert",
    "nova.effect.pixelate" to "absent.pixelate",
    "nova.effect.mosaic" to "absent.pixelate",
    "nova.effect.posterize" to "absent.posterize",
    "nova.effect.threshold" to "absent.threshold",
    "nova.effect.turbulent_displace" to "absent.novaamturbulentdisplacelegacy",
    "nova.effect.wave_warp" to "absent.wavewarp",
    "nova.effect.mirror" to "absent.mirror",
    "nova.effect.tiles" to "absent.tiles",
    "nova.effect.swirl" to "absent.swirl",
    "nova.effect.pinch" to "absent.pinchbulge",
    "pedg" to "absent.aedeepglow",
    "sshake" to "absent.sapphireshake",
    "stextureloops" to "absent.sapphiretextureloops",
    "aefractalnoise" to "absent.novafractalnoise",
    "aebevelalpha" to "absent.novabevelalpha",
    "sscanlines" to "absent.sapphirescanlines",
    "ssharpen" to "absent.sapphiresharpen",
    "sglow" to "absent.sapphireglow",
    "aehuesat" to "absent.aehuesaturation",
    "mblooksmojo2" to "absent.mblooksmojoii",
    "mblookslut" to "absent.mblookscolorista",
    "mblookschromab" to "absent.mblookschromaticaberration",
    "mblookstwostrip" to "absent.mblooks2stripprocess",
    "smathops" to "absent.sapphiremathops",
    "nodevideo-assetstore-flicker" to "absent.nvflicker",
    "brightcontrast" to "absent.brightnesscontrast",
    "amcopybackground" to "absent.backdrop",
)

private val NovaEffectDisplayNames = mapOf(
    "pedg" to "Deep Glow (AE)",
    "aeelement" to "Element 3D",
    "aelumetri" to "Lumetri Color",
    "aeopticalflares" to "Optical Flares",
    "aeliquify" to "Liquify (AE)",
    "aemeshwarp" to "Mesh Warp (AE)",
    "aebevelalpha" to "Bevel Alpha (AE)",
    "aefractalnoise" to "Fractal Noise (AE)",
    "aehuesat" to "Hue/Saturation (AE)",
    "aedropshadow" to "Drop Shadow (AE)",
    "ae4colorgradient" to "4-Color Gradient (AE)",
    "aetint" to "Tint (AE)",
    "aetritone" to "Tritone (AE)",
    "aeinvert" to "Invert (AE)",
    "smathops" to "S_MathOps",
    "sshake" to "S_Shake",
    "stextureloops" to "S_TextureLoops",
    "stextureflux" to "S_TextureFlux",
    "stextureplasma" to "S_TexturePlasma",
    "sglow" to "S_Glow",
    "ssharpen" to "S_Sharpen",
    "sscanlines" to "S_Scanlines",
    "mblookschromab" to "Looks: Chromatic Aberration",
    "mblookstwostrip" to "Looks: 2-Strip Process",
    "mblooksmojo2" to "Looks: Mojo II",
    "mblookslut" to "Looks: LUT",
    "mblookscurves" to "Looks: Curves",
    "mblooksexposure" to "Looks: Exposure",
    "mblookshuesaturation" to "Looks: Hue/Saturation",
    "mblookscolorista" to "Looks: Colorista",
    "mblooksdiffusion" to "Looks: Diffusion",
    "mblooksspotexposure" to "Looks: Spot Exposure",
    "mblookslensvignette" to "Looks: Lens Vignette",
    "mblooksedgesoftness" to "Looks: Edge Softness",
    "mblooksgradient" to "Looks: Gradient",
    "mblookswarmcool" to "Looks: Warm/Cool",
    "unsharpmask" to "Unsharp Mask",
    "brightcontrast" to "Brightness & Contrast",
    "amcopybackground" to "Copy Background",
    "nodevideoassetstoreflicker" to "Flicker (NodeVideo)",
    "ultramotionpixelexplosion" to "Text Explosion",
    "textexplosion" to "Text Explosion",
)

internal fun resolveNovaEffectName(rawId: String, explicitLabel: String? = null): String {
    val label = explicitLabel?.trim().orEmpty()
    if (label.isNotEmpty() && !label.startsWith("nova.") && !label.startsWith("absent.")) return label
    val norm = rawId.trim().lowercase(Locale.ROOT)
        .removePrefix("nova.effect.")
        .removePrefix("nv.effect.")
        .removePrefix("absent.")
        .replace(Regex("[^a-z0-9]"), "")
    NovaEffectDisplayNames[norm]?.let { return it }
    return app.absentmotion.effects.NovaEffectNameResolver.resolve(rawId)
}

private val NovaParamRenameMap = mapOf(
    "nova.effect.ae.drop_shadow:distance" to "shadowDistance",
    "nova.effect.drop_shadow:distance" to "shadowDistance",
    "nova.effect.ultramotion.pixel_explosion:size" to "cellSize",
    "nova.effect.unsharpmask:radius" to "blurRadius",
)

internal fun isNovaJson(text: String): Boolean {
    val trimmed = text.removePrefix("\uFEFF").trimStart()
    if (!trimmed.startsWith("{")) return false
    return ("\"camadas\"" in trimmed || "\"layers\"" in trimmed) &&
        ("\"largura\"" in trimmed || "\"width\"" in trimmed || "\"duracaoUs\"" in trimmed || "\"durationUs\"" in trimmed || "\"nova.effect." in trimmed)
}

internal fun mapNovaEffectId(rawId: String, canRun: (String) -> Boolean): String {
    val lower = rawId.trim().lowercase(Locale.ROOT)
    if (lower.isEmpty()) return rawId
    val stripped = lower
        .removePrefix("nova.effect.")
        .removePrefix("nv.effect.")
        .removePrefix("com.novaeditor.effects.")
    val compact = stripped.replace(Regex("[^a-z0-9]"), "")
    for (aliasKey in listOf(lower, stripped, compact)) {
        NovaExplicitEffectMap[aliasKey]?.let { mapped ->
            if (canRun(mapped)) return mapped
        }
    }
    if (canRun(rawId)) return rawId
    if (canRun("absent.$lower")) return "absent.$lower"
    val candidates = listOf(
        "absent.$compact",
        "absent.nova$compact",
        "absent.nv$compact",
        "absent.ae$compact",
        "absent.sapphire$compact",
        "absent.blurr$compact",
    )
    for (candidate in candidates) {
        if (canRun(candidate)) return candidate
    }
    if (stripped.startsWith("ae.")) {
        val aeKey = "absent.ae" + stripped.removePrefix("ae.").replace(Regex("[^a-z0-9]"), "")
        if (canRun(aeKey)) return aeKey
    }
    if (stripped.startsWith("blurr.")) {
        val b = stripped.removePrefix("blurr.").replace(Regex("[^a-z0-9]"), "")
        for (c in listOf("absent.nvblurrr$b", "absent.blurr$b", "absent.novablurr$b")) {
            if (canRun(c)) return c
        }
    }
    return ""
}

/** Collects effects dropped during .nova import so the report can list them. */
internal class NovaMissingEffects {
    private val byId = linkedMapOf<String, MutableList<String>>()

    fun add(id: String, layer: String) {
        if (id.isBlank()) return
        byId.getOrPut(id) { mutableListOf() }.add(layer.ifBlank { "layer" })
    }

    val entries: Map<String, List<String>> get() = byId
}

internal fun mapNovaEffectsInScene(
    root: XmlNode,
    canRun: (String) -> Boolean,
    missing: NovaMissingEffects? = null,
): XmlNode {
    fun rewrite(node: XmlNode, layer: String): XmlNode? {
        val label = if (node.name in app.absentmotion.model.Scene.LAYER_TAGS) {
            node["label"]?.ifBlank { node.name } ?: node.name
        } else layer
        val nextChildren = node.children.mapNotNull { rewrite(it, label) }
        if (node.name != "effect") return node.copy(children = nextChildren)
        val rawId = node["id"] ?: return null
        val mapped = mapNovaEffectId(rawId, canRun)
        if (mapped.isEmpty() || !canRun(mapped)) {
            missing?.add(rawId, label)
            return null
        }
        val mappedChildren = nextChildren.map { child ->
            if (child.name == "property") {
                val pName = child["name"]
                val renamed = pName?.let { NovaParamRenameMap["${rawId.lowercase(Locale.ROOT)}:$it"] }
                if (renamed != null) child.with("name", renamed) else child
            } else child
        }
        return if (mapped == rawId && mappedChildren == nextChildren) node
        else node.with("id", mapped).copy(children = mappedChildren)
    }
    return rewrite(root, "") ?: root
}

internal fun parseNovaJson(
    jsonText: String,
    canRun: (String) -> Boolean,
    resolveMedia: (String) -> String? = { null },
    missing: NovaMissingEffects? = null,
): XmlNode {
    val root = JSONObject(jsonText.removePrefix("\uFEFF"))
    val comp = root.optJSONObject("composicao") ?: root.optJSONObject("composition") ?: root
    val width = comp.optInt("largura", comp.optInt("width", 1080)).coerceIn(1, 16384)
    val height = comp.optInt("altura", comp.optInt("height", 1920)).coerceIn(1, 16384)
    val fps = comp.optInt("fps", comp.optInt("frameRate", 30)).coerceIn(1, 240)
    val durationMs = readDurationMs(comp)
    val title = root.optString("nomeEn").ifBlank { root.optString("nome") }
        .ifBlank { root.optString("title") }.ifBlank { root.optString("name") }.ifBlank { "Nova Project" }
    val bgColor = parseNovaColorAttr(comp.opt("fundo") ?: comp.opt("bgColor") ?: comp.opt("background")) ?: "#ff000000"

    val rawLayers = root.optJSONArray("camadas") ?: root.optJSONArray("layers") ?: JSONArray()
    val idMap = HashMap<String, Long>()
    for (i in 0 until rawLayers.length()) {
        val layerObj = rawLayers.optJSONObject(i) ?: continue
        val rawId = layerObj.optString("id").ifBlank { "layer_$i" }
        idMap.putIfAbsent(rawId, (i + 1).toLong())
    }

    val children = ArrayList<XmlNode>()
    for (i in 0 until rawLayers.length()) {
        val layerObj = rawLayers.optJSONObject(i) ?: continue
        buildNovaLayer(layerObj, i, idMap, durationMs, canRun, resolveMedia, missing)?.let { children += it }
    }

    val sceneAttrs = linkedMapOf(
        "title" to title,
        "width" to "$width",
        "height" to "$height",
        "fps" to "$fps",
        "totalTime" to "$durationMs",
        "bgcolor" to bgColor,
    )
    return XmlNode("scene", sceneAttrs, children)
}

private fun readDurationMs(obj: JSONObject): Int {
    val us = obj.optLong("duracaoUs", obj.optLong("durationUs", -1L))
    if (us > 0L) return (us / 1000L).coerceIn(1L, 86_400_000L).toInt()
    val ms = obj.optLong("durationMs", -1L)
    if (ms > 0L) return ms.coerceIn(1L, 86_400_000L).toInt()
    val sec = obj.optDouble("duration", Double.NaN)
    if (sec.isFinite() && sec > 0.0) return (sec * 1000.0).roundToInt().coerceIn(1, 86_400_000)
    return 5000
}

private fun readTimeMs(obj: JSONObject, usKey: String, altUsKey: String, msKey: String, defaultMs: Int): Int {
    val us = obj.optLong(usKey, obj.optLong(altUsKey, Long.MIN_VALUE))
    if (us != Long.MIN_VALUE) return (us / 1000L).coerceIn(0L, 86_400_000L).toInt()
    val ms = obj.optLong(msKey, Long.MIN_VALUE)
    if (ms != Long.MIN_VALUE) return ms.coerceIn(0L, 86_400_000L).toInt()
    return defaultMs
}

/** Strips numeric prefix like "0001-" from filename for media matching. */
private fun stripMediaPrefix(name: String): String {
    return name.replaceFirst(Regex("^\\d+[-_]"), "")
}

/** Resolves media URI with prefix stripping fallback. */
private fun resolveMediaWithFallback(rawSrc: String, resolveMedia: (String) -> String?): String? {
    if (rawSrc.isBlank()) return null
    // Try direct resolve first
    var resolved = resolveMedia(rawSrc)
    if (resolved != null && resolved.isNotBlank()) return resolved
    // Try stripping numeric prefix (e.g., "0001-video.mp4" -> "video.mp4")
    val stripped = stripMediaPrefix(rawSrc)
    if (stripped != rawSrc) {
        resolved = resolveMedia(stripped)
        if (resolved != null && resolved.isNotBlank()) return resolved
    }
    // Try basename match
    val basename = java.io.File(rawSrc).name
    if (basename != rawSrc) {
        resolved = resolveMedia(basename)
        if (resolved != null && resolved.isNotBlank()) return resolved
    }
    // Try stripped basename
    val strippedBasename = stripMediaPrefix(basename)
    if (strippedBasename != basename) {
        resolved = resolveMedia(strippedBasename)
        if (resolved != null && resolved.isNotBlank()) return resolved
    }
    return null
}

private fun buildNovaLayer(
    obj: JSONObject,
    index: Int,
    idMap: Map<String, Long>,
    compDurationMs: Int,
    canRun: (String) -> Boolean,
    resolveMedia: (String) -> String?,
    missing: NovaMissingEffects?,
): XmlNode? {
    val rawId = obj.optString("id").ifBlank { "layer_$index" }
    val id = idMap[rawId] ?: (index + 1).toLong()
    val label = obj.optString("name").ifBlank { obj.optString("nome") }.ifBlank { obj.optString("label") }
    val startMs = readTimeMs(obj, "startUs", "inUs", "startTime", 0)
    val endMs = readTimeMs(obj, "endUs", "outUs", "endTime", compDurationMs).coerceAtLeast(startMs + 1)
    val spanMs = (endMs - startMs).coerceAtLeast(1)

    val content = obj.optJSONObject("content") ?: JSONObject()
    val kind = content.optString("kind").ifBlank { obj.optString("kind") }.ifBlank { obj.optString("type") }.lowercase(Locale.ROOT)

    val attrs = linkedMapOf(
        "id" to "$id",
        "startTime" to "$startMs",
        "endTime" to "$endMs",
    )
    if (label.isNotBlank()) attrs["label"] = label
    if (obj.optBoolean("hidden", false) || obj.optBoolean("visible", true) == false) attrs["hidden"] = "true"
    val parentRaw = obj.optString("parentId").ifBlank { obj.optString("parent") }
    if (parentRaw.isNotBlank()) idMap[parentRaw]?.let { attrs["parent"] = "$it" }

    val layerChildren = ArrayList<XmlNode>()
    val tag: String
    when (kind) {
        "text", "texto" -> {
            tag = "text"
            val textValue = content.optString("text").ifBlank { content.optString("texto") }
            val fontSize = readFloatProp(content.opt("fontSize"), 48f).coerceIn(4f, 500f) * 0.75f
            val align = when (content.optString("alignment").lowercase(Locale.ROOT)) {
                "left", "start" -> "left"
                "right", "end" -> "right"
                else -> "center"
            }
            attrs["fillType"] = "color"
            attrs["mediaFillMode"] = "fill"
            attrs["size"] = formatFloats(floatArrayOf(fontSize))
            attrs["align"] = align
            layerChildren += XmlNode("content", emptyMap(), emptyList(), textValue)
            val colorStr = parseNovaColorProp(content.opt("color")) ?: "#ffffffff"
            layerChildren += XmlNode("fillColor", mapOf("value" to colorStr))
        }
        "null", "nullobj", "group", "grupo" -> {
            tag = "nullobj"
        }
        "audio", "sound" -> {
            tag = "audio"
            val rawSrc = content.optString("uri").ifBlank { content.optString("path") }.ifBlank { content.optString("src") }
            val resolved = resolveMediaWithFallback(rawSrc, resolveMedia)
            if (resolved != null) attrs["src"] = resolved
        }
        "image", "video", "media", "foto", "imagem" -> {
            tag = "shape"
            val rawSrc = content.optString("uri").ifBlank { content.optString("path") }
                .ifBlank { content.optString("src") }.ifBlank { content.optString("file") }
            val resolved = resolveMediaWithFallback(rawSrc, resolveMedia)
            val isVideo = kind == "video" || resolved?.substringAfterLast('.', "")?.lowercase(Locale.ROOT) in setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp")
            attrs["s"] = ".rect"
            attrs["fillType"] = "media"
            attrs["mediaFillMode"] = "fill"
            if (isVideo) {
                if (resolved != null) attrs["fillVideo"] = resolved
                attrs["outTime"] = "$spanMs"
            } else {
                if (resolved != null) attrs["fillImage"] = resolved
            }
        }
        else -> {
            tag = "shape"
            attrs["s"] = ".rect"
            attrs["fillType"] = "color"
            val colorStr = parseNovaColorProp(content.opt("color")) ?: "#ffffffff"
            layerChildren += XmlNode("fillColor", mapOf("value" to colorStr))
            val w = readFloatProp(content.opt("width"), 400f).coerceAtLeast(1f)
            val h = readFloatProp(content.opt("height"), 400f).coerceAtLeast(1f)
            layerChildren += XmlNode("property", mapOf("name" to "size", "type" to "vec2", "value" to formatFloats(floatArrayOf(w, h))))
        }
    }

    obj.optJSONObject("transform")?.let { tr ->
        buildNovaTransform(tr, startMs, spanMs)?.let { layerChildren += it }
    }

    val effects = obj.optJSONArray("effects") ?: obj.optJSONArray("efeitos")
    if (effects != null) {
        for (eIdx in 0 until effects.length()) {
            val eff = effects.optJSONObject(eIdx) ?: continue
            if (eff.has("enabled") && !eff.optBoolean("enabled", true)) continue
            buildNovaEffect(eff, startMs, spanMs, canRun, label, missing)?.let { layerChildren += it }
        }
    }

    return XmlNode(tag, attrs, layerChildren)
}

private fun buildNovaTransform(tr: JSONObject, layerStartMs: Int, layerSpanMs: Int): XmlNode? {
    val children = ArrayList<XmlNode>()
    buildPropNode("location", tr.opt("position") ?: tr.opt("location"), "vec3", layerStartMs, layerSpanMs, padVec3 = true)?.let { children += it }
    // Convert pivot/anchor from Nova's [0,1] (top-left origin) to Aether's [-0.5,0.5] (center origin)
    buildPivotNode(tr.opt("anchor") ?: tr.opt("pivot"), layerStartMs, layerSpanMs)?.let { children += it }
    buildPropNode("scale", tr.opt("scale"), "vec2", layerStartMs, layerSpanMs)?.let { children += it }
    buildPropNode("rotation", tr.opt("rotation"), "float", layerStartMs, layerSpanMs, negate = true)?.let { children += it }
    buildPropNode("opacity", tr.opt("opacity"), "float", layerStartMs, layerSpanMs)?.let { children += it }
    buildPropNode("skew", tr.opt("skew"), "vec2", layerStartMs, layerSpanMs, toRadians = true)?.let { children += it }
    return if (children.isEmpty()) null else XmlNode("transform", emptyMap(), children)
}

/** Builds pivot node with coordinate conversion from Nova [0,1] to Aether [-0.5,0.5] center-origin. */
private fun buildPivotNode(raw: Any?, layerStartMs: Int, layerSpanMs: Int): XmlNode? {
    if (raw == null) return null
    val attrs = linkedMapOf<String, String>()
    attrs["name"] = "pivot"
    attrs["type"] = "vec3"

    fun formatValue(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        val nums = FloatArray(3)
        for (i in 0 until arr.length().coerceAtMost(3)) {
            var v = arr.optDouble(i, 0.0).toFloat()
            // Convert from Nova [0,1] to Aether [-0.5, 0.5]
            v = v - 0.5f
            nums[i] = v
        }
        // Pad remaining with 0 (center)
        for (i in arr.length() until 3) {
            nums[i] = 0f
        }
        return formatFloats(nums)
    }

    if (raw is Number) {
        var v = raw.toFloat() - 0.5f
        attrs["value"] = formatFloats(floatArrayOf(v, 0f, 0f))
        return XmlNode("property", attrs)
    }
    if (raw !is JSONObject) return null

    val keys = raw.optJSONArray("keys")
    if (keys != null && keys.length() > 0) {
        val kfNodes = ArrayList<XmlNode>()
        for (i in 0 until keys.length()) {
            val k = keys.optJSONObject(i) ?: continue
            val t = k.optLong("t", k.optLong("time", 0L))
            val v = k.optJSONArray("v") ?: k.optJSONArray("value")
            formatValue(v)?.let { attrs["value"] = it }
            kfNodes += XmlNode("keyframe", mapOf("time" to "$t"), listOf(XmlNode("value", attrs)))
        }
        return XmlNode("property", attrs, kfNodes)
    }

    val v = raw.optJSONArray("v") ?: raw.optJSONArray("value")
    formatValue(v)?.let { attrs["value"] = it }
    return XmlNode("property", attrs)
}

private fun buildNovaEffect(
    eff: JSONObject,
    layerStartMs: Int,
    layerSpanMs: Int,
    canRun: (String) -> Boolean,
    layerLabel: String,
    missing: NovaMissingEffects?,
): XmlNode? {
    val rawId = eff.optString("manifestId").ifBlank { eff.optString("id") }
    if (rawId.isBlank()) return null
    val mappedId = mapNovaEffectId(rawId, canRun)
    if (mappedId.isEmpty()) {
        missing?.add(rawId, layerLabel)
        return null
    }
    val values = eff.optJSONObject("values") ?: eff.optJSONObject("params")
    val props = ArrayList<XmlNode>()
    if (values != null) {
        val keys = values.keys()
        while (keys.hasNext()) {
            val paramKey = keys.next()
            if (rawId.lowercase(Locale.ROOT) == "nova.effect.unsharpmask" && paramKey in setOf("fxBlendMode", "fxMix", "kernel")) continue
            val mappedParam = NovaParamRenameMap["${rawId.lowercase(Locale.ROOT)}:$paramKey"] ?: paramKey
            val propRaw = values.opt(paramKey)
            val propType = inferPropType(propRaw)
            buildPropNode(mappedParam, propRaw, propType, layerStartMs, layerSpanMs, includeNameAttr = true)?.let { props += it }
        }
    }
    return XmlNode("effect", mapOf("id" to mappedId), props)
}

private fun inferPropType(raw: Any?): String {
    if (raw !is JSONObject) return "float"
    return when (raw.optString("kind").uppercase(Locale.ROOT)) {
        "VEC2" -> "vec2"
        "VEC3" -> "vec3"
        "COLOR" -> "color"
        else -> "float"
    }
}

private fun buildPropNode(
    name: String,
    raw: Any?,
    type: String,
    layerStartMs: Int,
    layerSpanMs: Int,
    includeNameAttr: Boolean = false,
    padVec3: Boolean = false,
    negate: Boolean = false,
    toRadians: Boolean = false,
): XmlNode? {
    if (raw == null) return null
    val attrs = linkedMapOf<String, String>()
    if (includeNameAttr) attrs["name"] = name
    attrs["type"] = type

    fun formatValue(arr: JSONArray?): String? {
        if (arr == null || arr.length() == 0) return null
        if (type == "color" && arr.length() >= 3) {
            val r = (arr.optDouble(0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val g = (arr.optDouble(1, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val b = (arr.optDouble(2, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val a = if (arr.length() >= 4) (arr.optDouble(3, 1.0) * 255.0).roundToInt().coerceIn(0, 255) else 255
            return formatColor((a shl 24) or (r shl 16) or (g shl 8) or b)
        }
        val nums = FloatArray(if (padVec3 && arr.length() < 3) 3 else arr.length())
        for (i in 0 until arr.length()) {
            var v = arr.optDouble(i, 0.0).toFloat()
            if (negate) v = -v
            if (toRadians) v = Math.toRadians(v.toDouble()).toFloat()
            nums[i] = v
        }
        return formatFloats(nums)
    }

    val tagName = if (includeNameAttr) "property" else name
    if (raw is Number) {
        var v = raw.toFloat()
        if (negate) v = -v
        if (toRadians) v = Math.toRadians(v.toDouble()).toFloat()
        attrs["value"] = formatFloats(floatArrayOf(v))
        return XmlNode(tagName, attrs)
    }
    if (raw !is JSONObject) return null

    val keys = raw.optJSONArray("keys")
    if (keys != null && keys.length() > 0) {
        val kfNodes = ArrayList<XmlNode>()
        for (i in 0 until keys.length()) {
            val k = keys.optJSONObject(i) ?: continue
            val tMs = (k.optLong("timeUs", 0L) / 1000L).toFloat()
            val tNorm = ((tMs - layerStartMs) / layerSpanMs.toFloat()).coerceIn(0f, 1f)
            val vStr = formatValue(k.optJSONArray("value")) ?: continue
            val kfAttrs = linkedMapOf("t" to String.format(Locale.US, "%.6f", tNorm), "v" to vStr)
            k.optJSONObject("easing")?.let { e ->
                if (e.optString("kind").equals("bezier", ignoreCase = true)) {
                    val x1 = e.optDouble("x1", 0.42).toFloat()
                    val y1 = e.optDouble("y1", 0.0).toFloat()
                    val x2 = e.optDouble("x2", 0.58).toFloat()
                    val y2 = e.optDouble("y2", 1.0).toFloat()
                    kfAttrs["e"] = "cubicBezier ${formatFloats(floatArrayOf(x1, y1, x2, y2)).replace(',', ' ')}"
                }
            }
            kfNodes += XmlNode("kf", kfAttrs)
        }
        if (kfNodes.size == 1) {
            attrs["value"] = kfNodes[0]["v"] ?: "0"
            return XmlNode(tagName, attrs)
        }
        if (kfNodes.isNotEmpty()) return XmlNode(tagName, attrs, kfNodes)
    }

    val staticStr = formatValue(raw.optJSONArray("staticValue")) ?: return null
    attrs["value"] = staticStr
    return XmlNode(tagName, attrs)
}

private fun readFloatProp(raw: Any?, default: Float): Float = when (raw) {
    is Number -> raw.toFloat()
    is JSONObject -> raw.optJSONArray("staticValue")?.optDouble(0, default.toDouble())?.toFloat() ?: default
    else -> default
}

private fun parseNovaColorProp(raw: Any?): String? {
    if (raw is String) return parseNovaColorAttr(raw)
    if (raw is JSONObject) {
        val arr = raw.optJSONArray("staticValue") ?: return null
        if (arr.length() >= 3) {
            val r = (arr.optDouble(0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val g = (arr.optDouble(1, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val b = (arr.optDouble(2, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
            val a = if (arr.length() >= 4) (arr.optDouble(3, 1.0) * 255.0).roundToInt().coerceIn(0, 255) else 255
            return formatColor((a shl 24) or (r shl 16) or (g shl 8) or b)
        }
    }
    return null
}

private fun parseNovaColorAttr(raw: Any?): String? {
    val s = (raw as? String)?.trim() ?: return null
    if (!s.startsWith("#")) return null
    val hex = s.removePrefix("#")
    return when (hex.length) {
        6 -> "#ff${hex.lowercase(Locale.ROOT)}"
        8 -> "#${hex.lowercase(Locale.ROOT)}"
        else -> null
    }
}
