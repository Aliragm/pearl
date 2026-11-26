package gg.pearl.mobile.data.repository

import gg.pearl.mobile.data.local.PearlLocalCache
import gg.pearl.mobile.data.remote.PearlApiClient
import gg.pearl.mobile.data.remote.dto.GameDto
import gg.pearl.mobile.data.remote.dto.resolvedDomainId
import gg.pearl.mobile.data.remote.dto.toDomain
import gg.pearl.mobile.data.remote.isValidUuid
import gg.pearl.mobile.data.remote.toAppFailure
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.repository.GameRepository

class RemoteGameRepository(
    private val api: PearlApiClient,
    private val localCache: PearlLocalCache,
) : GameRepository {

    private val recentSearchGames = mutableMapOf<String, GameDto>()

    override fun getAvailablePlatforms(): List<String> = DEFAULT_PLATFORMS

    override suspend fun getGames(): DomainResult<List<Game>> {
        return try {
            val response = api.getGames()
            localCache.saveGames(response.items)
            response.items.forEach { dto ->
                recentSearchGames[dto.resolvedDomainId()] = dto
            }
            DomainResult.Success(
                data = response.items.map { it.toDomain() },
                isStale = false,
            )
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadGames()
                if (cached != null) {
                    return DomainResult.Success(
                        data = cached.map { it.toDomain() },
                        isStale = true,
                    )
                }
            }
            DomainResult.Failure(failure)
        }
    }

    override suspend fun searchGames(query: String): DomainResult<List<Game>> {
        return try {
            val response = api.searchGames(query)
            response.items.forEach { dto ->
                val domainId = dto.resolvedDomainId()
                recentSearchGames[domainId] = dto
                localCache.saveGameDetail(domainId, dto)
            }
            DomainResult.Success(
                data = response.items.map { it.toDomain() },
                isStale = false,
            )
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadGames()
                if (cached != null) {
                    val filtered = cached.map { it.toDomain() }.filter { it.matches(query) }
                    return DomainResult.Success(
                        data = filtered,
                        isStale = true,
                    )
                }
            }
            DomainResult.Failure(failure)
        }
    }

    override suspend fun getGameById(gameId: String): DomainResult<Game> {
        if (!gameId.isValidUuid()) {
            val localDto = recentSearchGames[gameId]
                ?: localCache.loadGameDetail(gameId)
                ?: localCache.loadGames()?.find { it.resolvedDomainId() == gameId }
            return if (localDto != null) {
                DomainResult.Success(data = localDto.toDomain(), isStale = false)
            } else {
                DomainResult.Failure(AppFailure.NotFound("Jogo $gameId"))
            }
        }

        return try {
            val dto = api.getGameById(gameId)
            localCache.saveGameDetail(gameId, dto)
            recentSearchGames[gameId] = dto
            DomainResult.Success(data = dto.toDomain(), isStale = false)
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadGameDetail(gameId)
                    ?: localCache.loadGames()?.find { it.resolvedDomainId() == gameId }
                if (cached != null) {
                    return DomainResult.Success(data = cached.toDomain(), isStale = true)
                }
            }
            DomainResult.Failure(failure)
        }
    }

    private companion object {
        val DEFAULT_PLATFORMS = listOf("Playstation", "Xbox", "PC", "Nintendo")
    }
}
