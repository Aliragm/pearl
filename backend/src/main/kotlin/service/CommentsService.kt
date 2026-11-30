package gg.pearl.service

import gg.pearl.model.CommentUpdate
import gg.pearl.model.Comments
import gg.pearl.model.PageResult
import gg.pearl.repository.CommentsRepository
import kotlin.uuid.Uuid

class CommentsService(
    private val commentsRepository: CommentsRepository
) {

    suspend fun getPostComments(
        postId: Uuid,
        userId: Uuid? = null,
        content: String? = null,
        page: Int = 1,
        size: Int = 10
    ): PageResult<Comments> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (comments, total) = commentsRepository.getPostComments(postId, userId, content, safePage, safeSize)
        return PageResult(
            items = comments,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun getCommentById(id: Uuid): Comments? {
        return commentsRepository.getCommentById(id)
    }

    suspend fun createComment(comment: Comments): Comments? {
        return commentsRepository.addComment(comment)
    }

    suspend fun updateComment(id: Uuid, update: CommentUpdate): Comments? {
        return commentsRepository.updateComment(id, update)
    }

    suspend fun deleteComment(id: Uuid): Boolean {
        return commentsRepository.deleteComment(id)
    }
}
