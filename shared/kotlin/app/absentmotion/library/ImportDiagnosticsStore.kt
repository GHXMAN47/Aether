package app.absentmotion.library

/**
 * Holds missing/unported .nova effect diagnostics recorded during project import
 * so both the Import dialog and the Editor's Effects Browser can read them.
 */
object ImportDiagnosticsStore {
    data class MissingEffectEntry(
        val rawId: String,
        val shortId: String,
        val readableName: String,
        val layerNames: List<String>,
    )

    private val byProjectId = linkedMapOf<String, List<MissingEffectEntry>>()
    @Volatile
    private var lastMissing: List<MissingEffectEntry> = emptyList()

    fun record(projectId: String, entries: List<MissingEffectEntry>) {
        synchronized(byProjectId) {
            if (entries.isEmpty()) {
                byProjectId.remove(projectId)
            } else {
                byProjectId[projectId] = entries
            }
            lastMissing = entries
        }
    }

    fun get(projectId: String? = null): List<MissingEffectEntry> = synchronized(byProjectId) {
        if (!projectId.isNullOrBlank()) {
            byProjectId[projectId] ?: lastMissing
        } else {
            lastMissing
        }
    }

    fun formatReport(projectId: String? = null): String {
        val entries = get(projectId)
        if (entries.isEmpty()) return ""
        return buildString {
            appendLine("Missing .nova Effects (${entries.size}):")
            for (e in entries) {
                val count = e.layerNames.size
                val preview = e.layerNames.take(3).joinToString(", ") + if (count > 3) ", ..." else ""
                appendLine("• ${e.readableName} [${e.shortId}] — $count layer${if (count == 1) "" else "s"} ($preview)")
            }
        }.trim()
    }
}
