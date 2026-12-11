package app.absentmotion.ui.editor.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.R
import app.absentmotion.editor.EditorState
import app.absentmotion.editor.editSelected
import app.absentmotion.editor.stepBack
import app.absentmotion.model.AnimatorBasedOn
import app.absentmotion.model.AnimatorPropId
import app.absentmotion.model.AnimatorShape
import app.absentmotion.model.KeyScope
import app.absentmotion.model.Layer
import app.absentmotion.model.PropRef
import app.absentmotion.model.TextAnimator
import app.absentmotion.model.TextAnimatorPreset
import app.absentmotion.model.TextAnimatorPresets
import app.absentmotion.model.addAnimatorProperty
import app.absentmotion.model.addTextAnimator
import app.absentmotion.model.animatorPropColor
import app.absentmotion.model.animatorPropFloats
import app.absentmotion.model.animatorPropRef
import app.absentmotion.model.applyTextAnimatorPreset
import app.absentmotion.model.formatColor
import app.absentmotion.model.formatFloats
import app.absentmotion.model.perChar3D
import app.absentmotion.model.removeAnimatorProperty
import app.absentmotion.model.removeTextAnimator
import app.absentmotion.model.selectorPropRef
import app.absentmotion.model.textAnimators
import app.absentmotion.model.updateTextAnimatorSelectorAttr
import app.absentmotion.model.withPerChar3D
import app.absentmotion.ui.editor.PanelIcons
import app.absentmotion.ui.theme.Am
import kotlin.math.roundToInt

private val KeyActiveAmber = Color(0xFFFFB300)
private val CardRadius = RoundedCornerShape(8.dp)
private val PillRadius = RoundedCornerShape(6.dp)
private val ColorSwatches = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFF4D4F.toInt(),
    0xFFFFB300.toInt(),
    0xFF4ADE80.toInt(),
    0xFF38BDF8.toInt(),
    0xFFA78BFA.toInt(),
    0xFFF472B6.toInt(),
)

