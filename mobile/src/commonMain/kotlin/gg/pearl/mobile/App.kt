package gg.pearl.mobile

import androidx.compose.runtime.Composable
import gg.pearl.mobile.di.appModule
import gg.pearl.mobile.presentation.components.AdaptiveNavigationShell
import gg.pearl.mobile.presentation.components.AppNavigationBar
import gg.pearl.mobile.presentation.theme.PearlTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.KoinApplication

@Composable
@Preview
fun App() {
    KoinApplication(application = {
        modules(appModule)
    }) {
        PearlTheme {
            AppNavigationBar()
        }
    }
}

@Composable
@Preview
private fun AppDarkExpandedPreview() {
    KoinApplication(application = {
        modules(appModule)
    }) {
        PearlTheme(darkTheme = true) {
            AdaptiveNavigationShell(isExpandedWidth = true)
        }
    }
}
