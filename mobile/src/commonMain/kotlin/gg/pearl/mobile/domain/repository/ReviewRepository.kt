package gg.pearl.mobile.domain.repository

import gg.pearl.mobile.domain.model.CreateReviewInput
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Review

interface ReviewRepository {
    suspend fun getRecentReviews(): DomainResult<List<Review>>
    suspend fun getReviewsByGame(gameId: String): DomainResult<List<Review>>
    suspend fun getReviewsByUser(userId: String): DomainResult<List<Review>>
    suspend fun createReview(input: CreateReviewInput): DomainResult<Review>
}
