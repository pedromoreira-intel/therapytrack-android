package com.therapytrack.android.ui.client

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.therapytrack.android.LocalContainer
import com.therapytrack.android.R
import com.therapytrack.android.core.ApiActivity
import com.therapytrack.android.core.ApiActivityProposal
import com.therapytrack.android.core.activityJournalText
import com.therapytrack.android.core.withText
import com.therapytrack.android.offline.SaveOutcome
import com.therapytrack.android.ui.common.BackRow
import com.therapytrack.android.ui.common.ErrorText
import com.therapytrack.android.ui.common.Muted
import com.therapytrack.android.ui.common.Overline
import com.therapytrack.android.ui.common.PrimaryButton
import com.therapytrack.android.ui.common.SupportButton
import com.therapytrack.android.ui.theme.TherapyColors
import com.therapytrack.android.ui.theme.TherapyType
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.util.UUID

/**
 * An activity the client's psychologist proposed, opened from Início or from
 * its entry in the feed. What the client writes goes to their private journal
 * and nowhere else: nothing here tells the psychologist it was opened or done.
 *
 * Simpler than iOS ActivityRunView: every question on one page, and «Testar
 * uma previsão» and «Registar uma situação» keep to the journal, because this
 * app has no situations or situation records yet.
 */
@Composable
fun ProposedActivityScreen(proposalId: Int?, onBack: () -> Unit, onCrisis: () -> Unit) {
    val container = LocalContainer.current
    // Kept across a rotation or a return from crisis help: what the client is
    // writing must not turn into "couldn't load" because the phone is offline by then.
    var kept by rememberSaveable { mutableStateOf<String?>(null) }
    val found = remember(kept) { kept?.let { container.api.client.json.decodeFromString<Pair<ApiActivityProposal, ApiActivity>>(it) } }
    var loaded by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        if (kept == null) failed = runCatching {
            kept = container.api.myActivityProposals().withText(container.api.activityLibrary())
                .firstOrNull { it.first.id == proposalId }?.let { container.api.client.json.encodeToString(it) }
        }.isFailure
        loaded = true
    }

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp, 4.dp, 20.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { BackRow(onBack) }
            SupportButton(onCrisis)
        }
        val pair = found
        when {
            pair != null -> ActivityBody(pair.second, pair.first.note, onBack)
            !loaded -> Muted(stringResource(R.string.loading))
            failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                Muted(stringResource(R.string.could_not_load_short)); TextButton({ loaded = false; reload++ }) { Text(stringResource(R.string.refresh)) }
            }
            // The psychologist withdrew it since the entry was written.
            else -> Muted(stringResource(R.string.proposal_gone))
        }
    }
}