@Composable
fun TextAnimatorPanel(state: EditorState, modifier: Modifier = Modifier) {
    val layer = state.selected ?: return
    val animators = layer.textAnimators
    var selectedAnim by remember(layer.id) { mutableIntStateOf(0) }
    val activeIdx = selectedAnim.coerceIn(0, (animators.size - 1).coerceAtLeast(0))
    var addPropOpen by remember { mutableStateOf(false) }
    var presetsOpen by remember { mutableStateOf(false) }
    var rangeExpanded by remember { mutableStateOf(true) }
    var advancedExpanded by remember { mutableStateOf(false) }

    Column(modifier.background(Am.Panel).padding(horizontal = 12.dp, vertical = 8.dp)) {
        // Top bar: Back | Presets | + Animate | Per-char 3D
        Row(
            Modifier.fillMaxWidth().height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(34.dp).clip(PillRadius).background(Am.Button).clickable { state.stepBack() },
                contentAlignment = Alignment.Center,
            ) {
                PanelIcon(PanelIcons.Back, Am.OnDark, size = 18.dp, description = stringResource(R.string.topbar_back))
            }
            TopPill("Presets", Am.Button, Am.OnDark) { presetsOpen = true }
            TopPill("+ Animate", Am.Accent, Color.Black) {
                if (animators.isEmpty()) {
                    state.editSelected { it.addTextAnimator() }
                    selectedAnim = 0
                }
                addPropOpen = true
            }
            Spacer(Modifier.weight(1f))
            Text("3D", color = Am.OnDarkDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Switch(
                checked = layer.perChar3D,
                onCheckedChange = { checked -> state.editSelected { it.withPerChar3D(checked) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Am.OnDark,
                    checkedTrackColor = Am.Accent,
                    uncheckedThumbColor = Am.OnDarkDim,
                    uncheckedTrackColor = Am.Button,
                ),
            )
        }

        Spacer(Modifier.height(6.dp))

        if (animators.isEmpty()) {
            Column(
                Modifier.fillMaxSize().clip(CardRadius).background(Am.Button).padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("No Text Animators", color = Am.OnDark, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Animate characters, words, or lines with 3D, blur, tracking & presets.", color = Am.OnDarkDim, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TopPill("+ Add Animator", Am.Accent, Color.Black) {
                        state.editSelected { it.addTextAnimator() }
                        selectedAnim = 0
                    }
                    TopPill("Browse Presets", Am.Field, Am.OnDark) { presetsOpen = true }
                }
            }
        } else {
            // Animator stack tabs
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                animators.forEachIndexed { i, anim ->
                    val active = i == activeIdx
                    Row(
                        Modifier.clip(PillRadius)
                            .background(if (active) Am.Accent.copy(alpha = 0.22f) else Am.Button)
                            .border(1.dp, if (active) Am.Accent else Color.Transparent, PillRadius)
                            .clickable { selectedAnim = i }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(anim.name, color = if (active) Am.OnDark else Am.OnDarkDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "×",
                            color = Am.OnDarkDim,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                state.editSelected { it.removeTextAnimator(i) }
                                if (selectedAnim >= animators.size - 1) selectedAnim = (animators.size - 2).coerceAtLeast(0)
                            },
                        )
                    }
                }
                TopPill("+", Am.Button, Am.OnDark) {
                    state.editSelected { it.addTextAnimator() }
                    selectedAnim = animators.size
                }
            }

            Spacer(Modifier.height(6.dp))

            val anim = animators[activeIdx]
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RangeSelectorCard(
                    state = state,
                    layer = layer,
                    anim = anim,
                    expanded = rangeExpanded,
                    onToggleExpand = { rangeExpanded = !rangeExpanded },
                    advancedExpanded = advancedExpanded,
                    onToggleAdvanced = { advancedExpanded = !advancedExpanded },
                )

                for (prop in anim.props) {
                    if (prop == AnimatorPropId.FillBlend && AnimatorPropId.FillColor in anim.props) continue
                    AnimatorPropertyCard(state = state, layer = layer, animIndex = anim.index, prop = prop)
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (addPropOpen && animators.isNotEmpty()) {
        val anim = animators[activeIdx]
        AddPropertyDialog(
            existing = anim.props.toSet(),
            onAdd = { prop ->
                state.editSelected { it.addAnimatorProperty(anim.index, prop) }
                addPropOpen = false
            },
            onDismiss = { addPropOpen = false },
        )
    }

    if (presetsOpen) {
        PresetsBrowserDialog(
            onSelect = { preset ->
                state.editSelected { it.applyTextAnimatorPreset(preset) }
                selectedAnim = animators.size
                presetsOpen = false
            },
            onDismiss = { presetsOpen = false },
        )
    }
}

@Composable
private fun TopPill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(PillRadius).background(bg).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun RangeSelectorCard(
    state: EditorState,
    layer: Layer,
    anim: TextAnimator,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    advancedExpanded: Boolean,
    onToggleAdvanced: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(CardRadius).background(Am.Button).padding(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (expanded) "▼  Range Selector" else "▶  Range Selector",
                color = Am.OnDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${anim.range.start.roundToInt()}% – ${anim.range.end.roundToInt()}%",
                color = Am.OnDarkDim,
                fontSize = 11.sp,
            )
        }
        if (!expanded) return@Column

        Spacer(Modifier.height(8.dp))
        SelectorSliderRow(state, layer, anim.index, "Start", "start", anim.range.start, 0f, 100f, "%")
        SelectorSliderRow(state, layer, anim.index, "End", "end", anim.range.end, 0f, 100f, "%")
        SelectorSliderRow(state, layer, anim.index, "Offset", "offset", anim.range.offset, -100f, 100f, "%")

        Spacer(Modifier.height(4.dp))
        Text(
            if (advancedExpanded) "▼  Advanced" else "▶  Advanced",
            color = Am.OnDarkDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleAdvanced).padding(vertical = 4.dp),
        )
        if (advancedExpanded) {
            Spacer(Modifier.height(6.dp))
            Text("Based On", color = Am.OnDarkDim, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AnimatorBasedOn.entries.forEach { option ->
                    val active = anim.range.basedOn == option
                    TopPill(option.label, if (active) Am.Accent else Am.Field, if (active) Color.Black else Am.OnDark) {
                        state.editSelected { it.updateTextAnimatorSelectorAttr(anim.index, "basedOn", "${option.ordinal}") }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Shape", color = Am.OnDarkDim, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AnimatorShape.entries.forEach { shape ->
                    val active = anim.range.shape == shape
                    TopPill(shape.label, if (active) Am.Accent else Am.Field, if (active) Color.Black else Am.OnDark) {
                        state.editSelected { it.updateTextAnimatorSelectorAttr(anim.index, "shape", "${shape.ordinal}") }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            SelectorSliderRow(state, layer, anim.index, "Ease High", "easeHigh", anim.range.easeHigh, -100f, 100f, "%")
            SelectorSliderRow(state, layer, anim.index, "Ease Low", "easeLow", anim.range.easeLow, -100f, 100f, "%")

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Randomize Order", color = Am.OnDark, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = anim.range.randomizeOrder,
                    onCheckedChange = { checked ->
                        state.editSelected { it.updateTextAnimatorSelectorAttr(anim.index, "randomize", if (checked) "true" else "false") }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Am.OnDark, checkedTrackColor = Am.Accent),
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Random Seed: ${anim.range.randomSeed}", color = Am.OnDark, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                TopPill("-", Am.Field, Am.OnDark) {
                    val next = (anim.range.randomSeed - 1).coerceAtLeast(1)
                    state.editSelected { it.updateTextAnimatorSelectorAttr(anim.index, "seed", "$next") }
                }
                TopPill("+", Am.Field, Am.OnDark) {
                    val next = anim.range.randomSeed + 1
                    state.editSelected { it.updateTextAnimatorSelectorAttr(anim.index, "seed", "$next") }
                }
            }
        }
    }
}

