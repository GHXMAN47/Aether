package app.absentmotion.model

import java.util.Locale

enum class AnimatorBasedOn(val label: String) {
    Characters("Characters"),
    CharactersExcludingSpaces("Chars (No Spaces)"),
    Words("Words"),
    Lines("Lines"),
}

enum class AnimatorShape(val label: String) {
    Square("Square"),
    RampUp("Ramp Up"),
    RampDown("Ramp Down"),
    Triangle("Triangle"),
    Round("Round"),
    Smooth("Smooth"),
}

enum class AnimatorPropId(
    val xmlName: String,
    val label: String,
    val type: String,
    val defaultValue: String,
    val axes: List<String>,
    val min: Float,
    val max: Float,
    val step: Float,
    val unit: String = "",
) {
    AnchorPoint("anchorPoint", "Anchor Point", "vec3", "0.000000,0.000000,0.000000", listOf("X", "Y", "Z"), -500f, 500f, 1f, "px"),
    Position("position", "Position", "vec3", "0.000000,0.000000,0.000000", listOf("X", "Y", "Z"), -1000f, 1000f, 1f, "px"),
    Scale("scale", "Scale", "vec3", "100.000000,100.000000,100.000000", listOf("X", "Y", "Z"), 0f, 500f, 1f, "%"),
    Skew("skew", "Skew", "float", "0.000000", listOf(""), -85f, 85f, 0.5f, "°"),
    SkewAxis("skewAxis", "Skew Axis", "float", "0.000000", listOf(""), -180f, 180f, 1f, "°"),
    Rotation("rotation", "Rotation", "vec3", "0.000000,0.000000,0.000000", listOf("X", "Y", "Z"), -720f, 720f, 1f, "°"),
    Opacity("opacity", "Opacity", "float", "100.000000", listOf(""), 0f, 100f, 1f, "%"),
    FillColor("fillColor", "Fill Color", "color", "#ffffffff", emptyList(), 0f, 1f, 0.01f),
    FillBlend("fillBlend", "Fill Blend", "float", "100.000000", listOf(""), 0f, 100f, 1f, "%"),
    StrokeColor("strokeColor", "Stroke Color", "color", "#ff000000", emptyList(), 0f, 1f, 0.01f),
    StrokeWidth("strokeWidth", "Stroke Width", "float", "0.000000", listOf(""), 0f, 40f, 0.5f, "px"),
    Tracking("tracking", "Tracking", "float", "0.000000", listOf(""), -100f, 200f, 0.5f, "px"),
    CharOffset("charOffset", "Character Offset", "float", "0.000000", listOf(""), -64f, 64f, 1f),
    Blur("blur", "Blur", "vec2", "0.000000,0.000000", listOf("X", "Y"), 0f, 150f, 0.5f, "px"),
    ;

    companion object {
        val Addable: List<AnimatorPropId> = entries.filter { it != FillBlend }
        fun byXmlName(name: String): AnimatorPropId? = entries.firstOrNull { it.xmlName == name }
    }
}

data class TextAnimatorRange(
    val start: Float = 0f,
    val end: Float = 100f,
    val offset: Float = 0f,
    val basedOn: AnimatorBasedOn = AnimatorBasedOn.Characters,
    val shape: AnimatorShape = AnimatorShape.Square,
    val easeHigh: Float = 0f,
    val easeLow: Float = 0f,
    val randomizeOrder: Boolean = false,
    val randomSeed: Int = 1,
)

data class TextAnimator(
    val index: Int,
    val name: String,
    val range: TextAnimatorRange,
    val props: List<AnimatorPropId>,
    val node: XmlNode,
)

fun selectorPropRef(animIndex: Int, propName: String): PropRef =
    PropRef(PropRef.Kind.Child, "animator[$animIndex]/selector/$propName")

fun animatorPropRef(animIndex: Int, prop: AnimatorPropId): PropRef =
    PropRef(PropRef.Kind.Child, "animator[$animIndex]/properties/${prop.xmlName}")

val Layer.perChar3D: Boolean get() = node["perChar3D"] == "true"

fun Layer.withPerChar3D(enabled: Boolean): Layer =
    copy(node = node.with("perChar3D", if (enabled) "true" else null))

