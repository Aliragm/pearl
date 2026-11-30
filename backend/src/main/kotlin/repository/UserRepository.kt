package gg.pearl.repository

import gg.pearl.model.User
import gg.pearl.model.UserUpdate
import kotlin.uuid.Uuid

interface UserRepository {
    suspend fun getUsers(name: String? = null, email: String? = null, page: Int = 1, size: Int = 10): Pair<List<User>, Long>
    suspend fun getUserById(id: Uuid): User?
    suspend fun getUserByUsername(username: String): User?
    suspend fun getUserByEmail(email: String): User?
    suspend fun getUserByEmailAndPassword(email: String, password: String): User?
    suspend fun createUser(user: User): User?
    suspend fun updateUser(id: Uuid, update: UserUpdate): User?
    suspend fun deleteUser(user: User): Boolean
}