package gg.pearl.mobile.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import gg.pearl.mobile.getLocalStorageDir
import okio.Path.Companion.toPath

const val PEARL_DATA_STORE_FILE_NAME = "pearl_cache.preferences_pb"

private var defaultDataStore: DataStore<Preferences>? = null

fun createPearlDataStore(filePath: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { filePath.toPath() }
    )

fun getOrCreateDefaultDataStore(): DataStore<Preferences> {
    val existing = defaultDataStore
    if (existing != null) return existing

    val baseDir = getLocalStorageDir().trimEnd('/', '\\')
    val created = createPearlDataStore("$baseDir/$PEARL_DATA_STORE_FILE_NAME")
    defaultDataStore = created
    return created
}
