package gg.pearl.mobile

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun getBackendBaseUrl(): String

expect fun getLocalStorageDir(): String

class PearlApp {
    fun greet(): String {
        return "Pearl.gg Mobile App running on ${getPlatform().name}"
    }
}
