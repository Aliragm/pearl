package gg.pearl.mobile.data.repository

import gg.pearl.mobile.data.local.PearlLocalCache
import gg.pearl.mobile.data.remote.PearlApiClient
import gg.pearl.mobile.data.remote.dto.toDomain
import gg.pearl.mobile.data.remote.isValidUuid
import gg.pearl.mobile.data.remote.toAppFailure
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.UserProfile
import gg.pearl.mobile.domain.repository.UserRepository

class RemoteUserRepository(
    private val api: PearlApiClient,
    private val localCache: PearlLocalCache,
) : UserRepository {

    private var cachedCurrentUserId: String = DEFAULT_USER_ID

    override fun getCurrentUserId(): String = cachedCurrentUserId

    override suspend fun getUserProfile(userId: String): DomainResult<UserProfile> {
        return try {
            val dto = if (userId.isValidUuid()) {
                api.getUserById(userId)
            } else {
                api.getUsers(page = 1, size = 1).items.firstOrNull()
                    ?: return DomainResult.Failure(AppFailure.NotFound("Nenhum usuário encontrado"))
            }

            dto.id?.takeIf { it.isNotBlank() }?.let { resolvedId ->
                cachedCurrentUserId = resolvedId
                localCache.saveCurrentUserId(resolvedId)
                localCache.saveUserProfile(resolvedId, dto)
            }
            localCache.saveUserProfile(userId, dto)

            DomainResult.Success(data = dto.toDomain(), isStale = false)
        } catch (t: Throwable) {
            val failure = t.toAppFailure()
            if (failure == AppFailure.NoConnection) {
                val cached = localCache.loadUserProfile(userId)
                    ?: localCache.loadCurrentUserId()?.let { localCache.loadUserProfile(it) }
                if (cached != null) {
                    cached.id?.takeIf { it.isNotBlank() }?.let { cachedCurrentUserId = it }
                    return DomainResult.Success(data = cached.toDomain(), isStale = true)
                }
            }
            DomainResult.Failure(failure)
        }
    }

    companion object {
        const val DEFAULT_USER_ID = "user-sensato"
    }
}
