package gg.pearl.service

import gg.pearl.model.PageResult
import gg.pearl.model.User
import gg.pearl.model.UserUpdate
import gg.pearl.repository.UserRepository
import kotlin.uuid.Uuid

class UserService(
    private val userRepository: UserRepository
) {

    suspend fun getUsers(
        name: String? = null,
        email: String? = null,
        page: Int = 1,
        size: Int = 10
    ): PageResult<User> {
        val safePage = page.coerceAtLeast(1)
        val safeSize = size.coerceIn(1, 50)
        val (users, total) = userRepository.getUsers(name, email, safePage, safeSize)
        return PageResult(
            items = users,
            page = safePage,
            size = safeSize,
            total = total
        )
    }

    suspend fun getUserById(id: Uuid): User? {
        return userRepository.getUserById(id)
    }

    suspend fun getUserByEmail(email: String): User? {
        return userRepository.getUserByEmail(email)
    }

    suspend fun createUser(user: User): User? {
        return userRepository.createUser(user)
    }

    suspend fun updateUser(id: Uuid, update: UserUpdate): User? {
        return userRepository.updateUser(id, update)
    }

    suspend fun deleteUser(id: Uuid): Boolean {
        val existing = userRepository.getUserById(id) ?: return false
        return userRepository.deleteUser(existing)
    }
}
