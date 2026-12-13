package app.absentmotion.ui.editor.effects

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.R
import app.absentmotion.effects.AddedEffectCategory
import app.absentmotion.effects.EffectCatalog
import app.absentmotion.effects.EffectDefinition
import app.absentmotion.effects.EffectPreset
import app.absentmotion.effects.EffectSuite
import app.absentmotion.effects.suite
import app.absentmotion.ui.editor.ChromeIcons
import app.absentmotion.ui.editor.DropOrRise
import app.absentmotion.ui.editor.MenuPopup
import app.absentmotion.ui.editor.MenuRow
import app.absentmotion.ui.editor.PanelIcons
import app.absentmotion.ui.editor.rightClick
import app.absentmotion.ui.home.handCursor
import app.absentmotion.ui.home.hoverFill
import app.absentmotion.ui.theme.Am
import app.absentmotion.ui.theme.Presence
import app.absentmotion.ui.theme.TilePress
import app.absentmotion.ui.theme.pressScale
import app.absentmotion.ui.tutorial.tutorialGuard
import app.absentmotion.ui.tutorial.tutorialTarget
import kotlinx.coroutines.launch

internal val NovaBg = Color(0xFF14151A)
internal val NovaCard = Color(0xFF1C1E26)
internal val NovaBorder = Color(0xFF2A2D3A)
internal val NovaPill = Color(0xFF232632)

internal data class CreativeCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val match: (EffectDefinition) -> Boolean,
)

private val HighlightKeys = listOf(
    "aedeepglow",
    "sapphiretextureflux",
    "deepglow",
    "liquidglass",
    "sapphireglow",
    "sapphirerays",
    "bccfastfilmglow",
    "rays",
    "voronoicells",
    "bumpmap2",
)

internal val CreativeCollections: List<CreativeCollection> = listOf(
    CreativeCollection(
        id = "action_mmv",
        title = "Action MMV",
        subtitle = "Shakes, zoom bursts & impact",
        accent = Color(0xFFEF4444),
    ) { e ->
        val s = "${e.key} ${e.name}".lowercase()
        e.category == "move" || "zoom" in s || "shake" in s || "pulse" in s || "shock" in s || "impact" in s || "speed" in s
    },
    CreativeCollection(
        id = "dark_mmv",
        title = "Dark MMV",
        subtitle = "Moody grades, vignette & noir",
        accent = Color(0xFF8B5CF6),
    ) { e ->
        val s = "${e.key} ${e.name}".lowercase()
        "dark" in s || "moody" in s || "noir" in s || "vignette" in s || "cold" in s || "bleach" in s || "shadow" in s || "monochrome" in s
    },
    CreativeCollection(
        id = "glow_glamour",
        title = "Glow & Glamour",
        subtitle = "Blooms, halation & film looks",
        accent = Color(0xFFF59E0B),
    ) { e ->
        val s = "${e.key} ${e.name}".lowercase()
        "glow" in s || "bloom" in s || "halation" in s || "lux" in s || "vibrance" in s || "curve" in s || "color" in s
    },
    CreativeCollection(
        id = "retro_vhs",
        title = "Retro VHS",
        subtitle = "CRT, tape tracking & scanlines",
        accent = Color(0xFF10B981),
    ) { e ->
        val s = "${e.key} ${e.name}".lowercase()
        "vhs" in s || "crt" in s || "scanline" in s || "retro" in s || "oldfilm" in s || "super8" in s || "tape" in s || "tv" in s
    },
    CreativeCollection(
        id = "glitch_pack",
        title = "Glitch Pack",
        subtitle = "RGB split, pixel sort & data",
        accent = Color(0xFF22D3EE),
    ) { e ->
        val s = "${e.key} ${e.name}".lowercase()
        "glitch" in s || "rgb" in s || "chromatic" in s || "pixelsort" in s || "pixel sort" in s || "datacollapse" in s || "vsync" in s
    },
)

