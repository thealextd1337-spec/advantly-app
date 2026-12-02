package eu.advantly.android

import android.app.Application
import android.net.ConnectivityManager
import android.provider.Settings
import eu.advantly.presentation.auth.PhoneSyncState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Hinweis auf gesperrte Hintergrunddaten (Feldbefund 01.12.2026). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AndroidBackgroundDataTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val connectivity = shadowOf(context.getSystemService(ConnectivityManager::class.java))
    private val sync = MutableStateFlow(PhoneSyncState(available = true))

    private fun host() = AndroidBackgroundData(context, sync, CoroutineScope(Dispatchers.Unconfined))

    @Test fun restrictedOnlyWhileSignedInAndBlocked() {
        connectivity.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED)
        val host = host()
        assertTrue(host.restricted.value)
        sync.value = PhoneSyncState()
        assertFalse(host.restricted.value)
    }

    @Test fun allowedOrExemptShowsNothing() {
        connectivity.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED)
        assertFalse(host().restricted.value)
        connectivity.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED)
        assertFalse(host().restricted.value)
    }

    @Test fun refreshPicksUpChangedSetting() {
        connectivity.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED)
        val host = host()
        connectivity.setRestrictBackgroundStatus(ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED)
        assertTrue(host.restricted.value)
        host.refresh()
        assertFalse(host.restricted.value)
    }

    @Test fun opensAppDataUsage() {
        host().openSettings()
        val intent = shadowOf(context).nextStartedActivity
        assertEquals(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS, intent.action)
        assertEquals("package:${context.packageName}", intent.dataString)
    }
}
