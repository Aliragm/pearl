package gg.pearl.mobile.domain.model

data class Game(
    val id: String,
    val externalId: Int? = null,
    val name: String,
    val developer: String,
    val platforms: List<String> = emptyList(),
    val meanScore: Double = 0.0,
    val synopsis: String = "",
    val coverUrl: String = "",
) {
    val primaryPlatform: String
        get() = platforms.firstOrNull().orEmpty()

    fun matches(query: String): Boolean {
        if (query.isBlank()) return true
        return name.contains(query, ignoreCase = true) ||
            developer.contains(query, ignoreCase = true) ||
            platforms.any { it.contains(query, ignoreCase = true) }
    }

    fun supportsPlatform(platform: String): Boolean =
        platforms.any { it.equals(platform, ignoreCase = true) }
}