@Composable
internal fun SuiteFilterBar(
    selected: EffectSuite,
    counts: Map<EffectSuite, Int>,
    onSelect: (EffectSuite) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(NovaBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EffectSuite.entries.forEach { suite ->
            val count = if (suite == EffectSuite.All) counts.values.sum() else (counts[suite] ?: 0)
            if (suite == EffectSuite.All || count > 0 || suite == EffectSuite.TojiMotion || suite == EffectSuite.UltraMotion) {
                val active = suite == selected
                val dot = Color(suite.dotColor)
                Row(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) dot.copy(alpha = 0.18f) else NovaCard)
                        .border(1.dp, if (active) dot.copy(alpha = 0.75f) else NovaBorder, RoundedCornerShape(18.dp))
                        .handCursor()
                        .clickable { onSelect(suite) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                    Text(
                        suite.label,
                        color = if (active) Color.White else Am.OnDark,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) dot.copy(alpha = 0.25f) else NovaPill)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            "$count",
                            color = if (active) Color.White else Am.OnDarkDim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SuiteSubcategoryBar(
    catalog: EffectCatalog,
    suiteEffects: List<EffectDefinition>,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
) {
    val cats = remember(suiteEffects, catalog) {
        val grouped = suiteEffects.groupBy { it.category ?: "other" }
        catalog.categories.filter { (k, _) -> grouped.containsKey(k) }.map { (k, label) ->
            Triple(k, label, grouped[k]?.size ?: 0)
        }
    }
    if (cats.size <= 1) return
    Row(
        Modifier
            .fillMaxWidth()
            .background(NovaBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allActive = selectedCategory == null
        Box(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (allActive) Am.Accent else NovaCard)
                .border(1.dp, if (allActive) Am.Accent else NovaBorder, RoundedCornerShape(14.dp))
                .handCursor()
                .clickable { onSelectCategory(null) }
                .padding(horizontal = 11.dp, vertical = 6.dp),
        ) {
            Text(
                "All (${suiteEffects.size})",
                color = if (allActive) Color.Black else Am.OnDark,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
        cats.forEach { (key, label, count) ->
            val active = selectedCategory == key
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) Am.Accent else NovaCard)
                    .border(1.dp, if (active) Am.Accent else NovaBorder, RoundedCornerShape(14.dp))
                    .handCursor()
                    .clickable { onSelectCategory(key) }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Text(
                    "$label ($count)",
                    color = if (active) Color.Black else Am.OnDark,
                    fontSize = 11.5.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
internal fun HighlightsSection(
    catalog: EffectCatalog,
    favourites: Set<String>,
    pick: (EffectDefinition) -> Unit,
    detail: (EffectDefinition) -> Unit,
) {
    val highlights = remember(catalog) {
        HighlightKeys.mapNotNull { k -> catalog.allDefinitions.firstOrNull { it.key == k } }.take(8)
    }
    if (highlights.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)) {
        Text(
            "✨ Highlights",
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            color = Am.OnDark,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            highlights.forEach { effect ->
                val press = remember { MutableInteractionSource() }
                val blocked = LocalBlockedCategory.current
                val enabled = effect.usable(blocked)
                Column(
                    Modifier
                        .width(140.dp)
                        .pressScale(press, TilePress)
                        .alpha(if (enabled) 1f else 0.35f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NovaCard)
                        .border(1.dp, NovaBorder, RoundedCornerShape(14.dp))
                        .handCursor()
                        .rightClick { detail(effect) }
                        .combinedClickable(
                            interactionSource = press,
                            indication = LocalIndication.current,
                            onClick = { pick(effect) },
                            onLongClick = { detail(effect) },
                        )
                        .padding(8.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NovaBg),
                    ) {
                        Thumbnail(catalog, effect.thumbnail, Modifier.fillMaxSize(), ContentScale.Crop)
                        if (effect.id in favourites) {
                            Icon(
                                PanelIcons.StarFilled,
                                null,
                                Modifier.align(Alignment.TopEnd).padding(5.dp).size(15.dp),
                                tint = Am.Favorite,
                            )
                        }
                        if (!effect.isAdded) {
                            SuiteBadgePill(effect, Modifier.align(Alignment.BottomStart))
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        effect.name,
                        color = Am.OnDark,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        effect.suite().label,
                        color = Am.OnDarkDim,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun CreativeCollectionsSection(
    definitions: List<EffectDefinition>,
    onOpenCollection: (CreativeCollection) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)) {
        Text(
            "🎨 Creative Collections",
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            color = Am.OnDark,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CreativeCollections.forEach { col ->
                val count = remember(definitions, col.id) { definitions.count(col.match) }
                Box(
                    Modifier
                        .width(164.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(col.accent.copy(alpha = 0.22f), NovaCard),
                            ),
                        )
                        .border(1.dp, col.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .handCursor()
                        .clickable { onOpenCollection(col) },
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(col.accent.copy(alpha = 0.10f)),
                    )
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(col.accent))
                            Text(
                                col.title,
                                color = Am.OnDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            col.subtitle,
                            color = Am.OnDarkDim,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(col.accent.copy(alpha = 0.18f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "$count effects",
                                color = col.accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecentOrFavoritesStrip(
    catalog: EffectCatalog,
    recent: List<String>,
    favourites: Set<String>,
    presetFavourites: app.absentmotion.effects.PresetFavourites,
    favPage: Boolean,
    onFavPage: (Boolean) -> Unit,
    pick: (EffectDefinition) -> Unit,
    addPreset: (EffectDefinition, EffectPreset) -> Unit,
    detail: (EffectDefinition) -> Unit,
) {
    val shown: List<Pair<EffectDefinition, EffectPreset?>> = remember(catalog, recent, favourites, presetFavourites, favPage) {
        if (favPage) {
            presetFavourites.resolve(catalog.allDefinitions).map { it.first to it.second } +
                favourites.mapNotNull(catalog::find).map { it to null }
        } else {
            recent.mapNotNull(catalog::find).distinct().take(12).map { it to null }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StripTogglePill(
                label = "🕒 Recently Used",
                active = !favPage,
                accent = Am.Accent,
                onClick = { onFavPage(false) },
            )
            StripTogglePill(
                label = "★ Favorites",
                active = favPage,
                accent = Am.Favorite,
                onClick = { onFavPage(true) },
            )
        }
        if (shown.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NovaCard)
                    .border(1.dp, NovaBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (favPage) R.string.effectbrowser_favorite_empty else R.string.effectbrowser_recent_empty),
                    color = Am.OnDarkDim,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shown.forEach { (effect, preset) ->
                    val press = remember { MutableInteractionSource() }
                    val blocked = LocalBlockedCategory.current
                    val enabled = effect.usable(blocked)
                    Column(
                        Modifier
                            .width(92.dp)
                            .pressScale(press, TilePress)
                            .alpha(if (enabled) 1f else 0.35f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NovaCard)
                            .border(1.dp, NovaBorder, RoundedCornerShape(12.dp))
                            .handCursor()
                            .rightClick { detail(effect) }
                            .combinedClickable(
                                interactionSource = press,
                                indication = LocalIndication.current,
                                onClick = { if (preset == null) pick(effect) else addPreset(effect, preset) },
                                onLongClick = { detail(effect) },
                            )
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NovaBg),
                        ) {
                            Thumbnail(catalog, preset?.let(effect::thumbnail) ?: effect.thumbnail, Modifier.fillMaxSize(), ContentScale.Crop)
                            if (preset != null || effect.id in favourites) {
                                Icon(PanelIcons.StarFilled, null, Modifier.align(Alignment.TopEnd).padding(3.dp).size(12.dp), tint = Am.Favorite)
                            }
                            if (!effect.isAdded) SuiteBadgePill(effect, Modifier.align(Alignment.BottomStart))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            preset?.name ?: effect.name,
                            color = Am.OnDark,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StripTogglePill(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) accent.copy(alpha = 0.18f) else NovaCard)
            .border(1.dp, if (active) accent.copy(alpha = 0.7f) else NovaBorder, RoundedCornerShape(16.dp))
            .handCursor()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            color = if (active) Color.White else Am.OnDarkDim,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

internal data class NovaCategoryItem(
    val id: String,
    val title: String,
    val count: Int,
    val accent: Color,
    val glyph: String,
    val onClick: () -> Unit,
)

private fun categoryAccentAndGlyph(key: String): Pair<Color, String> = when (key) {
    "color" -> Color(0xFFF59E0B) to "◐"
    "drawing" -> Color(0xFFEC4899) to "✎"
    "blur" -> Color(0xFF38BDF8) to "◎"
    "distort" -> Color(0xFFA78BFA) to "◈"
    "procedural" -> Color(0xFF10B981) to "❖"
    "3d" -> Color(0xFF60A5FA) to "⬡"
    "move" -> Color(0xFFEF4444) to "✥"
    "repeat" -> Color(0xFF22D3EE) to "⊞"
    "key" -> Color(0xFF14B8A6) to "▣"
    "opacity" -> Color(0xFF94A3B8) to "◑"
    "text" -> Color(0xFFFBBF24) to "T"
    "other" -> Color(0xFF818CF8) to "⋯"
    "new" -> Color(0xFF34D399) to "★"
    "ai" -> Color(0xFF34D399) to "✦"
    "audio" -> Color(0xFF38BDF8) to "♪"
    "toji" -> Color(0xFFF97316) to "⚡"
    "ultra" -> Color(0xFF818CF8) to "◆"
    AddedEffectCategory -> Color(0xFF60A5FA) to "+"
    else -> Color(0xFFA78BFA) to "◈"
}

@Composable
internal fun NovaCategoryGrid(
    items: List<NovaCategoryItem>,
    columns: Int = 2,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Categories & Packs",
            Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            color = Am.OnDark,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    NovaCategoryCard(item, Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun NovaCategoryCard(item: NovaCategoryItem, modifier: Modifier) {
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(press, TilePress)
            .clip(RoundedCornerShape(14.dp))
            .background(NovaCard)
            .border(1.dp, NovaBorder, RoundedCornerShape(14.dp))
            .handCursor()
            .clickable(interactionSource = press, indication = LocalIndication.current, onClick = item.onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(item.accent.copy(alpha = 0.16f))
                .border(1.dp, item.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                item.glyph,
                color = item.accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                color = Am.OnDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${item.count} effects",
                color = Am.OnDarkDim,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}

internal fun categoryDisplayInfo(key: String): Pair<Color, String> = categoryAccentAndGlyph(key)

@Composable
internal fun NovaEffectCard(
    catalog: EffectCatalog,
    effect: EffectDefinition,
    favourite: Boolean,
    showSuiteBadge: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavourite: (() -> Unit)? = null,
    target: String? = null,
) {
    val press = remember { MutableInteractionSource() }
    val importer = LocalAddedEffectImport.current
    val scope = rememberCoroutineScope()
    var menu by remember(effect.id) { mutableStateOf(false) }
    val hold: () -> Unit = if (effect.isAdded && importer != null) ({ menu = true }) else onLongClick
    val enabled = effect.usable(LocalBlockedCategory.current)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .tutorialTarget(target)
            .tutorialGuard()
            .pressScale(press, TilePress)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(12.dp))
            .background(NovaCard)
            .border(1.dp, NovaBorder, RoundedCornerShape(12.dp))
            .hoverFill(12.dp, Color.White.copy(alpha = 0.06f))
            .handCursor()
            .rightClick(hold)
            .combinedClickable(
                interactionSource = press,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = hold,
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(NovaBg),
        ) {
            Thumbnail(catalog, effect.thumbnail, Modifier.fillMaxSize(), ContentScale.Crop)
            if (effect.isAdded) {
                AddedEffectBadge(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(NovaBg.copy(alpha = 0.85f))
                        .padding(2.dp),
                )
                if (importer != null) Presence(menu) {
                    MenuPopup(DropOrRise, { menu = false }, TransformOrigin(0.5f, 0f), fit = true) {
                        val categoryName = catalog.categories.firstOrNull { it.first == effect.category }?.second
                        if (categoryName != null) {
                            val shown = catalog.isShownInCategory(effect)
                            val label = if (shown) R.string.added_effect_remove_from_category else R.string.added_effect_show_in_category
                            MenuRow(stringResource(label, categoryName), icon = if (shown) ChromeIcons.Minus else ChromeIcons.Plus) {
                                menu = false
                                scope.launch { importer.showInCategory(effect.id, !shown) }
                            }
                        }
                        MenuRow(stringResource(R.string.added_effect_remove), icon = ChromeIcons.Trash) {
                            menu = false
                            importer.removing = effect
                        }
                    }
                }
            }
            if (showSuiteBadge && !effect.isAdded) {
                SuiteBadgePill(effect, Modifier.align(Alignment.BottomStart))
            }
            if (catalog.isNew(effect)) {
                Text(
                    stringResource(R.string.t_new),
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Am.Accent)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    color = Am.OnAccent,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            if (onToggleFavourite != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onToggleFavourite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (favourite) PanelIcons.StarFilled else PanelIcons.Star,
                        null,
                        Modifier.size(13.dp),
                        tint = if (favourite) Am.Favorite else Am.OnDarkDim,
                    )
                }
            } else if (favourite) {
                Icon(
                    PanelIcons.StarFilled,
                    null,
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp),
                    tint = Am.Favorite,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            effect.name,
            Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            color = Am.OnDark,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SuiteBadgePill(effect: EffectDefinition, modifier: Modifier = Modifier) {
    val suite = effect.suite()
    if (suite.badge.isEmpty()) return
    Box(
        modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            suite.badge,
            color = Color(suite.dotColor),
            fontSize = 8.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
