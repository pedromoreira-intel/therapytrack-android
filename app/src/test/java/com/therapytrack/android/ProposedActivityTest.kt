package com.therapytrack.android

import com.therapytrack.android.core.Api
import com.therapytrack.android.core.ApiActivity
import com.therapytrack.android.core.ApiActivityLibrary
import com.therapytrack.android.core.ApiActivityProposal
import com.therapytrack.android.core.ApiNotification
import com.therapytrack.android.core.activityJournalText
import com.therapytrack.android.core.withText
import com.therapytrack.android.ui.common.Open
import com.therapytrack.android.ui.common.target
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Proposed activities: what the server sends is read, and only answered questions reach the journal. */
class ProposedActivityTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test fun theLibraryAndTheProposalsAreReadAsTheServerSendsThem() {
        val library = json.decodeFromString<ApiActivityLibrary>(
            """{"version":"2026-12-15","status":"x","activities":[
                {"id":"valores","kind":"fields","url":"u","name":"Dar um pequeno passo","model":"ACT","intro":"i","followUp":"f","fields":["A","B"]},
                {"id":"ensaio","kind":"rehearsal","url":"u","name":"Ensaiar uma conversa","intro":"i","scenario":"s","replies":["r1","r2"],"fields":[]},
                {"id":"escuta","kind":"pair","url":"u","name":"Conversar a dois","intro":"i","prompts":["p1","p2"]}]}""")
        assertEquals(listOf("p1", "p2"), library.activities.last().prompts)
        val proposals = json.decodeFromString<List<ApiActivityProposal>>(
            """[{"id":7,"activity_id":"ensaio","note":"Antes de quinta.","proposed_at":"2026-12-22 08:14:56"},
                {"id":8,"activity_id":"left-the-library","note":null,"proposed_at":"2026-12-22 08:15:00"}]""")
        val shown = proposals.withText(library)
        assertEquals(listOf(7), shown.map { it.first.id })
        assertEquals("Ensaiar uma conversa", shown.single().second.name)
        assertEquals(listOf("r1", "r2"), shown.single().second.replies)
    }

    /** The screen keeps the loaded proposal as text across a rebuild, with the app's own JSON settings. */
    @Test fun aLoadedProposalSurvivesBeingSavedWithTheScreen() {
        val app = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = false }
        val loaded = ApiActivityProposal(id = 7, activityId = "ensaio", note = null) to
            ApiActivity(id = "ensaio", kind = "rehearsal", name = "Ensaiar uma conversa", intro = "i", scenario = "s", replies = listOf("r1"))
        assertEquals(loaded, app.decodeFromString<Pair<ApiActivityProposal, ApiActivity>>(app.encodeToString(loaded)))
    }

    @Test fun theFeedEntryOpensTheProposal() {
        val entry = ApiNotification(id = 1, kind = "activity_proposal", title = "Dra Ana", refId = 7, createdAt = "2026-12-22 08:14:56")
        assertEquals(Open.Proposal(7), entry.target())
    }

    @Test fun aRequestedQuestionnaireIsFoundByTheServersNameForIt() {
        assertEquals(listOf(Api.Instrument.PHQ9, Api.Instrument.GAD7, Api.Instrument.WAISR, null),
            listOf("phq9", "gad7", "wai_sr", "beck").map(Api.Instrument::requested))
        val entry = ApiNotification(id = 2, kind = "questionnaire_request", title = "Dra Ana", refId = 3, createdAt = "2026-12-22 10:01:16")
        assertEquals(Open.Questionnaires, entry.target())
    }

    @Test fun onlyAnsweredQuestionsGoToTheJournal() {
        assertEquals("A\num\n\nC\ntrês", activityJournalText(listOf("A", "B", "C"), listOf(" um ", "  ", "três")))
        assertEquals("", activityJournalText(listOf("A"), listOf("")))
    }
}
