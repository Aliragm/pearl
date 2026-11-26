package gg.pearl.mobile

import java.io.File

class DesktopPlatform : Platform {
    override val name: String = "Desktop (" + System.getProperty("os.name") + ")"
}

actual fun getPlatform(): Platform = DesktopPlatform()

actual fun getBackendBaseUrl(): String {
    val envUrl = System.getenv("PEARL_API_URL")?.takeIf { it.isNotBlank() }
    val propUrl = System.getProperty("pearl.api.url")?.takeIf { it.isNotBlank() }
    return envUrl ?: propUrl ?: "http://localhost:8080"
}

actual fun getLocalStorageDir(): String {
    val userHome = System.getProperty("user.home").orEmpty().ifBlank { "." }
    val dir = File(userHome, ".pearl-mobile")
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir.absolutePath
}
