package gg.pearl.service

import gg.pearl.model.Follows
import gg.pearl.model.PageResult
import gg.pearl.repository.FollowsRepository
import kotlin.uuid.Uuid

class FollowsService(
    private val followsRepository: FollowsRepository
) {

    suspend fun createFollow(follow: Follows): Follows? {
        return followsRepository.createFollow(follow)
    }

    suspend fun isFollowing(userFollowingId: Uuid, userFollowerId: Uuid): Boolean {
        return followsRepository.isFollowing(userFollowingId, userFollowerId)
    }

    suspend fun deleteFollow(follow: Follows): Boolean {
        return followsRepository.deleteFollow(follow)
    }

    suspend fun getAllFollowers(userId: Uuid, page: Int = 1, size: Int = 10): PageResult<Follows> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (followers, total) = followsRepository.getAllFollowers(userId, safePage, safeSize)
        return PageResult(
            items = followers,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun getAllFollowings(userId: Uuid, page: Int = 1, size: Int = 10): PageResult<Follows> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (followings, total) = followsRepository.getAllFollowings(userId, safePage, safeSize)
        return PageResult(
            items = followings,
            page = safePage,
            size = safeSize,
            total = total
        )
    }
}
