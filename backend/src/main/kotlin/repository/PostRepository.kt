package gg.pearl.repository

import gg.pearl.model.Post
import gg.pearl.model.PostUpdate
import kotlin.uuid.Uuid

interface PostRepository {
    suspend fun getPosts(
        title: String? = null,
        userId: Uuid? = null,
        gameId: Uuid? = null,
        minScore: Double? = null,
        page: Int = 1,
        size: Int = 10
    ): Pair<List<Post>, Long>

    suspend fun getPostById(id: Uuid): Post?
    suspend fun getAllByUserId(userId: Uuid, page: Int = 1, size: Int = 10): Pair<List<Post>, Long>
    suspend fun createPost(post: Post): Post?
    suspend fun updatePost(id: Uuid, update: PostUpdate): Post?
    suspend fun deletePost(id: Uuid): Boolean
}