val Layer.textAnimators: List<TextAnimator>
    get() = node.children.filter { it.name == "animator" }.mapIndexed { i, anim ->
        val sel = anim.child("selector")
        val propsNode = anim.child("properties")
        val start = sel?.child("start")?.valueAt(t)?.finiteFloat() ?: sel?.get("start")?.finiteFloat() ?: 0f
        val end = sel?.child("end")?.valueAt(t)?.finiteFloat() ?: sel?.get("end")?.finiteFloat() ?: 100f
        val offset = sel?.child("offset")?.valueAt(t)?.finiteFloat() ?: sel?.get("offset")?.finiteFloat() ?: 0f
        val easeHigh = sel?.child("easeHigh")?.valueAt(t)?.finiteFloat() ?: sel?.get("easeHigh")?.finiteFloat() ?: 0f
        val easeLow = sel?.child("easeLow")?.valueAt(t)?.finiteFloat() ?: sel?.get("easeLow")?.finiteFloat() ?: 0f
        val basedOnIdx = (sel?.get("basedOn")?.toIntOrNull() ?: 0).coerceIn(0, AnimatorBasedOn.entries.lastIndex)
        val shapeIdx = (sel?.get("shape")?.toIntOrNull() ?: 0).coerceIn(0, AnimatorShape.entries.lastIndex)
        val randomize = sel?.get("randomize") == "true"
        val seed = sel?.get("seed")?.toIntOrNull() ?: 1
        val propIds = propsNode?.children?.mapNotNull { AnimatorPropId.byXmlName(it.name) } ?: emptyList()
        TextAnimator(
            index = i,
            name = anim["name"] ?: "Animator ${i + 1}",
            range = TextAnimatorRange(
                start = start,
                end = end,
                offset = offset,
                basedOn = AnimatorBasedOn.entries[basedOnIdx],
                shape = AnimatorShape.entries[shapeIdx],
                easeHigh = easeHigh,
                easeLow = easeLow,
                randomizeOrder = randomize,
                randomSeed = seed,
            ),
            props = propIds,
            node = anim,
        )
    }

fun Layer.animatorPropFloats(animIndex: Int, prop: AnimatorPropId): FloatArray {
    val defaults = floats(prop.defaultValue, floatArrayOf(0f))
    val text = element(animatorPropRef(animIndex, prop))?.valueAt(t) ?: return defaults
    return floats(text, defaults)
}

fun Layer.animatorPropColor(animIndex: Int, prop: AnimatorPropId): Int {
    val text = element(animatorPropRef(animIndex, prop))?.valueAt(t)
    return parseColor(text) ?: parseColor(prop.defaultValue) ?: 0xFFFFFFFF.toInt()
}

private fun defaultSelectorNode(): XmlNode = XmlNode(
    "selector",
    linkedMapOf("basedOn" to "0", "shape" to "0", "randomize" to "false", "seed" to "1"),
    listOf(
        XmlNode("start", mapOf("value" to "0.000000")),
        XmlNode("end", mapOf("value" to "100.000000")),
        XmlNode("offset", mapOf("value" to "0.000000")),
        XmlNode("easeHigh", mapOf("value" to "0.000000")),
        XmlNode("easeLow", mapOf("value" to "0.000000")),
    ),
)

fun Layer.addTextAnimator(name: String = "Animator ${textAnimators.size + 1}"): Layer {
    val animNode = XmlNode(
        "animator",
        linkedMapOf("name" to name),
        listOf(defaultSelectorNode(), XmlNode("properties")),
    )
    return copy(node = node.copy(children = node.children + animNode))
}

fun Layer.removeTextAnimator(index: Int): Layer {
    var seen = 0
    return copy(
        node = node.copy(
            children = node.children.filterNot { child ->
                child.name == "animator" && (seen++ == index)
            },
        ),
    )
}

fun Layer.updateTextAnimatorSelectorAttr(index: Int, attr: String, value: String): Layer {
    val anim = node.children.filter { it.name == "animator" }.getOrNull(index) ?: return this
    val sel = (anim.child("selector") ?: defaultSelectorNode()).with(attr, value)
    return copy(node = node.withPath("animator[$index]", anim.withChild("selector", sel)))
}

