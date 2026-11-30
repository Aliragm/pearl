package gg.pearl.mobile.domain.repository

import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game

interface GameRepository {
    suspend fun getGames(): DomainResult<List<Game>>
    suspend fun searchGames(query: String): DomainResult<List<Game>>
    suspend fun getGameById(gameId: String): DomainResult<Game>
    fun getAvailablePlatforms(): List<String>
}
