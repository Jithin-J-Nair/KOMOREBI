package jp.komorebi.app

/**
 * Deterministic in-memory destination filtering shared by Explore and its unit tests.
 * Search is intentionally limited to verified fields already present on a Place record.
 */
internal object DestinationSearch {
    fun filter(places: List<Place>, query: String, category: String = "All"): List<Place> {
        val normalizedQuery = query.trim()
        return places.filter { place ->
            val matchesQuery = normalizedQuery.isEmpty() || listOf(
                place.name,
                place.japanese,
                place.region,
                place.category,
                place.description
            ).any { it.contains(normalizedQuery, ignoreCase = true) }
            val matchesCategory = category.equals("All", ignoreCase = true) ||
                place.category.equals(category.trim(), ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }
}
