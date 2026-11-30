package gg.pearl.mobile

import android.os.Build

private var androidFilesDirPath: String? = null
private var androidBackendUrlOverride: String? = null

fun initAndroidPlatform(
    filesDirPath: String,
    backendUrl: String? = null,
) {
    androidFilesDirPath = filesDirPath
    androidBackendUrlOverride = backendUrl
}

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun getBackendBaseUrl(): String =
    androidBackendUrlOverride?.takeIf { it.isNotBlank() } ?: "http://10.0.2.2:8080"

actual fun getLocalStorageDir(): String =
    androidFilesDirPath ?: (System.getProperty("java.io.tmpdir") ?: "/tmp")
