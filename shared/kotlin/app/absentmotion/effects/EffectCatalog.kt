package app.absentmotion.effects

import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import app.absentmotion.R
import app.absentmotion.i18n.currentLanguage
import app.absentmotion.platform.Context
import app.absentmotion.ui.editor.matchesSearch
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

val EffectCategories: List<Pair<String, String>> = EffectCatalog.Categories.toList() + (if (app.absentmotion.platform.PlatformFeatures.ai) listOf("ai" to "AI") else emptyList())

enum class EffectSuite(val id: String, val label: String, val badge: String, val dotColor: Long) {
    All("all", "All", "", 0xFFFFFFFF),
    AlightMotion("am", "Alight Motion", "AM", 0xFF38BDF8),
    AfterEffects("ae", "After Effects", "AE", 0xFFA78BFA),
    BorisFX("bcc", "Boris FX", "Boris", 0xFFF59E0B),
    RedGiant("rg", "Red Giant", "Red Giant", 0xFFEF4444),
    NodeVideo("nv", "Node Video", "Node", 0xFF10B981),
    Blurr("blurr", "Blurr", "Blurr", 0xFFEC4899),
    CapCut("capcut", "CapCut", "CapCut", 0xFF22D3EE),
    GoldMotion("gm", "Gold Motion", "Gold", 0xFFFACC15),
    Nova("nova", "Nova", "Nova", 0xFF60A5FA),
    TojiMotion("toji", "Toji Motion", "Toji", 0xFFF97316),
    UltraMotion("ultra", "Ultra Motion", "Ultra", 0xFF818CF8),
    AI("ai", "AI", "AI", 0xFF34D399),
}

private val NovaExplicitKeys = setOf("crosspherebokeh", "dragoytracery", "vccolorvibrance", "vegasblackandwhite", "vegasbrightnesscontrast")

fun EffectDefinition.suite(): EffectSuite {
    if (isAdded) {
        val tag = "$addedCreator $addedAuthor $key $name".lowercase()
        return when {
            "toji" in tag -> EffectSuite.TojiMotion
            "ultra" in tag -> EffectSuite.UltraMotion
            else -> EffectSuite.AlightMotion
        }
    }
    return when {
        category == "ai" -> EffectSuite.AI
        key.startsWith("ae") || key.startsWith("cc") -> EffectSuite.AfterEffects
        key.startsWith("bcc") || key.startsWith("sapphire") -> EffectSuite.BorisFX
        key.startsWith("mblooks") || key.startsWith("tc") || key.startsWith("uni") -> EffectSuite.RedGiant
        key.startsWith("nv") -> EffectSuite.NodeVideo
        key.startsWith("blurr") -> EffectSuite.Blurr
        key.startsWith("capcut") -> EffectSuite.CapCut
        key.startsWith("gm") -> EffectSuite.GoldMotion
        key.startsWith("nova") || key in NovaExplicitKeys -> EffectSuite.Nova
        else -> EffectSuite.AlightMotion
    }
}

/** Lightweight effect metadata loaded at startup from index.json */
data class EffectMeta(
    val id: String,
    val key: String,
    val name: String,
    val category: String?,
    val description: String = "",
    val since: String? = null,
    val aliases: List<String> = emptyList(),
    val alsoIn: List<String> = emptyList(),
    val shortcuts: List<EffectShortcut> = emptyList(),
    val shortcut: String? = null,
    val customThumbnail: String? = null,
    val addedPicture: String? = null,
    val addedHero: String? = null,
    internal val addedAuthor: String = "",
    internal val addedCreator: String = "",
    internal val addedVersion: Long = 1L,
    internal val addedPack: String? = null,
    internal val addedModified: Long = 0L,
    internal val addedMoves: Boolean = false,
    val repeat: String? = null,
    val condition: Pair<String, Float>? = null,
    val native: Boolean = false,
    val isAdded: Boolean = false,
    val status: String = "ok",
) {
    val available: Boolean get() = status.substringBefore('\n') == "ok"
    val thumbnail: String get() = when {
        isAdded -> addedPicture ?: "added/$key.webp"
        shortcut != null -> "thumb/$shortcut.webp"
        customThumbnail != null -> if (customThumbnail.startsWith("thumb/")) customThumbnail else "thumb/$customThumbnail"
        else -> "thumb/$key.webp"
    }
    val hero: String get() = if (isAdded) addedHero ?: thumbnail else "thumb/${shortcut ?: key}.hero.avif"

    fun shortcutTiles(): List<EffectMeta> = shortcuts.map { s ->
        copy(name = s.name, description = s.description, since = s.since ?: since, shortcut = s.key, shortcuts = emptyList(), alsoIn = s.also, aliases = emptyList())
    }

    fun toDefinition(full: EffectDefinition): EffectDefinition = full.copy(
        id = id, key = key, name = name, category = category, description = description,
        since = since, aliases = aliases, shortcuts = shortcuts, shortcut = shortcut,
        alsoIn = alsoIn, customThumbnail = customThumbnail, addedPicture = addedPicture,
        addedHero = addedHero, addedAuthor = addedAuthor, addedCreator = addedCreator,
        addedVersion = addedVersion, addedPack = addedPack, addedModified = addedModified,
        addedMoves = addedMoves, repeat = repeat, condition = condition, native = native,
        status = status,
    )
}

