package gg.pearl.service

import gg.pearl.model.Game
import gg.pearl.model.GameSearchEntry
import gg.pearl.model.GameUpdate
import gg.pearl.model.PageResult
import gg.pearl.model.enums.Platform
import gg.pearl.model.port.CatalogSearchResult
import gg.pearl.model.port.GameCatalogPort
import gg.pearl.repository.GameRepository
import kotlin.uuid.Uuid

data class GameSearchResult(
    val page: PageResult<GameSearchEntry>,
    val fromFallback: Boolean
)

class GameService(
    private val gameRepository: GameRepository,
    private val catalogPort: GameCatalogPort? = null
) {

    suspend fun getGames(
        name: String? = null,
        developer: String? = null,
        platform: Platform? = null,
        minScore: Double? = null,
        page: Int = 1,
        size: Int = 10
    ): PageResult<Game> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (games, total) = gameRepository.getGames(name, developer, platform, minScore, safePage, safeSize)
        return PageResult(
            items = games,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun searchGames(
        query: String,
        page: Int = 1,
        size: Int = 10
    ): GameSearchResult {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)

        val catalogResult = catalogPort?.searchGames(query)
            ?: CatalogSearchResult.Unavailable("NO_PORT")

        return when (catalogResult) {
            is CatalogSearchResult.Success -> {
                val enriched = catalogResult.games.map { externalGame ->
                    val persisted = externalGame.externalId?.let { extId ->
                        gameRepository.getGameByExternalId(extId)
                    }
                    if (persisted != null) {
                        GameSearchEntry(game = persisted, isPersisted = true)
                    } else {
                        GameSearchEntry(game = externalGame, isPersisted = false)
                    }
                }
                val total = enriched.size.toLong()
                val offset = (safePage - 1) * safeSize
                val paged = enriched.drop(offset).take(safeSize)
                GameSearchResult(
                    page = PageResult(
                        items = paged,
                        page = safePage,
                        size = safeSize,
                        total = total
                    ),
                    fromFallback = false
                )
            }
            is CatalogSearchResult.Unavailable -> {
                val localPage = getGames(name = query, page = safePage, size = safeSize)
                GameSearchResult(
                    page = PageResult(
                        items = localPage.items.map { GameSearchEntry(game = it, isPersisted = true) },
                        page = localPage.page,
                        size = localPage.size,
                        total = localPage.total,
                        totalPages = localPage.totalPages
                    ),
                    fromFallback = true
                )
            }
        }
    }

    suspend fun getGameById(id: Uuid): Game? {
        return gameRepository.getGameById(id)
    }

    suspend fun createGame(game: Game): Game? {
        return gameRepository.createGame(game)
    }

    suspend fun updateGame(id: Uuid, update: GameUpdate): Game? {
        return gameRepository.updateGame(id, update)
    }

    suspend fun deleteGame(id: Uuid): Boolean {
        return gameRepository.deleteGame(id)
    }
}
