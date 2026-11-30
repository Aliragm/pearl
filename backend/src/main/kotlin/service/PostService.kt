package gg.pearl.service

import gg.pearl.exceptions.ValidationException
import gg.pearl.model.CreatePostCommand
import gg.pearl.model.PageResult
import gg.pearl.model.Post
import gg.pearl.model.PostUpdate
import gg.pearl.repository.GameRepository
import gg.pearl.repository.PostRepository
import kotlin.uuid.Uuid

class PostService(
    private val postRepository: PostRepository,
    private val gameRepository: GameRepository
) {

    suspend fun getPosts(
        title: String? = null,
        userId: Uuid? = null,
        gameId: Uuid? = null,
        minScore: Double? = null,
        page: Int = 1,
        size: Int = 10
    ): PageResult<Post> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (posts, total) = postRepository.getPosts(title, userId, gameId, minScore, safePage, safeSize)
        return PageResult(
            items = posts,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun getPostById(id: Uuid): Post? {
        return postRepository.getPostById(id)
    }

    suspend fun getPostsByUserId(userId: Uuid, page: Int = 1, size: Int = 10): PageResult<Post> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (posts, total) = postRepository.getAllByUserId(userId, safePage, safeSize)
        return PageResult(
            items = posts,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun createPost(command: CreatePostCommand): Post? {
        val resolvedGameId = when {
            command.gameId != null -> command.gameId
            command.externalGame != null -> {
                val gameToPersist = command.externalGame.copy(
                    platform = command.externalGame.platform.distinct()
                )
                gameRepository.findOrCreateByExternalId(gameToPersist).id
            }
            else -> throw ValidationException("Either gameId or game metadata must be provided.")
        }

        val newPost = Post(
            userId = command.userId,
            gameId = resolvedGameId,
            title = command.title,
            content = command.content,
            score = command.score
        )
        return postRepository.createPost(newPost)
    }

    suspend fun updatePost(id: Uuid, update: PostUpdate): Post? {
        return postRepository.updatePost(id, update)
    }

    suspend fun deletePost(id: Uuid): Boolean {
        return postRepository.deletePost(id)
    }
}
