package eu.advantly.ui.phone.home

import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import eu.advantly.presentation.match.InMemoryMatchStore
import eu.advantly.ui.phone.app.AdvantlyAppModel
import eu.advantly.ui.phone.designsystem.AdvantlyTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BackgroundDataHintUiTest {
    private class FakeHost : BackgroundDataHost {
        override val restricted = MutableStateFlow(true)
        var opened = 0

        override fun openSettings() {
            opened++
        }
    }

    @Test fun germanAtLargeFont() = check(Locale.GERMANY)

    @Test fun englishAtLargeFont() = check(Locale.US)

    private fun check(locale: Locale) {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(locale)
            val de = locale.language == "de"
            val host = FakeHost()
            val store = InMemoryMatchStore()
            runDesktopComposeUiTest(width = 720, height = 1280) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(2f, 2f)) {
                        AdvantlyTheme(darkTheme = true) {
                            Surface { HomeScreen(AdvantlyAppModel(store, store, store), backgroundData = host) }
                        }
                    }
                }
                onNodeWithText(if (de) "Android sperrt mobile Daten" else "Android blocks Advantly", substring = true).assertIsDisplayed()
                onNodeWithText(if (de) "Einstellungen öffnen" else "Open settings").performScrollTo().performClick()
                assertEquals(1, host.opened)
                // Erlaubt (zurück aus den Einstellungen): Hinweis verschwindet.
                host.restricted.value = false
                onNodeWithTag("background_data_hint").assertDoesNotExist()
            }
        } finally {
            Locale.setDefault(previous)
        }
    }
}
