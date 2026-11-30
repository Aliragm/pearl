package gg.pearl.mobile.data.repository

import gg.pearl.mobile.data.local.PearlLocalCache
import gg.pearl.mobile.data.remote.PearlApiClient
import gg.pearl.mobile.data.remote.dto.CreatePostRequestDto
import gg.pearl.mobile.data.remote.dto.CreateUserRequestDto
import gg.pearl.mobile.data.remote.dto.PostDto
import gg.pearl.mobile.data.remote.dto.resolvedDomainId
import gg.pearl.mobile.data.remote.dto.toBackendGameDto
import gg.pearl.mobile.data.remote.dto.toCachedDto
import gg.pearl.mobile.data.remote.dto.toDomain
import gg.pearl.mobile.data.remote.isValidUuid
import gg.pearl.mobile.data.remote.toAppFailure
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.CreateReviewInput
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.repository.ReviewRepository
import kotlin.math.roundToInt

class RemoteReviewRepository(
    private val api: PearlApiClient,
    private val localCache: PearlLocalCache,
) : ReviewRepository {

    override suspend fun getRecentReviews(): DomainResult<List<Review>> {
        return try {
            val response = api.getPosts()
            val reviews = enrichPosts(response.items)
            localCache.saveRecentReviews(reviews.map { it.toCachedDto() })
            DomainResult.Success(data = reviews, isStale = false)
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadRecentReviews()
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

    override suspend fun getReviewsByGame(gameId: String): DomainResult<List<Review>> {
        if (!gameId.isValidUuid()) {
            return DomainResult.Success(data = emptyList(), isStale = false)
        }

        return try {
            val response = api.getPosts(gameId = gameId)
            val reviews = enrichPosts(response.items)
            localCache.saveGameReviews(gameId, reviews.map { it.toCachedDto() })
            DomainResult.Success(data = reviews, isStale = false)
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadGameReviews(gameId)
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

    override suspend fun getReviewsByUser(userId: String): DomainResult<List<Review>> {
        val resolvedUserId = if (userId.isValidUuid()) {
            userId
        } else {
            localCache.loadCurrentUserId()?.takeIf { it.isValidUuid() }
        }

        if (resolvedUserId == null) {
            val cached = localCache.loadUserReviews(userId)
            return if (cached != null) {
                DomainResult.Success(data = cached.map { it.toDomain() }, isStale = true)
            } else {
                DomainResult.Success(data = emptyList(), isStale = false)
            }
        }

        return try {
            val response = api.getPostsByUser(resolvedUserId)
            val reviews = enrichPosts(response.items)
            val cachedDtos = reviews.map { it.toCachedDto() }
            localCache.saveUserReviews(userId, cachedDtos)
            localCache.saveUserReviews(resolvedUserId, cachedDtos)
            DomainResult.Success(data = reviews, isStale = false)
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadUserReviews(userId)
                    ?: localCache.loadUserReviews(resolvedUserId)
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

    override suspend fun createReview(input: CreateReviewInput): DomainResult<Review> {
        return try {
            val resolvedUserId = resolveUserUuid(input)
            val useExistingGameId = input.gameId.isValidUuid()
            val request = CreatePostRequestDto(
                userId = resolvedUserId,
                gameId = if (useExistingGameId) input.gameId else null,
                game = if (useExistingGameId) null else input.game?.toBackendGameDto(),
                title = input.title,
                content = input.content,
                score = input.stars.toDouble().coerceIn(0.0, 5.0),
            )
            val createdPost = api.createPost(request)
            val resolvedGameId = createdPost.gameId ?: input.gameId
            val createdReview = Review(
                id = createdPost.id ?: "post-${createdPost.title.hashCode()}",
                gameId = resolvedGameId,
                gameName = input.game?.name ?: "Jogo",
                userId = resolvedUserId,
                userName = input.userName,
                title = createdPost.title,
                content = createdPost.content,
                stars = createdPost.score.roundToInt().coerceIn(1, 5),
                date = "Agora mesmo",
                hasSpoilers = input.hasSpoilers,
                gameCoverUrl = input.game?.coverUrl.orEmpty(),
            )

            val createdDto = createdReview.toCachedDto()
            val currentRecent = localCache.loadRecentReviews().orEmpty()
            localCache.saveRecentReviews(listOf(createdDto) + currentRecent)
            val currentGameReviews = localCache.loadGameReviews(resolvedGameId).orEmpty()
            localCache.saveGameReviews(resolvedGameId, listOf(createdDto) + currentGameReviews)

            DomainResult.Success(data = createdReview, isStale = false)
        } catch (t: Throwable) {
            DomainResult.Failure(t.toAppFailure())
        }
    }

    private suspend fun resolveUserUuid(input: CreateReviewInput): String {
        if (input.userId.isValidUuid()) return input.userId

        localCache.loadCurrentUserId()?.takeIf { it.isValidUuid() }?.let { return it }

        val byEmail = api.getUsers(email = input.email, page = 1, size = 1).items.firstOrNull()
        if (byEmail?.id != null && byEmail.id.isValidUuid()) {
            localCache.saveCurrentUserId(byEmail.id)
            localCache.saveUserProfile(byEmail.id, byEmail)
            return byEmail.id
        }

        val firstUser = api.getUsers(page = 1, size = 1).items.firstOrNull()
        if (firstUser?.id != null && firstUser.id.isValidUuid()) {
            localCache.saveCurrentUserId(firstUser.id)
            localCache.saveUserProfile(firstUser.id, firstUser)
            return firstUser.id
        }

        val createdUser = api.createUser(
            CreateUserRequestDto(
                name = input.userName,
                email = input.email,
                password = "pearl-mobile-user",
            )
        )
        val createdId = requireNotNull(createdUser.id?.takeIf { it.isValidUuid() }) {
            "Backend returned user without valid UUID"
        }
        localCache.saveCurrentUserId(createdId)
        localCache.saveUserProfile(createdId, createdUser)
        return createdId
    }

    private suspend fun enrichPosts(posts: List<PostDto>): List<Review> {
        val cachedGamesById = localCache.loadGames()
            .orEmpty()
            .associateBy { it.resolvedDomainId() }

        val userNamesById = mutableMapOf<String, String>()
        for (post in posts) {
            val uid = post.userId
            if (uid.isNotBlank() && uid !in userNamesById) {
                val cachedUser = localCache.loadUserProfile(uid)
                if (cachedUser != null && cachedUser.name.isNotBlank()) {
                    userNamesById[uid] = cachedUser.name
                }
            }
        }

        val gameNamesById = mutableMapOf<String, String>()
        val gameCoversById = mutableMapOf<String, String>()
        cachedGamesById.forEach { (id, dto) ->
            gameNamesById[id] = dto.name
            gameCoversById[id] = dto.cover
        }

        for (post in posts) {
            val gid = post.gameId ?: continue
            if (gid !in gameNamesById) {
                localCache.loadGameDetail(gid)?.let { detail ->
                    gameNamesById[gid] = detail.name
                    gameCoversById[gid] = detail.cover
                }
            }
        }

        return posts.map { post ->
            post.toDomain(
                gameNameResolver = { gid -> gameNamesById[gid] ?: "Jogo" },
                userNameResolver = { uid -> userNamesById[uid] ?: "Jogador #${uid.take(6)}" },
                coverResolver = { gid -> gameCoversById[gid].orEmpty() },
            )
        }
    }
}
