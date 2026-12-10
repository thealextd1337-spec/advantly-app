package eu.advantly.ui.phone.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runDesktopComposeUiTest
import eu.advantly.core.model.Lineup
import eu.advantly.core.model.Player
import eu.advantly.core.model.PlayerId
import eu.advantly.core.model.Side
import eu.advantly.core.scoring.Presets
import eu.advantly.presentation.match.MatchSetup
import java.util.Locale
import kotlin.test.Test

/**
 * Match eines anderen Kontos auf dem Handy eines Mitspielers: Die Plätze tragen die Spieler-IDs des Erstellers, die dieses
 * Gerät nicht kennt. Vor dem Fix standen dort nur „Partner“/„Gegner“, auch am eigenen Platz.
 */
@OptIn(ExperimentalTestApi::class)
class ForeignMatchNamesUiTest {
    @Test
    fun slotsShowTheNamesFromThePullSnapshot() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            runDesktopComposeUiTest {
                val (alex, me, tom, mia) = listOf("alex", "gast", "tom", "mia").map(::PlayerId)
                val setup =
                    MatchSetup(
                        Presets.TENNIS_DOUBLES_MTB10.format(),
                        Lineup(listOf(alex, me), listOf(tom, mia), alex),
                        // „gast“ ist der mir zugeordnete Gast des Erstellers und liegt deshalb lokal vor, mit dessen Namen.
                        players = listOf(alex, tom, mia).map { Player(it, "", isPlaceholder = true) } + Player(me, "Test1"),
                        linkedProfiles = mapOf(alex to "alex-id"),
                        ownSlots = setOf(me),
                        slotNames = mapOf(alex to "Alex", me to "Jonas", mia to "Mia"),
                    )
                setContent {
                    Column {
                        Text(teamName(setup, Side.A), Modifier.testTag("team_a"))
                        Text(teamName(setup, Side.B), Modifier.testTag("team_b"))
                        CompositionLocalProvider(LocalFriendAliases provides mapOf("alex-id" to "Lex")) {
                            Text(playerName(setup, alex), Modifier.testTag("friend"))
                        }
                    }
                }
                // Eigener Platz: mein Alias laut Server, nicht der Gastname des Erstellers.
                onNodeWithTag("team_a").assertTextEquals("Alex / Jonas")
                // Unbenannter Platz („?“) behält die Platzbezeichnung.
                onNodeWithTag("team_b").assertTextEquals("Opponent 1 / Mia")
                // Ein später geänderter Alias aus der eigenen Freundesliste benennt das alte Match nicht um.
                onNodeWithTag("friend").assertTextEquals("Alex")
            }
        } finally {
            Locale.setDefault(previous)
        }
    }
}