data class EffectCatalog(
    internal val meta: List<EffectMeta> = emptyList(),
    internal val baseDefinitions: List<EffectDefinition> = emptyList(),
    val message: String? = null,
    private val open: ((String) -> InputStream)? = null,
    val newest: Set<String> = emptySet(),
    val categoryNames: Map<String, String> = emptyMap(),
    private val addedPictures: Map<String, java.io.File> = emptyMap(),
    private val shownAddedEffects: Set<String> = emptySet(),
    internal val shownAddedCreators: Set<String> = emptySet(),
    private val loadedCache: ConcurrentHashMap<String, EffectDefinition> = ConcurrentHashMap(),
) {
    /** Returns the fully-loaded EffectDefinition, loading it on-demand if necessary. */
    fun find(id: String): EffectDefinition? {
        return loadedCache.getOrPut(id) {
            meta.firstOrNull { it.id == id }?.let { m ->
                loadDefinition(m) ?: EffectDefinition(
                    id = "absent.$m.key",
                    key = m.key,
                    name = m.name,
                    category = m.category,
                    description = m.description,
                    params = emptyList(),
                    sksl = null,
                    native = m.native,
                    since = m.since,
                    status = "shader error: not found",
                )
            } ?: baseDefinitions.firstOrNull { it.id == id }
        }
    }

    /** Updates the status of an effect in the cache (for loadInto/AddedEffects compatibility). */
    internal fun updateStatus(id: String, status: String): EffectCatalog {
        val newCache = loadedCache.toMutableMap()
        newCache[id]?.let { newCache[id] = it.copy(status = status) }
        return copy(loadedCache = ConcurrentHashMap(newCache))
    }

    private fun loadDefinition(meta: EffectMeta): EffectDefinition? {
        if (meta.isAdded) return meta.toDefinition(EffectDefinition(
            id = meta.id, key = meta.key, name = meta.name, category = meta.category,
            description = meta.description, params = emptyList(), sksl = null, native = meta.native,
            since = meta.since, aliases = meta.aliases, shortcuts = meta.shortcuts,
            shortcut = meta.shortcut, alsoIn = meta.alsoIn, customThumbnail = meta.customThumbnail,
            repeat = meta.repeat, condition = meta.condition,
        ))
        val key = meta.key
        return open?.let { openStream ->
            runCatching {
                val jsonText = openStream("$key.json").bufferedReader().use { it.readText() }
                EffectDefinition.parse(JSONObject(jsonText), openStream)
            }.getOrNull()
        }
    }

    /** Returns all fully-loaded definitions (loads them if needed). */
    val allDefinitions: List<EffectDefinition> get() = meta.map { find(it.id)!! } + baseDefinitions

    /** Public accessor for backwards compatibility with EngineThread, AddedEffects, etc. */
    val definitions: List<EffectDefinition> get() = allDefinitions

    fun isNew(effect: EffectDefinition): Boolean = effect.since in newest

    private val tiles: List<EffectMeta> get() = meta + meta.flatMap { it.shortcutTiles() }

    fun listed(category: String? = null): List<EffectDefinition> = tiles.filter {
        when {
            category == null -> true
            category == AddedEffectCategory -> it.isAdded
            it.isAdded -> category == it.category && isShownInCategory(it)
            else -> it.category == category || category in it.alsoIn || (category == "new" && isNew(find(it.id)!!))
        }
    }.map { find(it.id)!! }

    internal fun isShownInCategory(effect: EffectMeta) = effect.category != null && effect.id in shownAddedEffects

    internal fun isShownInCategory(effect: EffectDefinition) = effect.category != null && effect.id in shownAddedEffects

    internal fun placeAddedEffect(store: AddedEffectStore, id: String, show: Boolean): EffectCatalog {
        if (show && find(id)?.let { it.isAdded && it.category in Categories } != true) return this
        return savePlacement(store, if (show) shownAddedEffects + id else shownAddedEffects - id, shownAddedCreators)
    }

    internal fun placeAddedCreator(store: AddedEffectStore, slug: String, show: Boolean): EffectCatalog {
        if (show && allDefinitions.none { it.isAdded && it.addedCreator == slug }) return this
        return savePlacement(store, shownAddedEffects, if (show) shownAddedCreators + slug else shownAddedCreators - slug)
    }

    internal fun clearAddedPlacement(store: AddedEffectStore, effect: EffectDefinition): EffectCatalog {
        val creators = if (allDefinitions.any { it.isAdded && it.addedCreator == effect.addedCreator }) {
            shownAddedCreators
        } else shownAddedCreators - effect.addedCreator
        return savePlacement(store, shownAddedEffects - effect.id, creators)
    }

    private fun savePlacement(store: AddedEffectStore, effects: Set<String>, creators: Set<String>): EffectCatalog {
        if (effects == shownAddedEffects && creators == shownAddedCreators) return this
        store.savePlacement(effects, creators)
        return copy(shownAddedEffects = effects, shownAddedCreators = creators)
    }

    fun search(query: String): List<EffectDefinition> {
        val (named, rest) = tiles.partition { e -> matchesSearch(query, e.name) || e.aliases.any { matchesSearch(query, it) } }
        val byName = named.map { e -> Triple(e, (e.aliases + e.name).minOf { searchRank(query, it) }, e.name.lowercase()) }
            .sortedWith(compareBy({ it.second }, { it.third })).map { it.first }
        return (byName + rest.filter { matchesSearch(query, it.name, it.description, *it.aliases.toTypedArray()) }.sortedBy { it.name.lowercase() })
            .map { find(it.id)!! }
    }

    val categories: List<Pair<String, String>> get() =
        (EffectCategories.take(Categories.size) + (if (allDefinitions.any(::isNew)) listOf("new" to "New") else emptyList()) + EffectCategories.drop(Categories.size))
            .map { (k, v) -> k to (categoryNames[k] ?: v) }

    internal fun withAdded(store: AddedEffectStore): EffectCatalog {
        val pictures = mutableMapOf<String, java.io.File>()
        val added = store.definitions().map { effect ->
            fun path(file: java.io.File, extension: String) = file.takeIf { it.isFile }?.let {
                "added/${effect.key}/${java.util.UUID.randomUUID()}.$extension".also { path -> pictures[path] = it }
            }
            val meta = EffectMeta(
                id = effect.id, key = effect.key, name = effect.name, category = effect.category,
                description = effect.description, since = effect.since, aliases = effect.aliases,
                shortcuts = effect.shortcuts, shortcut = effect.shortcut, alsoIn = effect.alsoIn,
                customThumbnail = effect.customThumbnail, addedPicture = effect.addedPicture,
                addedHero = effect.addedHero, addedAuthor = effect.addedAuthor,
                addedCreator = effect.addedCreator, addedVersion = effect.addedVersion,
                addedPack = effect.addedPack, addedModified = effect.addedModified,
                addedMoves = effect.addedMoves, repeat = effect.repeat, condition = effect.condition,
                native = effect.native, isAdded = true, status = effect.status,
            )
            loadedCache[effect.id] = effect
            meta
        }
        return copy(meta = meta.filterNot { it.isAdded } + added, addedPictures = pictures,
            shownAddedEffects = store.shownEffects, shownAddedCreators = store.shownCreators)
    }

    fun bytes(path: String?): ByteArray? = path?.let { p -> runCatching { (addedPictures[p]?.inputStream() ?: open?.invoke(p))?.use { it.readBytes() } }.getOrNull() }

    fun hasThumbnail(path: String?): Boolean = (bytes(path)?.size ?: 0) > 0

    fun drawable(path: String?): Drawable? = bytes(path)?.let { bytes ->
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeDrawable(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)))
            else android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { android.graphics.drawable.BitmapDrawable(null, it) }
        }.getOrNull()
    }

    fun loadInto(load: (String) -> String): EffectCatalog {
        val status = allDefinitions.associate { it.id to load(it.runtimeXml()) }
        var result = copy(baseDefinitions = allDefinitions.map { it.copy(status = status.getValue(it.id)) })
        for ((id, s) in status) {
            result = result.updateStatus(id, s)
        }
        return result
    }

    fun withRuntimeStatusFrom(previous: EffectCatalog): EffectCatalog {
        if (message != null && previous.allDefinitions.isNotEmpty()) return previous
        val status = previous.allDefinitions.associate { it.id to it.status }
        val newMeta = meta.map { m -> m.copy(status = status[m.id] ?: m.status) }
        val newDefs = definitions.map { it.copy(status = status[it.id] ?: it.status) }
        var result = copy(meta = newMeta, baseDefinitions = newDefs, addedPictures = previous.addedPictures,
            shownAddedEffects = previous.shownAddedEffects, shownAddedCreators = previous.shownAddedCreators)
        for ((id, s) in status) {
            result = result.updateStatus(id, s)
        }
        return result
    }

    companion object {
        val Categories = linkedMapOf("color" to "Color & Light", "drawing" to "Drawing & Edge", "blur" to "Blur", "distort" to "Distortion/Warp",
            "procedural" to "Procedural", "3d" to "3D", "move" to "Move/Transform", "repeat" to "Repeat", "key" to "Matte/Mask/Key",
            "opacity" to "Opacity/Visibility", "text" to "Text", "other" to "Other")

        fun read(context: Context): EffectCatalog {
            val tag = currentLanguage(context).tag
            app.absentmotion.i18n.LanguagePacks.prepare(context, tag)
            return parse(tag) { app.absentmotion.i18n.LanguagePacks.open(context, tag, "effects/$it") }
                .let { if (it.message != null) it.copy(message = context.getString(R.string.effects_not_loaded)) else it }
                .withAdded(AddedEffectStore(context))
        }

        fun parse(language: String = "en", open: (String) -> InputStream): EffectCatalog = runCatching {
            fun text(path: String) = open(path).bufferedReader().use { it.readText() }
            val keys = JSONArray(text("index.json"))
            val meta = List(keys.length()) { keys.getString(it) }.mapNotNull { key ->
                runCatching {
                    val json = JSONObject(text("$key.json"))
                    EffectMeta(
                        id = "absent.$key",
                        key = key,
                        name = json.optString("name", key),
                        category = json.getString("category").takeIf { it in Categories },
                        description = json.optString("description"),
                        since = json.optString("since").takeIf { it.isNotBlank() },
                        aliases = (json.optJSONArray("aliases") ?: JSONArray()).let { a -> List(a.length()) { a.optString(it) }.filter { it.isNotBlank() } },
                        alsoIn = (json.optJSONArray("also") ?: JSONArray()).let { a -> List(a.length()) { a.getString(it) }.onEach { require(it in Categories) { "$key: unknown also category $it" } } },
                        shortcuts = (json.optJSONArray("shortcuts") ?: JSONArray()).let { a -> List(a.length()) { i ->
                            val s = a.getJSONObject(i)
                            val also = s.optJSONArray("also") ?: JSONArray()
                            EffectShortcut(s.getString("key"), s.getString("name"), s.optString("description"), s.optString("since").takeIf { it.isNotBlank() },
                                List(also.length()) { also.getString(it) }.onEach { require(it in Categories) { "$key shortcut: unknown category $it" } })
                        } },
                        customThumbnail = json.optString("thumb").ifBlank { json.optString("icon") }.ifBlank { json.optString("thumbnail") }.takeIf { it.isNotBlank() },
                        repeat = json.optString("repeat").takeIf { it.isNotBlank() },
                        condition = json.optJSONObject("when")?.let { o ->
                            o.keys().asSequence().firstOrNull()?.let { k -> k to o.getDouble("above").toFloat() }
                        },
                        native = json.optBoolean("native"),
                    )
                }.getOrNull()
            }
            val releases = runCatching { JSONArray(text("releases.json")).let { a -> List(a.length()) { a.getString(it) } } }.getOrDefault(emptyList())
            val catalog = EffectCatalog(meta, open = open, newest = (meta.mapNotNull { it.since } + meta.flatMap { it.shortcuts }.mapNotNull { it.since }).let { since -> newestLine(releases + since, since) })
            if (language == "en") catalog else runCatching { catalog.translated(JSONObject(text("i18n/$language.json"))) }.getOrDefault(catalog)
        }.getOrElse { EffectCatalog(message = "The effects could not be loaded") }
    }
}

