package gg.pearl.mobile.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import gg.pearl.mobile.data.remote.dto.CachedReviewDto
import gg.pearl.mobile.data.remote.dto.GameDto
import gg.pearl.mobile.data.remote.dto.UserDto
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface PearlLocalCache {
    suspend fun saveGames(games: List<GameDto>)
    suspend fun loadGames(): List<GameDto>?

    suspend fun saveGameDetail(gameId: String, game: GameDto)
    suspend fun loadGameDetail(gameId: String): GameDto?

    suspend fun saveRecentReviews(reviews: List<CachedReviewDto>)
    suspend fun loadRecentReviews(): List<CachedReviewDto>?

    suspend fun saveGameReviews(gameId: String, reviews: List<CachedReviewDto>)
    suspend fun loadGameReviews(gameId: String): List<CachedReviewDto>?

    suspend fun saveUserProfile(userId: String, user: UserDto)
    suspend fun loadUserProfile(userId: String): UserDto?

    suspend fun saveUserReviews(userId: String, reviews: List<CachedReviewDto>)
    suspend fun loadUserReviews(userId: String): List<CachedReviewDto>?

    suspend fun saveCurrentUserId(userId: String)
    suspend fun loadCurrentUserId(): String?
}

class DataStorePearlLocalCache(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) : PearlLocalCache {

    override suspend fun saveGames(games: List<GameDto>) {
        saveString(KEY_GAMES_LIST, json.encodeToString(games))
    }

    override suspend fun loadGames(): List<GameDto>? =
        readJson<List<GameDto>>(KEY_GAMES_LIST)

    override suspend fun saveGameDetail(gameId: String, game: GameDto) {
        saveString(gameDetailKey(gameId), json.encodeToString(game))
    }

    override suspend fun loadGameDetail(gameId: String): GameDto? =
        readJson<GameDto>(gameDetailKey(gameId))

    override suspend fun saveRecentReviews(reviews: List<CachedReviewDto>) {
        saveString(KEY_RECENT_REVIEWS, json.encodeToString(reviews))
    }

    override suspend fun loadRecentReviews(): List<CachedReviewDto>? =
        readJson<List<CachedReviewDto>>(KEY_RECENT_REVIEWS)

    override suspend fun saveGameReviews(gameId: String, reviews: List<CachedReviewDto>) {
        saveString(gameReviewsKey(gameId), json.encodeToString(reviews))
    }

    override suspend fun loadGameReviews(gameId: String): List<CachedReviewDto>? =
        readJson<List<CachedReviewDto>>(gameReviewsKey(gameId))

    override suspend fun saveUserProfile(userId: String, user: UserDto) {
        saveString(userProfileKey(userId), json.encodeToString(user))
    }

    override suspend fun loadUserProfile(userId: String): UserDto? =
        readJson<UserDto>(userProfileKey(userId))

    override suspend fun saveUserReviews(userId: String, reviews: List<CachedReviewDto>) {
        saveString(userReviewsKey(userId), json.encodeToString(reviews))
    }

    override suspend fun loadUserReviews(userId: String): List<CachedReviewDto>? =
        readJson<List<CachedReviewDto>>(userReviewsKey(userId))

    override suspend fun saveCurrentUserId(userId: String) {
        saveString(KEY_CURRENT_USER_ID, userId)
    }

    override suspend fun loadCurrentUserId(): String? =
        dataStore.data.first()[KEY_CURRENT_USER_ID]

    private suspend fun saveString(key: Preferences.Key<String>, value: String) {
        dataStore.edit { prefs ->
            prefs[key] = value
        }
    }

    private suspend inline fun <reified T> readJson(key: Preferences.Key<String>): T? {
        val raw = dataStore.data.first()[key] ?: return null
        return runCatching { json.decodeFromString<T>(raw) }.getOrNull()
    }

    private companion object {
        val KEY_GAMES_LIST = stringPreferencesKey("games_list")
        val KEY_RECENT_REVIEWS = stringPreferencesKey("reviews_recent")
        val KEY_CURRENT_USER_ID = stringPreferencesKey("current_user_id")

        fun gameDetailKey(gameId: String) = stringPreferencesKey("game_detail_$gameId")
        fun gameReviewsKey(gameId: String) = stringPreferencesKey("reviews_game_$gameId")
        fun userProfileKey(userId: String) = stringPreferencesKey("user_profile_$userId")
        fun userReviewsKey(userId: String) = stringPreferencesKey("reviews_user_$userId")
    }
}
