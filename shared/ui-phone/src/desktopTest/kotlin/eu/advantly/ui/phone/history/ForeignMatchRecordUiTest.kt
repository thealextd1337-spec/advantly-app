package eu.advantly.ui.phone.history

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runDesktopComposeUiTest
import eu.advantly.core.model.Lineup
import eu.advantly.core.model.MatchId
import eu.advantly.core.model.Player
import eu.advantly.core.model.PlayerId
import eu.advantly.core.scoring.EndReason
import eu.advantly.core.scoring.Presets
import eu.advantly.presentation.match.MatchSetup
import eu.advantly.ui.phone.AdvantlyApp
import eu.advantly.ui.phone.app.AppTab
import eu.advantly.ui.phone.play
import eu.advantly.ui.phone.setupFor
import eu.advantly.ui.phone.testModel
import kotlin.test.Test

/**
 * Bilanz mit Mitspielern aus Matches anderer Konten: Sie zählen als eine Person, egal unter welchem Namen und egal, ob das
 * Match vom eigenen oder vom anderen Handy gezählt wurde.
 */
@OptIn(ExperimentalTestApi::class)
class ForeignMatchRecordUiTest {
    @Test
    fun peopleFromMatchesOfOtherAccountsAreOnePersonInChipsAndRecord() =
        runDesktopComposeUiTest(width = 720, height = 1600) {
            val model = testModel()
            val format = Presets.TENNIS_ONE_SET.format()
            val me = PlayerId("ich-bei-anna")

            fun played(setup: MatchSetup): MatchId {
                val id = model.live.start(setup)
                model.live.play("AAAA")
                model.live.endMatch(EndReason.STOPPED)
                return id
            }

            // Annas Match: ihre Spieler-IDs sind hier unbekannt (Platzhalter), die Namen kommen aus dem Pull.
            fun annasMatch(
                opponent: String,
                name: String,
                profile: String? = null,
            ) = played(
                MatchSetup(
                    format,
                    Lineup(listOf(PlayerId(opponent)), listOf(me), PlayerId(opponent)),
                    players = listOf(opponent, me.value).map { Player(PlayerId(it), "", isPlaceholder = true) },
                    linkedProfiles = profile?.let { mapOf(PlayerId(opponent) to it) }.orEmpty(),
                    ownSlots = setOf(me),
                    slotNames = mapOf(PlayerId(opponent) to name, me to "Alex"),
                ),
            )
            // Eigenes Match gegen Anna (lokaler Gast, mit ihrem Konto verknüpft), dann ein von Anna gezähltes.
            val own = model.setupFor(format)
            val anna = own.lineup.b.single()
            played(own.copy(linkedProfiles = mapOf(anna to "anna")))
            annasMatch("anna-self", "Anna", profile = "anna")
            // Annas Gast heißt im alten Match noch „Mia“, im neuen „Mia K.“.
            val old = annasMatch("mia", "Mia")
            val new = annasMatch("mia", "Mia K.")
            model.navigator.tab = AppTab.History
            setContent { AdvantlyApp(model = model, darkTheme = true) }
            waitForIdle()

            // Anna: ein Chip, der der eigenen Person; ihr Platz in ihrem Match fällt über das Konto darauf.
            onNodeWithTag("person_anna").assertDoesNotExist()
            onNodeWithTag("person_anna-self").assertDoesNotExist()
            onNodeWithTag("person_${me.value}").assertDoesNotExist()
            onNodeWithTag("person_${anna.value}").performScrollTo().performClick()
            onNodeWithTag("history_item_1").assertExists()
            onNodeWithTag("history_item_2").assertDoesNotExist()
            // Mia: ein Chip mit dem Namen aus dem jüngsten Match, beide Matches darunter.
            onNodeWithTag("person_mia")
                .performScrollTo()
                .assertTextEquals("Mia K.")
                .performClick()
                .assertIsSelected()
            onNodeWithTag("history_item_1").assertExists()
            onNodeWithTag("history_item_2").assertDoesNotExist()

            runOnIdle { model.openResult(old) }
            onNodeWithTag("h2h_person_mia").performScrollTo().assertTextContains("Mia", substring = true).performClick()
            onNodeWithTag("h2h").assertExists()
            onNodeWithTag("h2h_match_${old.value}").performScrollTo().assertExists()
            onNodeWithTag("h2h_match_${new.value}").performScrollTo().assertExists()
        }
}