fun Layer.addAnimatorProperty(index: Int, prop: AnimatorPropId): Layer {
    val anim = node.children.filter { it.name == "animator" }.getOrNull(index) ?: return this
    val props = anim.child("properties") ?: XmlNode("properties")
    if (props.child(prop.xmlName) != null) return this
    val propNode = XmlNode(prop.xmlName, linkedMapOf("type" to prop.type, "value" to prop.defaultValue))
    var updated = copy(node = node.withPath("animator[$index]", anim.withChild("properties", props.copy(children = props.children + propNode))))
    if (prop == AnimatorPropId.FillColor && props.child(AnimatorPropId.FillBlend.xmlName) == null) {
        val blendNode = XmlNode(AnimatorPropId.FillBlend.xmlName, linkedMapOf("type" to AnimatorPropId.FillBlend.type, "value" to AnimatorPropId.FillBlend.defaultValue))
        val anim2 = updated.node.children.filter { it.name == "animator" }.getOrNull(index) ?: return updated
        val props2 = anim2.child("properties") ?: XmlNode("properties")
        updated = updated.copy(node = updated.node.withPath("animator[$index]", anim2.withChild("properties", props2.copy(children = props2.children + blendNode))))
    }
    return updated
}

fun Layer.removeAnimatorProperty(index: Int, prop: AnimatorPropId): Layer {
    val anim = node.children.filter { it.name == "animator" }.getOrNull(index) ?: return this
    val props = anim.child("properties") ?: return this
    val drop = if (prop == AnimatorPropId.FillColor) setOf(prop.xmlName, AnimatorPropId.FillBlend.xmlName) else setOf(prop.xmlName)
    val nextProps = props.copy(children = props.children.filterNot { it.name in drop })
    return copy(node = node.withPath("animator[$index]", anim.withChild("properties", nextProps)))
}

data class TextAnimatorPreset(
    val id: String,
    val name: String,
    val category: String,
    val subtitle: String,
    val perChar3D: Boolean,
    val build: (durationMs: Int) -> XmlNode,
)

private fun keyNode(name: String, keys: List<Keyframe>): XmlNode =
    XmlNode(name).withKeyframes(keys)

private fun valNode(name: String, type: String, value: String): XmlNode =
    XmlNode(name, linkedMapOf("type" to type, "value" to value))

private fun fmt(v: Float): String = String.format(Locale.US, "%.6f", v)

private fun easeOut(): String = "cubicBezier 0.16 1 0.3 1"
private fun easeInOut(): String = "cubicBezier 0.42 0 0.58 1"
private fun easeIn(): String = "cubicBezier 0.7 0 0.84 0"

object TextAnimatorPresets {
    val Categories = listOf("All", "3D & Kinetic", "Animate In / Out")

