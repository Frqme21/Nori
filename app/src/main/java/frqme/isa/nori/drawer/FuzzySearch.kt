package frqme.isa.nori.drawer

import java.util.Locale

/**
 * Lightweight subsequence matcher. Returns null when the query is not a
 * subsequence, otherwise a score where prefix hits and consecutive runs win.
 */
object FuzzySearch {
    fun score(query: String, target: String): Int? {
        if (query.isBlank()) return 0
        val q = query.trim().lowercase(Locale.getDefault())
        val t = target.lowercase(Locale.getDefault())

        var queryIndex = 0
        var score = 0
        var streak = 0

        for (targetIndex in t.indices) {
            if (queryIndex < q.length && t[targetIndex] == q[queryIndex]) {
                streak += 1
                score += 10 + streak * 3
                if (targetIndex == 0) score += 15
                queryIndex += 1
            } else {
                streak = 0
            }
        }

        return if (queryIndex == q.length) score else null
    }

    fun rank(apps: List<AppInfo>, query: String): List<AppInfo> {
        if (query.isBlank()) return apps
        return apps.mapNotNull { app ->
            val labelScore = score(query, app.label)
            val packageScore = score(query, app.packageName)
            val best = listOfNotNull(labelScore, packageScore).maxOrNull()
            best?.let { app to it }
        }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
