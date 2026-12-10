package eu.advantly.android

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.Settings
import eu.advantly.presentation.auth.PhoneSyncState
import eu.advantly.ui.phone.home.BackgroundDataHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Feldbefund 01.12.2026: Mit „Hintergrunddaten“ aus (`REJECT_METERED_BACKGROUND`) oder Datensparmodus sperrt Android das
 * Mobilfunknetz auch für den Live-Vordergrunddienst; Uhr-Punkte kamen erst beim Öffnen der App an. `ENABLED` deckt beide
 * Fälle ab, eine Ausnahme vom Datensparmodus liefert `WHITELISTED`. Neu ausgewertet wird im Vordergrund ([refresh]).
 */
internal class AndroidBackgroundData(
    context: Context,
    sync: StateFlow<PhoneSyncState>,
    scope: CoroutineScope,
) : BackgroundDataHost {
    private val context = context.applicationContext
    private val connectivity = this.context.getSystemService(ConnectivityManager::class.java)
    private val blocked = MutableStateFlow(systemBlocked())

    // Ohne Cloud-Kontext lädt die App nichts hoch: dann kein Hinweis.
    override val restricted: StateFlow<Boolean> =
        combine(sync, blocked) { state, blocked -> state.available && blocked }
            .stateIn(scope, SharingStarted.Eagerly, sync.value.available && blocked.value)

    fun refresh() {
        blocked.value = systemBlocked()
    }

    override fun openSettings() {
        val app = Uri.parse("package:${context.packageName}")
        // Datennutzung der App (Schalter „Hintergrunddaten“); fehlt die Seite, die App-Info.
        listOf(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS, Settings.ACTION_APPLICATION_DETAILS_SETTINGS).firstOrNull {
            try {
                context.startActivity(Intent(it, app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }

    private fun systemBlocked() = connectivity.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
}