@Composable
private fun ActivityBody(activity: ApiActivity, note: String?, onDone: () -> Unit) {
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    val rehearsalQuestion = stringResource(R.string.rehearsal_answer)
    val questions = if (activity.kind == "rehearsal") listOf(rehearsalQuestion) else activity.fields
    // Keyed by the count too: answers restored against a library that gained a question start again.
    var answers by rememberSaveable(activity.id, questions.size) { mutableStateOf(List(questions.size) { "" }) }
    // The same id on a second tap after the screen was rebuilt mid-save: the server keeps one entry.
    val entryId = rememberSaveable(activity.id) { UUID.randomUUID().toString() }
    var saving by remember { mutableStateOf(false) }
    var notStored by remember { mutableStateOf(false) }
    var savedNote by rememberSaveable { mutableStateOf<Int?>(null) }

    Text(activity.name, style = TherapyType.display, color = TherapyColors.navy)
    Text(activity.intro, style = TherapyType.bodyLarge, color = TherapyColors.ink)
    note?.takeIf { it.isNotBlank() }?.let {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Overline(stringResource(R.string.proposal_note))
            Text(it, style = TherapyType.body, color = TherapyColors.ink)
        }
    }

    if (activity.kind == "pair") {
        PairTurns(activity.prompts, onDone)
        Muted(stringResource(R.string.pair_nothing_kept))
        return
    }

    if (activity.kind == "rehearsal") activity.scenario?.let { Text(it, style = TherapyType.bodyLarge, color = TherapyColors.ink) }
    questions.forEachIndexed { i, question ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(question, style = TherapyType.emphasis, color = TherapyColors.ink)
            OutlinedTextField(answers[i], { text -> answers = answers.toMutableList().also { it[i] = text }; notStored = false },
                Modifier.fillMaxWidth().semantics { contentDescription = question }, minLines = 2, maxLines = 8)
        }
    }
    if (activity.kind == "rehearsal") RehearsalReplies(activity.replies, enabled = answers.firstOrNull().orEmpty().isNotBlank())

    if (activity.followUp.isNotBlank()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Overline(stringResource(R.string.activity_follow_up))
        Text(activity.followUp, style = TherapyType.body, color = TherapyColors.ink, fontStyle = FontStyle.Italic)
    }
    if (notStored) ErrorText(stringResource(R.string.activity_not_saved))
    PrimaryButton(stringResource(R.string.activity_keep_journal), enabled = answers.any { it.isNotBlank() }, loading = saving) {
        saving = true
        scope.launch {
            // Through the journal's outbox, as every journal entry: kept on the phone first, private.
            val outcome = container.journal.save(activity.name, activityJournalText(questions, answers), isPrivate = true, clientId = entryId)
            when (outcome) {
                SaveOutcome.SENT -> savedNote = R.string.activity_kept
                SaveOutcome.QUEUED -> savedNote = R.string.activity_kept_on_phone
                SaveOutcome.NOT_STORED -> notStored = true
            }
            // Once the outbox has it, the form is empty: the confirmation is all that is left to close.
            if (outcome != SaveOutcome.NOT_STORED) answers = List(questions.size) { "" }
            saving = false
        }
    }
    Muted(stringResource(R.string.activity_only_you))

    savedNote?.let { message ->
        AlertDialog(
            onDismissRequest = { savedNote = null; onDone() },
            text = { Text(stringResource(message), style = TherapyType.bodyLarge) },
            confirmButton = { TextButton({ savedNote = null; onDone() }) { Text(stringResource(R.string.ok)) } },
            containerColor = androidx.compose.ui.graphics.Color.White
        )
    }
}

/** «Ensaiar uma conversa»: after their own answer, a reply to answer in turn, and another when they want. */
@Composable
private fun RehearsalReplies(replies: List<String>, enabled: Boolean) {
    if (replies.isEmpty()) return
    var index by rememberSaveable { mutableStateOf<Int?>(null) }
    val shown = index
    if (shown == null) {
        TextButton({ index = 0 }, enabled = enabled) { Text(stringResource(R.string.rehearsal_hear), color = if (enabled) TherapyColors.navy else TherapyColors.neutral) }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Overline(stringResource(R.string.rehearsal_they_reply))
            Text("«${replies[shown % replies.size]}»", style = TherapyType.bodyLarge, color = TherapyColors.ink)
        }
        TextButton({ index = shown + 1 }) { Text(stringResource(R.string.rehearsal_another), color = TherapyColors.navy) }
    }
}

/** «Conversar a dois»: one question at a time, each answered by one and then the other. Nothing is written. */
@Composable
private fun PairTurns(prompts: List<String>, onDone: () -> Unit) {
    if (prompts.isEmpty()) return
    var round by rememberSaveable { mutableIntStateOf(0) }
    var swapped by rememberSaveable { mutableStateOf(false) }
    Text("«${prompts[round.coerceAtMost(prompts.lastIndex)]}»", style = TherapyType.bodyLarge, color = TherapyColors.ink)
    Text(stringResource(if (swapped) R.string.pair_swapped else R.string.pair_first), style = TherapyType.body, color = TherapyColors.muted)
    when {
        !swapped -> TextButton({ swapped = true }) { Text(stringResource(R.string.pair_swap), color = TherapyColors.navy) }
        round < prompts.lastIndex -> TextButton({ round++; swapped = false }) { Text(stringResource(R.string.pair_next), color = TherapyColors.navy) }
        else -> TextButton(onDone) { Text(stringResource(R.string.pair_finish), color = TherapyColors.navy) }
    }
}
