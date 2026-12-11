package app.absentmotion.ui.editor.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.effects.EffectCatalog
import app.absentmotion.effects.EffectDefinition
import app.absentmotion.effects.EffectSuite
import app.absentmotion.effects.suite
import app.absentmotion.ui.theme.Am

internal data class CreativeCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val match: (EffectDefinition) -> Boolean,
)

private val HighlightKeys = listOf(
    "deepglow",
    "warmglow",
    "voronoicells",
    "bumpmap2",
    "mblooksrenoiser",
    "bccdamagedtv",
    "sapphirepixelsort",
    "nvblurrrprism",
    "capcutcyberpunk",
    "gmaurora",
    "novafire",
    "tclux",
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
        id = "glow_cc",
        title = "Glow & CC",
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
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EffectSuite.entries.forEach { suite ->
            val count = if (suite == EffectSuite.All) counts.values.sum() else (counts[suite] ?: 0)
            if (suite == EffectSuite.All || count > 0 || suite == EffectSuite.TojiMotion || suite == EffectSuite.UltraMotion) {
                val active = suite == selected
                Row(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(if (active) Am.Accent.copy(alpha = 0.22f) else Am.Button)
                        .border(1.dp, if (active) Am.Accent else Color.Transparent, RoundedCornerShape(16.dp))
                        .clickable { onSelect(suite) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(suite.dotColor)))
                    Text(
                        "${suite.label} ($count)",
                        color = if (active) Am.OnDark else Am.OnDarkDim,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                    )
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
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val allActive = selectedCategory == null
        Box(
            Modifier.clip(RoundedCornerShape(12.dp))
                .background(if (allActive) Am.Accent else Am.Button)
                .clickable { onSelectCategory(null) }
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text("All (${suiteEffects.size})", color = if (allActive) Color.Black else Am.OnDark, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        cats.forEach { (key, label, count) ->
            val active = selectedCategory == key
            Box(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (active) Am.Accent else Am.Button)
                    .clickable { onSelectCategory(key) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("$label ($count)", color = if (active) Color.Black else Am.OnDark, fontSize = 11.sp, fontWeight = FontWeight.Medium)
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
        HighlightKeys.mapNotNull { k -> catalog.definitions.firstOrNull { it.key == k } }
    }
    if (highlights.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
        Text(
            "✨ Highlights",
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = Am.OnDark,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            highlights.forEach { effect ->
                EffectTile(
                    catalog = catalog,
                    effect = effect,
                    width = 86f,
                    onClick = { pick(effect) },
                    onLongClick = { detail(effect) },
                    favourite = effect.id in favourites,
                    showSuiteBadge = true,
                )
            }
        }
    }
}

@Composable
internal fun CreativeCollectionsSection(
    definitions: List<EffectDefinition>,
    onOpenCollection: (CreativeCollection) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp)) {
        Text(
            "🎨 Creative Collections",
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = Am.OnDark,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CreativeCollections.forEach { col ->
                val count = remember(definitions, col.id) { definitions.count(col.match) }
                Column(
                    Modifier.width(148.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Am.Button)
                        .border(1.dp, col.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .clickable { onOpenCollection(col) }
                        .padding(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(col.accent))
                        Text(col.title, color = Am.OnDark, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(col.subtitle, color = Am.OnDarkDim, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(5.dp))
                    Text("$count effects", color = col.accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun SuiteBadgePill(effect: EffectDefinition, modifier: Modifier = Modifier) {
    val suite = effect.suite()
    if (suite.badge.isEmpty()) return
    Box(
        modifier.padding(3.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(
            suite.badge,
            color = Color(suite.dotColor),
            fontSize = 7.5.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
