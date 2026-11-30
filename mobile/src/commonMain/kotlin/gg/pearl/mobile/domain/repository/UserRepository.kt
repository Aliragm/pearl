package gg.pearl.mobile.domain.repository

import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.UserProfile

interface UserRepository {
    suspend fun getUserProfile(userId: String): DomainResult<UserProfile>
    fun getCurrentUserId(): String
}
