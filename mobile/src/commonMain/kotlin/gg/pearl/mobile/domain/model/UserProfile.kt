package gg.pearl.mobile.domain.model

data class UserProfile(
    val id: String,
    val name: String,
    val email: String = "",
    val description: String = "",
)