@Composable
private fun SelectorSliderRow(
    state: EditorState,
    layer: Layer,
    animIndex: Int,
    label: String,
    propName: String,
    value: Float,
    min: Float,
    max: Float,
    unit: String,
) {
    val ref = selectorPropRef(animIndex, propName)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Am.OnDark, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(8.dp))
            Text("${formatFixed(value, 1)}$unit", color = Am.OnDarkDim, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            KeyframeInlineControls(state, layer, ref, formatFloats(floatArrayOf(value)))
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = { next ->
                state.editSelected { it.withValue(ref, formatFloats(floatArrayOf(next))) }
            },
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = Am.Accent, activeTrackColor = Am.Accent, inactiveTrackColor = Am.Field),
        )
    }
}

@Composable
private fun AnimatorPropertyCard(state: EditorState, layer: Layer, animIndex: Int, prop: AnimatorPropId) {
    val ref = animatorPropRef(animIndex, prop)
    Column(Modifier.fillMaxWidth().clip(CardRadius).background(Am.Button).padding(10.dp)) {
        if (prop.type == "color") {
            val col = layer.animatorPropColor(animIndex, prop)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(prop.label, color = Am.OnDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(16.dp).clip(CircleShape).background(Color(col)).border(1.dp, Am.OnDarkDim, CircleShape))
                Spacer(Modifier.weight(1f))
                KeyframeInlineControls(state, layer, ref, formatColor(col))
                Spacer(Modifier.width(6.dp))
                Text(
                    "×",
                    color = Am.OnDarkDim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { state.editSelected { it.removeAnimatorProperty(animIndex, prop) } }.padding(horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorSwatches.forEach { swatch ->
                    val selected = swatch == col
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(Color(swatch))
                            .border(if (selected) 2.dp else 1.dp, if (selected) Am.Accent else Am.OnDarkDim, CircleShape)
                            .clickable { state.editSelected { it.withValue(ref, formatColor(swatch)) } },
                    )
                }
            }
            if (prop == AnimatorPropId.FillColor) {
                Spacer(Modifier.height(6.dp))
                val blendRef = animatorPropRef(animIndex, AnimatorPropId.FillBlend)
                val blend = layer.animatorPropFloats(animIndex, AnimatorPropId.FillBlend)[0]
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Blend", color = Am.OnDarkDim, fontSize = 11.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("${blend.roundToInt()}%", color = Am.OnDark, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    KeyframeInlineControls(state, layer, blendRef, formatFloats(floatArrayOf(blend)))
                }
                Slider(
                    value = blend.coerceIn(0f, 100f),
                    onValueChange = { v -> state.editSelected { it.withValue(blendRef, formatFloats(floatArrayOf(v))) } },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = Am.Accent, activeTrackColor = Am.Accent, inactiveTrackColor = Am.Field),
                )
            }
        } else {
            val values = layer.animatorPropFloats(animIndex, prop)
            val summary = if (values.size == 1) "${formatFixed(values[0], 1)}${prop.unit}"
            else values.mapIndexed { idx, v -> "${prop.axes.getOrElse(idx) { "" }}:${formatFixed(v, 0)}" }.joinToString("  ")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(prop.label, color = Am.OnDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text(summary, color = Am.OnDarkDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                KeyframeInlineControls(state, layer, ref, formatFloats(values))
                Spacer(Modifier.width(6.dp))
                Text(
                    "×",
                    color = Am.OnDarkDim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { state.editSelected { it.removeAnimatorProperty(animIndex, prop) } }.padding(horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            values.indices.forEach { axisIdx ->
                val axisName = prop.axes.getOrElse(axisIdx) { "" }
                if (axisName.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(axisName, color = Am.OnDarkDim, fontSize = 11.sp, modifier = Modifier.width(18.dp))
                        Slider(
                            value = values[axisIdx].coerceIn(prop.min, prop.max),
                            onValueChange = { next ->
                                val updated = values.copyOf().also { it[axisIdx] = next }
                                state.editSelected { it.withValue(ref, formatFloats(updated)) }
                            },
                            valueRange = prop.min..prop.max,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = Am.Accent, activeTrackColor = Am.Accent, inactiveTrackColor = Am.Field),
                        )
                    }
                } else {
                    Slider(
                        value = values[axisIdx].coerceIn(prop.min, prop.max),
                        onValueChange = { next ->
                            val updated = values.copyOf().also { it[axisIdx] = next }
                            state.editSelected { it.withValue(ref, formatFloats(updated)) }
                        },
                        valueRange = prop.min..prop.max,
                        colors = SliderDefaults.colors(thumbColor = Am.Accent, activeTrackColor = Am.Accent, inactiveTrackColor = Am.Field),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyframeInlineControls(state: EditorState, layer: Layer, ref: PropRef, currentVal: String) {
    val onKey = layer.onKeyframe(ref)
    val times = layer.keyframeTimes(KeyScope(ref))
    val nowMs = state.sampleMs
    val prevMs = times.lastOrNull { it < nowMs - 1 }
    val nextMs = times.firstOrNull { it > nowMs + 1 }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (times.isNotEmpty()) {
            Text(
                "<",
                color = if (prevMs != null) Am.OnDark else Am.OnDarkDim.copy(alpha = 0.35f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(enabled = prevMs != null) { prevMs?.let { state.frame = state.scene.frameAt(it) } }.padding(horizontal = 4.dp),
            )
        }
        Text(
            "◆",
            color = if (onKey) KeyActiveAmber else Am.OnDarkDim,
            fontSize = 15.sp,
            modifier = Modifier.clickable { state.editSelected { it.withKeyframeToggled(ref, currentVal) } }.padding(horizontal = 4.dp),
        )
        if (times.isNotEmpty()) {
            Text(
                ">",
                color = if (nextMs != null) Am.OnDark else Am.OnDarkDim.copy(alpha = 0.35f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(enabled = nextMs != null) { nextMs?.let { state.frame = state.scene.frameAt(it) } }.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun AddPropertyDialog(
    existing: Set<AnimatorPropId>,
    onAdd: (AnimatorPropId) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Am.Panel,
        titleContentColor = Am.OnDark,
        title = { Text("Add Property", color = Am.OnDark, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 340.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AnimatorPropId.Addable.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { prop ->
                            val added = prop in existing
                            Box(
                                Modifier.weight(1f).clip(PillRadius)
                                    .background(if (added) Am.Field.copy(alpha = 0.45f) else Am.Button)
                                    .clickable(enabled = !added) { onAdd(prop) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                Text(prop.label, color = if (added) Am.OnDarkDim else Am.OnDark, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            TopPill("Close", Am.Button, Am.OnDark, onClick = onDismiss)
        },
    )
}

@Composable
private fun PresetsBrowserDialog(
    onSelect: (TextAnimatorPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val filtered = remember(query, category) {
        TextAnimatorPresets.All.filter { preset ->
            (category == "All" || preset.category == category) &&
                (query.isBlank() || preset.name.contains(query, ignoreCase = true) || preset.subtitle.contains(query, ignoreCase = true))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Am.Panel,
        titleContentColor = Am.OnDark,
        title = { Text("Text Animator Presets", color = Am.OnDark, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search presets…", color = Am.OnDarkDim, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Am.OnDark,
                        unfocusedTextColor = Am.OnDark,
                        focusedBorderColor = Am.Accent,
                        unfocusedBorderColor = Am.Field,
                        cursorColor = Am.Accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextAnimatorPresets.Categories.forEach { cat ->
                        val active = cat == category
                        TopPill(cat, if (active) Am.Accent else Am.Button, if (active) Color.Black else Am.OnDark) { category = cat }
                    }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { preset ->
                        Column(
                            Modifier.fillMaxWidth().clip(CardRadius).background(Am.Button).clickable { onSelect(preset) }.padding(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(preset.name, color = Am.OnDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (preset.perChar3D) {
                                    Text("3D", color = KeyActiveAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(preset.subtitle, color = Am.OnDarkDim, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TopPill("Close", Am.Button, Am.OnDark, onClick = onDismiss)
        },
    )
}
