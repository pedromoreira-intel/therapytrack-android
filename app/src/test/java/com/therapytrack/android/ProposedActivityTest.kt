package com.therapytrack.android

import com.therapytrack.android.core.ApiActivity
import com.therapytrack.android.core.ApiActivityLibrary
import com.therapytrack.android.core.ApiActivityProposal
import com.therapytrack.android.core.activityJournalText
import com.therapytrack.android.core.withText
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
                {"id":"ensaio","kind":"rehearsal","url":"u","name":"Ensaiar uma conversa","intro":"i","scenario":"s","replies":["r1","r2"],"fields":[]}]}""")
        val proposals = json.decodeFromString<List<ApiActivityProposal>>(
            """[{"id":7,"activity_id":"ensaio","note":"Antes de quinta.","proposed_at":"2026-12-22 08:14:56"},
                {"id":8,"activity_id":"left-the-library","note":null,"proposed_at":"2026-12-22 08:15:00"}]""")
        val shown = proposals.withText(library)
        assertEquals(listOf(7), shown.map { it.first.id })
        assertEquals("Ensaiar uma conversa", shown.single().second.name)
        assertEquals(listOf("r1", "r2"), shown.single().second.replies)
    }

    @Test fun onlyAnsweredQuestionsGoToTheJournal() {
        assertEquals("A\num\n\nC\ntrês", activityJournalText(listOf("A", "B", "C"), listOf(" um ", "  ", "três")))
        assertEquals("", activityJournalText(listOf("A"), listOf("")))
    }
}