fun EffectCatalog.translated(json: JSONObject): EffectCatalog {
    val effects = json.optJSONObject("effects") ?: JSONObject()
    val names = json.optJSONObject("categories")
    val translatedMeta = meta.map { m ->
        effects.optJSONObject(m.key)?.let { eff ->
            m.copy(
                name = eff.optString("name").ifBlank { m.name },
                description = eff.optString("description").ifBlank { m.description },
                aliases = (eff.optJSONArray("aliases")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty() + m.aliases + m.name).filter { it.isNotBlank() }.distinct(),
                shortcuts = m.shortcuts.map { s ->
                    eff.optJSONObject("shortcuts")?.optJSONObject(s.key)?.let { t ->
                        s.copy(name = t.optString("name").ifBlank { s.name }, description = t.optString("description").ifBlank { s.description })
                    } ?: s
                },
            )
        } ?: m
    }
    val translatedDefs = baseDefinitions.map { d -> effects.optJSONObject(d.key)?.let(d::translated) ?: d }
    return copy(
        categoryNames = names?.keys()?.asSequence()?.associateWith { names.getString(it) }.orEmpty(),
        meta = translatedMeta,
        baseDefinitions = translatedDefs,
    )
}

private fun EffectDefinition.translated(json: JSONObject): EffectDefinition {
    val params = json.optJSONObject("params") ?: JSONObject()
    val presetNames = json.optJSONObject("presets") ?: JSONObject()
    return copy(
        name = json.optString("name").ifBlank { name },
        description = json.optString("description").ifBlank { description },
        aliases = (json.optJSONArray("aliases")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty() + aliases + name).filter { it.isNotBlank() }.distinct(),
        params = this.params.map { p ->
            val t = params.optJSONObject(p.id) ?: return@map p
            val options = t.optJSONArray("options")?.let { a -> List(a.length()) { a.optString(it) } }
            p.copy(
                label = t.optString("label").ifBlank { p.label },
                options = if (options != null && options.size == p.options.size && options.none { it.isBlank() }) options else p.options,
            )
        },
        presets = presets.map { it.copy(name = presetNames.optString(it.slug).ifBlank { it.name }) },
        shortcuts = shortcuts.map { s ->
            json.optJSONObject("shortcuts")?.optJSONObject(s.key)?.let { t ->
                s.copy(name = t.optString("name").ifBlank { s.name }, description = t.optString("description").ifBlank { s.description })
            } ?: s
        },
    )
}

internal fun searchRank(query: String, name: String): Int {
    val q = query.trim().lowercase()
    val n = name.trim().lowercase()
    return when {
        q.isEmpty() -> 3
        n == q -> 0
        n.startsWith(q) -> 1
        n.split(' ', '-', '/', '(').any { it.startsWith(q) } -> 2
        else -> 3
    }
}

internal fun newestLine(versions: List<String>, within: List<String> = versions): Set<String> {
    fun line(version: String) = version.split('.').let { (it.getOrNull(0)?.toIntOrNull() ?: -1) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }
    val top = within.map(::line).maxWithOrNull(compareBy({ it.first }, { it.second })) ?: return emptySet()
    return versions.filterTo(HashSet()) { line(it) == top }
}