    val All: List<TextAnimatorPreset> = listOf(
        TextAnimatorPreset(
            id = "3d_random_spike_tumble_in",
            name = "3D Random Spike Tumble In",
            category = "3D & Kinetic",
            subtitle = "Per-char 3D • Ramp Up • Randomize • Scale Y 240% • Rot X 300° • Blur",
            perChar3D = true,
        ) { durMs ->
            val endT = (850f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "3D Spike Tumble"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.RampUp.ordinal}", "randomize" to "true", "seed" to "7"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("scale", "vec3", "100.000000,240.000000,100.000000"),
                            valNode("rotation", "vec3", "300.000000,0.000000,0.000000"),
                            valNode("opacity", "float", "0.000000"),
                            valNode("tracking", "float", "3.000000"),
                            valNode("blur", "vec2", "2.000000,55.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "3d_flip_in",
            name = "3D Flip In",
            category = "3D & Kinetic",
            subtitle = "Per-char 3D • Rot Y 90° • Fade in by character",
            perChar3D = true,
        ) { durMs ->
            val endT = (800f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "3D Flip In"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.RampUp.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            keyNode("start", listOf(Keyframe(0f, fmt(0f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("rotation", "vec3", "0.000000,90.000000,0.000000"),
                            valNode("opacity", "float", "0.000000"),
                            valNode("scale", "vec3", "80.000000,80.000000,100.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "3d_rotate_out",
            name = "3D Rotate Out",
            category = "3D & Kinetic",
            subtitle = "Per-char 3D • Rot X -180° Y 45° • Fade out",
            perChar3D = true,
        ) { durMs ->
            val startT = (1f - 850f / durMs.coerceAtLeast(100)).coerceIn(0f, 0.9f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "3D Rotate Out"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.RampDown.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            keyNode("end", listOf(Keyframe(startT, fmt(0f), easeIn()), Keyframe(1f, fmt(100f), easeIn()))),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("rotation", "vec3", "-180.000000,45.000000,0.000000"),
                            valNode("position", "vec3", "0.000000,-35.000000,120.000000"),
                            valNode("opacity", "float", "0.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "typewriter",
            name = "Typewriter",
            category = "Animate In / Out",
            subtitle = "Sharp character-by-character reveal",
            perChar3D = false,
        ) { durMs ->
            val endT = (1200f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Typewriter"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.Square.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            keyNode("start", listOf(Keyframe(0f, fmt(0f)), Keyframe(endT, fmt(100f)))),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode("properties", emptyMap(), listOf(valNode("opacity", "float", "0.000000"))),
                ),
            )
        },
        TextAnimatorPreset(
            id = "fade_up_by_character",
            name = "Fade Up By Character",
            category = "Animate In / Out",
            subtitle = "Smooth upward slide + fade per character",
            perChar3D = false,
        ) { durMs ->
            val endT = (800f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Fade Up"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.RampUp.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "50.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("position", "vec3", "0.000000,45.000000,0.000000"),
                            valNode("opacity", "float", "0.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "slide_in_by_word",
            name = "Slide In By Word",
            category = "Animate In / Out",
            subtitle = "Words slide in from left with motion blur",
            perChar3D = false,
        ) { durMs ->
            val endT = (900f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Slide By Word"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "${AnimatorBasedOn.Words.ordinal}", "shape" to "${AnimatorShape.RampUp.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "35.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("position", "vec3", "-80.000000,0.000000,0.000000"),
                            valNode("opacity", "float", "0.000000"),
                            valNode("blur", "vec2", "18.000000,0.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "pop_and_bounce",
            name = "Pop & Bounce",
            category = "Animate In / Out",
            subtitle = "Elastic scale pop per character",
            perChar3D = false,
        ) { durMs ->
            val endT = (900f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Pop & Bounce"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Triangle.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "60.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-60f), easeInOut()), Keyframe(endT, fmt(100f), easeInOut()))),
                            XmlNode("easeHigh", mapOf("value" to "40.000000")),
                            XmlNode("easeLow", mapOf("value" to "40.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("scale", "vec3", "165.000000,165.000000,100.000000"),
                            valNode("position", "vec3", "0.000000,-18.000000,0.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "opacity_flicker_out",
            name = "Opacity Flicker Out",
            category = "Animate In / Out",
            subtitle = "Randomized character fade out",
            perChar3D = false,
        ) { durMs ->
            val startT = (1f - 900f / durMs.coerceAtLeast(100)).coerceIn(0f, 0.9f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Flicker Out"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Square.ordinal}", "randomize" to "true", "seed" to "13"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            keyNode("end", listOf(Keyframe(startT, fmt(0f)), Keyframe(1f, fmt(100f)))),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode("properties", emptyMap(), listOf(valNode("opacity", "float", "0.000000"))),
                ),
            )
        },
        TextAnimatorPreset(
            id = "blur_glitch",
            name = "Blur Glitch",
            category = "Animate In / Out",
            subtitle = "Directional blur + random character offset",
            perChar3D = false,
        ) { durMs ->
            val endT = (750f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "Blur Glitch"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Smooth.ordinal}", "randomize" to "true", "seed" to "29"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("blur", "vec2", "36.000000,4.000000"),
                            valNode("charOffset", "float", "7.000000"),
                            valNode("skew", "float", "24.000000"),
                            valNode("opacity", "float", "20.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "tracking_expand",
            name = "Tracking Expand",
            category = "Animate In / Out",
            subtitle = "Cinematic letter-spacing expansion",
            perChar3D = false,
        ) { _ ->
            XmlNode(
                "animator",
                linkedMapOf("name" to "Tracking Expand"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.Square.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            keyNode("tracking", listOf(Keyframe(0f, fmt(0f), easeOut()), Keyframe(1f, fmt(24f), easeOut()))),
                            keyNode("opacity", listOf(Keyframe(0f, fmt(15f), easeOut()), Keyframe(0.35f, fmt(100f), easeOut()))),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "wave",
            name = "Wave",
            category = "Animate In / Out",
            subtitle = "Smooth traveling wave across characters",
            perChar3D = false,
        ) { _ ->
            XmlNode(
                "animator",
                linkedMapOf("name" to "Wave"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Round.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "45.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-45f)), Keyframe(1f, fmt(100f)))),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("position", "vec3", "0.000000,-32.000000,0.000000"),
                            valNode("scale", "vec3", "118.000000,118.000000,100.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "random_jitter_ransom",
            name = "Random Jitter / Ransom Style",
            category = "Animate In / Out",
            subtitle = "Randomized scale, tilt & vertical jitter",
            perChar3D = false,
        ) { _ ->
            XmlNode(
                "animator",
                linkedMapOf("name" to "Ransom Jitter"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Triangle.ordinal}", "randomize" to "true", "seed" to "42"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            XmlNode("offset", mapOf("value" to "0.000000")),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("rotation", "vec3", "0.000000,0.000000,14.000000"),
                            valNode("scale", "vec3", "130.000000,130.000000,100.000000"),
                            valNode("position", "vec3", "0.000000,-12.000000,0.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "textevo_cascade",
            name = "TextEvo Cascade (Nova)",
            category = "3D & Kinetic",
            subtitle = "Nova TextEvo • Smooth scale, rotation & tracking cascade",
            perChar3D = false,
        ) { durMs ->
            val endT = (900f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "TextEvo Cascade"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "0", "shape" to "${AnimatorShape.RampUp.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "30.000000")),
                            XmlNode("easeLow", mapOf("value" to "-20.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("position", "vec3", "0.000000,32.000000,0.000000"),
                            valNode("scale", "vec3", "70.000000,70.000000,100.000000"),
                            valNode("rotation", "vec3", "0.000000,0.000000,-18.000000"),
                            valNode("opacity", "float", "0.000000"),
                            valNode("tracking", "float", "8.000000"),
                        ),
                    ),
                ),
            )
        },
        TextAnimatorPreset(
            id = "textevo_center_burst",
            name = "TextEvo Center Burst (Nova)",
            category = "3D & Kinetic",
            subtitle = "Nova TextEvo • 3D burst from center with blur",
            perChar3D = true,
        ) { durMs ->
            val endT = (850f / durMs.coerceAtLeast(100)).coerceIn(0.05f, 1f)
            XmlNode(
                "animator",
                linkedMapOf("name" to "TextEvo Burst"),
                listOf(
                    XmlNode(
                        "selector",
                        linkedMapOf("basedOn" to "1", "shape" to "${AnimatorShape.Smooth.ordinal}", "randomize" to "false", "seed" to "1"),
                        listOf(
                            XmlNode("start", mapOf("value" to "0.000000")),
                            XmlNode("end", mapOf("value" to "100.000000")),
                            keyNode("offset", listOf(Keyframe(0f, fmt(-100f), easeOut()), Keyframe(endT, fmt(100f), easeOut()))),
                            XmlNode("easeHigh", mapOf("value" to "0.000000")),
                            XmlNode("easeLow", mapOf("value" to "0.000000")),
                        ),
                    ),
                    XmlNode(
                        "properties",
                        emptyMap(),
                        listOf(
                            valNode("scale", "vec3", "180.000000,180.000000,100.000000"),
                            valNode("rotation", "vec3", "45.000000,35.000000,0.000000"),
                            valNode("opacity", "float", "0.000000"),
                            valNode("blur", "vec2", "20.000000,20.000000"),
                        ),
                    ),
                ),
            )
        },
    )
}

fun Layer.applyTextAnimatorPreset(preset: TextAnimatorPreset): Layer {
    val durMs = (endTime - startTime).coerceAtLeast(100)
    val animNode = preset.build(durMs)
    return withPerChar3D(perChar3D || preset.perChar3D)
        .copy(node = node.copy(children = node.children + animNode))
}
