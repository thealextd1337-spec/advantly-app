package eu.advantly.ui.phone.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import eu.advantly.ui.phone.common.AdvantlyCard
import eu.advantly.ui.phone.designsystem.AdvantlyTheme
import eu.advantly.ui.phone.designsystem.Spacing
import eu.advantly.ui.phone.resources.Res
import eu.advantly.ui.phone.resources.background_data_hint
import eu.advantly.ui.phone.resources.background_data_open
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

/**
 * Mobile Daten im Hintergrund gesperrt („Hintergrunddaten“ aus oder Datensparmodus): Uhr-Punkte gehen in der Tasche nicht
 * hoch, Mitspieler sehen sie erst beim Öffnen der App – auch der Live-Vordergrunddienst hilft dagegen nicht. Nur Android
 * liefert eine Umsetzung; iOS/Desktop übergeben `null`.
 */
interface BackgroundDataHost {
    /** Angemeldet und vom System gesperrt; die Plattform wertet im Vordergrund neu aus. */
    val restricted: StateFlow<Boolean>

    /** Öffnet die Datennutzung der App in den Systemeinstellungen. */
    fun openSettings()
}

/** Hinweis auf der Startseite, solange die Sperre besteht; ohne „Ausblenden“, weil Live sonst still nicht funktioniert. */
@Composable
internal fun BackgroundDataHint(host: BackgroundDataHost) {
    val restricted by host.restricted.collectAsState()
    if (!restricted) return
    AdvantlyCard(Modifier.padding(bottom = Spacing.m).testTag("background_data_hint")) {
        Text(stringResource(Res.string.background_data_hint), style = AdvantlyTheme.typography.body, color = AdvantlyTheme.colors.text)
        TextButton(host::openSettings, modifier = Modifier.testTag("background_data_open")) {
            Text(stringResource(Res.string.background_data_open))
        }
    }
}
