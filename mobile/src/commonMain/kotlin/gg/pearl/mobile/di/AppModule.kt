package gg.pearl.mobile.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import gg.pearl.mobile.data.local.DataStorePearlLocalCache
import gg.pearl.mobile.data.local.PearlLocalCache
import gg.pearl.mobile.data.local.getOrCreateDefaultDataStore
import gg.pearl.mobile.data.remote.PearlApiClient
import gg.pearl.mobile.data.remote.createPearlHttpClient
import gg.pearl.mobile.data.remote.createPearlJson
import gg.pearl.mobile.data.repository.RemoteGameRepository
import gg.pearl.mobile.data.repository.RemoteReviewRepository
import gg.pearl.mobile.data.repository.RemoteUserRepository
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { createPearlJson() }
    single { createPearlHttpClient(json = get()) }
    single { PearlApiClient(get()) }
    single<DataStore<Preferences>> { getOrCreateDefaultDataStore() }
    single<PearlLocalCache> { DataStorePearlLocalCache(get(), get()) }

    single<GameRepository> { RemoteGameRepository(get(), get()) }
    single<ReviewRepository> { RemoteReviewRepository(get(), get()) }
    single<UserRepository> { RemoteUserRepository(get(), get()) }

    viewModel { MenuViewModel(get(), get(), get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { (gameId: String) -> GameDetailViewModel(gameId, get(), get()) }
    viewModel { (userId: String) -> ProfileViewModel(userId, get(), get()) }
    viewModel { (gameId: String) -> CreateReviewViewModel(gameId, get(), get(), get()) }
}
