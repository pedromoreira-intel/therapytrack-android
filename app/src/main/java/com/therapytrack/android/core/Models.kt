package com.therapytrack.android.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
/** `role` and `email` are absent when the user is the other party of a conversation. */
data class ApiUser(val id: Int, val name: String, val email: String = "", val role: String = "")

@Serializable
data class LoginResponse(val token: String, @SerialName("refresh_token") val refreshToken: String? = null, val user: ApiUser)

@Serializable
data class ApiPatient(
    val id: Int,
    /** The client's user account, which is what a message is addressed to. */
    @SerialName("user_id") val userId: Int? = null,
    val name: String,
    val email: String = "",
    val diagnosis: String? = null,
    val status: String = "active",
    @SerialName("risk_level") val riskLevel: String = "low",
    @SerialName("session_count") val sessionCount: Int? = null,
    @SerialName("last_ema") val lastEma: String? = null,
    @SerialName("next_session") val nextSession: String? = null,
    @SerialName("therapist_id") val therapistId: Int? = null,
    @SerialName("therapist_name") val therapistName: String? = null
)

@Serializable
data class ApiEmaResponse(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    @SerialName("mood_score") val mood: Int? = null,
    @SerialName("anxiety_score") val anxiety: Int? = null,
    @SerialName("sleep_score") val sleep: Int? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String,
    /** When it was done; created_at is when it reached the server. */
    @SerialName("completed_at") val completedAt: String? = null
) {
    val doneAt: String get() = completedAt ?: createdAt
}

@Serializable
data class ApiAssessmentResult(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    /** Integer for PHQ-9/GAD-7; a 1–5 mean for WAI-SR. */
    val score: Double,
    val severity: String? = null,
    @SerialName("assessment_date") val assessmentDate: String,
    @SerialName("suicidal_ideation_flagged") @Serializable(with = LenientBoolean::class) val suicidalIdeationFlagged: Boolean = false
)

@Serializable
data class ApiJournalEntry(
    val id: Int,
    @SerialName("patient_id") val patientId: Int? = null,
    @SerialName("patient_name") val patientName: String? = null,
    val title: String? = null,
    val content: String,
    @SerialName("is_private") @Serializable(with = LenientBoolean::class) val isPrivate: Boolean = true,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ApiMessage(
    val id: Int,
    @SerialName("from_user_id") val fromUserId: Int,
    @SerialName("to_user_id") val toUserId: Int,
    @SerialName("from_name") val fromName: String? = null,
    val message: String,
    @Serializable(with = LenientBoolean::class) val read: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    @Serializable(with = LenientBoolean::class) val duplicate: Boolean = false
)

@Serializable
data class ApiConversation(val messages: List<ApiMessage>, @SerialName("other_user") val otherUser: ApiUser, @SerialName("unread_count") val unreadCount: Int = 0)

@Serializable
data class ApiInviteLookup(val valid: Boolean, val name: String, val email: String, @SerialName("expires_at") val expiresAt: String)

@Serializable
data class ConsentEntry(
    @Serializable(with = LenientBoolean::class) val granted: Boolean,
    @SerialName("document_version") val documentVersion: String,
    @SerialName("recorded_at") val recordedAt: String,
    @SerialName("current_document") @Serializable(with = LenientBoolean::class) val currentDocument: Boolean
)

@Serializable
data class ConsentState(
    @SerialName("document_version") val documentVersion: String,
    val purposes: Map<String, String> = emptyMap(),
    val consent: Map<String, ConsentEntry> = emptyMap(),
    @SerialName("history_count") val historyCount: Int = 0
)

@Serializable
data class ErasurePreview(val erased: List<String>, val retained: List<String>, val why: String, val retention: String? = null)

@Serializable
data class ErasureOutcome(
    val erased: Boolean? = null,
    val outcome: String? = null,
    val detail: String? = null,
    val retention: String? = null,
    @SerialName("what_will_happen") val whatWillHappen: ErasurePreview? = null,
    val reason: String? = null
)

// Therapist side ---------------------------------------------------------

@Serializable
data class ApiSession(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    @SerialName("patient_name") val patientName: String? = null,
    @SerialName("session_date") val sessionDate: String,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    val status: String = "scheduled",
    val notes: String? = null,
    @SerialName("risk_level") val riskLevel: String? = null
)

@Serializable
data class ApiSessionNote(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    @SerialName("patient_name") val patientName: String? = null,
    @SerialName("session_number") val sessionNumber: Int,
    @SerialName("session_date") val sessionDate: String,
    val focus: String? = null,
    val interventions: String = "",
    @SerialName("progress_notes") val progressNotes: String = "",
    val homework: String? = null,
    @SerialName("risk_level") val riskLevel: String? = null,
    @SerialName("next_session_plan") val nextSessionPlan: String? = null,
    /** The scheduled session this note is for; null for notes filed before the link existed. */
    @SerialName("session_id") val sessionId: Int? = null
)

/**
 * This session's note: by its id, or, for notes filed before the link
 * existed, the unlinked note on the same day. So two sessions with one client
 * on one day each have their own note.
 */
fun List<ApiSessionNote>.noteFor(sessionId: Int?, day: String): ApiSessionNote? =
    sessionId?.let { id -> firstOrNull { it.sessionId == id } } ?: firstOrNull { it.sessionId == null && it.sessionDate.take(10) == day }

/** `POST /session-notes` replies with the id and assigned number only. */
@Serializable
data class ApiSessionNoteCreated(
    val id: Int? = null,
    @SerialName("session_number") val sessionNumber: Int,
    @Serializable(with = LenientBoolean::class) val duplicate: Boolean = false
)

@Serializable
data class ApiClinicalAlert(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    @SerialName("patient_name") val patientName: String? = null,
    @SerialName("alert_type") val alertType: String,
    val severity: String,
    val source: String = "",
    val detail: String = "",
    /** One line for the brief, e.g. "Item 9: vários dias. PHQ-9 14." */
    val summary: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("acknowledged_at") val acknowledgedAt: String? = null
) {
    val isCritical get() = severity == "CRITICAL"
}

@Serializable
data class ApiThread(
    val id: Int,
    @SerialName("other_user_id") val otherUserId: Int,
    @SerialName("other_user_name") val otherUserName: String? = null,
    @SerialName("last_message") val lastMessage: String = "",
    @SerialName("created_at") val createdAt: String,
    @SerialName("unread_count") val unreadCount: Int = 0
)

@Serializable
data class ApiThreads(val threads: List<ApiThread>, @SerialName("total_unread") val totalUnread: Int = 0)

@Serializable
data class ApiInviteIssued(
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("invite_expires_at") val inviteExpiresAt: String,
    val name: String? = null,
    val email: String? = null
)

/** A newly created client plus the invitation their therapist has to pass on. */
data class CreatedPatient(val patient: ApiPatient, val inviteCode: String?, val inviteExpiresAt: String?)

// Pre-session brief

@Serializable
data class BriefLastSession(
    val date: String? = null,
    @SerialName("session_number") val sessionNumber: Int? = null,
    val focus: String? = null,
    @SerialName("homework_set") val homeworkSet: String? = null,
    val plan: String? = null,
    @SerialName("risk_level") val riskLevel: String? = null
)

@Serializable
data class BriefReading(val score: Double, val severity: String? = null, val date: String? = null)

@Serializable
data class BriefChange(val delta: Double = 0.0, val direction: String = "unchanged", @Serializable(with = LenientBoolean::class) val notable: Boolean = false)

@Serializable
data class BriefMeasure(
    @SerialName("has_data") @Serializable(with = LenientBoolean::class) val hasData: Boolean = false,
    val latest: BriefReading? = null,
    val previous: BriefReading? = null,
    val change: BriefChange? = null
)

@Serializable
data class BriefConcern(val type: String, val instrument: String = "", val severity: String = "", val detail: String = "",
                        @Serializable(with = LenientBoolean::class) val provisional: Boolean = false)

@Serializable
data class BriefCheckIns(val count: Int = 0, @SerialName("mood_avg") val moodAvg: Double? = null,
                         @SerialName("anxiety_avg") val anxietyAvg: Double? = null, @SerialName("sleep_avg") val sleepAvg: Double? = null,
                         val latest: String? = null)

@Serializable
data class BriefHomeworkItem(val id: Int, val title: String, val category: String? = null, @SerialName("due_date") val dueDate: String? = null)

@Serializable
data class BriefHomework(@SerialName("outstanding_count") val outstandingCount: Int = 0, val outstanding: List<BriefHomeworkItem> = emptyList(),
                         @SerialName("completed_total") val completedTotal: Int = 0)

@Serializable
data class BriefJournalLatest(val date: String? = null, val title: String? = null, val excerpt: String = "")

@Serializable
data class BriefJournal(@SerialName("shared_count") val sharedCount: Int = 0, val latest: BriefJournalLatest? = null)

@Serializable
data class ApiBrief(
    val patient: ApiPatient,
    @SerialName("last_session") val lastSession: BriefLastSession? = null,
    val since: String = "",
    @SerialName("open_alerts") val openAlerts: List<ApiClinicalAlert> = emptyList(),
    val trajectory: List<BriefConcern> = emptyList(),
    val measures: Map<String, BriefMeasure> = emptyMap(),
    @SerialName("check_ins") val checkIns: BriefCheckIns = BriefCheckIns(),
    val homework: BriefHomework = BriefHomework(),
    val journal: BriefJournal = BriefJournal(),
    /** What the client wants to talk about, still open (REA-22). */
    @SerialName("client_topics") val clientTopics: List<ApiSessionTopic> = emptyList()
)

// Plan, professional records, supervision -------------------------------

@Serializable
data class ApiPlan(
    val plan: String = "free",
    val status: String = "active",
    @SerialName("current_period_end") val currentPeriodEnd: String? = null,
    val source: String? = null,
    @SerialName("effective_reason") val effectiveReason: String? = null,
    val features: List<String> = emptyList(),
    @SerialName("free_client_limit") val freeClientLimit: Int? = null
) {
    fun has(feature: String) = feature in features
}

@Serializable
data class ApiCredential(
    val id: Int,
    @SerialName("license_type") val licenseType: String,
    @SerialName("license_number") val licenseNumber: String? = null,
    @SerialName("issuing_body") val issuingBody: String? = null,
    val region: String? = null,
    @SerialName("expires_on") val expiresOn: String? = null,
    val notes: String? = null,
    /** active · renewal_due (≤90 days) · expiring_soon (≤30) · expired — computed by the server. */
    val status: String = "active",
    @SerialName("days_until_expiry") val daysUntilExpiry: Int? = null
)

@Serializable
data class ApiTraining(
    val id: Int,
    val title: String,
    val institution: String? = null,
    @SerialName("training_type") val trainingType: String,
    @SerialName("completed_on") val completedOn: String,
    val hours: Double = 0.0,
    @SerialName("certificate_url") val certificateUrl: String? = null,
    val notes: String? = null
)

@Serializable
data class ApiHours(val total: Double = 0.0, val individual: Double = 0.0, val group: Double = 0.0, val peer: Double = 0.0,
                    @SerialName("session_count") val sessionCount: Int = 0, @SerialName("record_count") val recordCount: Int = 0)

@Serializable
data class ApiCredentialSummary(val total: Int = 0, val expired: List<ApiCredential> = emptyList(),
                                @SerialName("expiring_soon") val expiringSoon: List<ApiCredential> = emptyList(),
                                @SerialName("renewal_due") val renewalDue: List<ApiCredential> = emptyList())

@Serializable
data class ApiProfessionalSummary(
    val year: Int,
    @SerialName("supervision_hours") val supervisionHours: ApiHours = ApiHours(),
    @SerialName("training_hours") val trainingHours: ApiHours = ApiHours(),
    val credentials: ApiCredentialSummary = ApiCredentialSummary()
)

@Serializable
data class ApiSupervisionSession(
    val id: Int,
    @SerialName("supervisor_name") val supervisorName: String,
    @SerialName("supervisor_credentials") val supervisorCredentials: String? = null,
    @SerialName("supervision_type") val supervisionType: String,
    @SerialName("session_date") val sessionDate: String,
    val hours: Double = 1.0,
    val topics: String? = null,
    val notes: String? = null,
    val rating: Int? = null
)

@Serializable
data class ApiSupervisor(
    val id: Int,
    @SerialName("professional_name") val professionalName: String,
    val credentials: String? = null,
    val specialization: String? = null,
    @SerialName("is_online") @Serializable(with = LenientBoolean::class) val isOnline: Boolean = true,
    @SerialName("hourly_rate") val hourlyRate: Double? = null,
    @SerialName("contact_email") val contactEmail: String? = null
)

// Directory & referrals ----------------------------------------------------

@Serializable
data class ApiTherapistProfile(
    @SerialName("therapist_id") val therapistId: Int,
    val name: String = "",
    val headline: String? = null,
    val bio: String? = null,
    @SerialName("years_experience") val yearsExperience: Int? = null,
    val city: String? = null,
    val region: String? = null,
    val country: String? = null,
    @SerialName("offers_in_person") @Serializable(with = LenientBoolean::class) val offersInPerson: Boolean = false,
    @SerialName("offers_online") @Serializable(with = LenientBoolean::class) val offersOnline: Boolean = false,
    @SerialName("accepting_clients") @Serializable(with = LenientBoolean::class) val acceptingClients: Boolean = false,
    @SerialName("offers_supervision") @Serializable(with = LenientBoolean::class) val offersSupervision: Boolean = false,
    @SerialName("is_listed") @Serializable(with = LenientBoolean::class) val isListed: Boolean = false,
    val specialty: List<String> = emptyList(),
    val population: List<String> = emptyList(),
    val language: List<String> = emptyList(),
    val approach: List<String> = emptyList()
)

@Serializable
data class ApiReferral(
    val id: Int,
    val direction: String,
    @SerialName("counterparty_id") val counterpartyId: Int,
    @SerialName("counterparty_name") val counterpartyName: String? = null,
    @SerialName("counterparty_email") val counterpartyEmail: String? = null,
    @SerialName("presenting_issue") val presentingIssue: String? = null,
    val population: String? = null,
    val language: String? = null,
    val city: String? = null,
    val delivery: String = "either",
    val urgency: String = "routine",
    val note: String? = null,
    val status: String = "pending",
    @SerialName("response_note") val responseNote: String? = null,
    @SerialName("responded_at") val respondedAt: String? = null,
    @SerialName("created_at") val createdAt: String
)

// Intervision ---------------------------------------------------------------

@Serializable
data class ApiIntervisionGroup(
    val id: Int,
    val name: String,
    val description: String? = null,
    @SerialName("focus_area") val focusArea: String? = null,
    @SerialName("meeting_schedule") val meetingSchedule: String? = null,
    @SerialName("is_online") @Serializable(with = LenientBoolean::class) val isOnline: Boolean = true,
    @SerialName("max_members") val maxMembers: Int = 10,
    @SerialName("moderator_id") val moderatorId: Int,
    @SerialName("moderator_name") val moderatorName: String? = null,
    @SerialName("meeting_link") val meetingLink: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    /** Present on `/my-groups`: this user's role in the group. */
    val role: String? = null
)

@Serializable
data class ApiGroupMember(val id: Int, @SerialName("user_id") val userId: Int, val role: String = "member",
                          @SerialName("user_name") val userName: String? = null)

@Serializable
data class ApiJoinRequest(val id: Int, @SerialName("user_id") val userId: Int, @SerialName("user_name") val userName: String? = null,
                          val message: String? = null, val status: String = "pending", @SerialName("requested_at") val requestedAt: String? = null)

@Serializable
data class ApiMeeting(val id: Int, val title: String, val agenda: String? = null, @SerialName("meeting_link") val meetingLink: String? = null,
                      @SerialName("scheduled_at") val scheduledAt: String, @SerialName("duration_minutes") val durationMinutes: Int = 60)

@Serializable
data class ApiGroupDetail(
    val id: Int,
    val name: String,
    val description: String? = null,
    @SerialName("focus_area") val focusArea: String? = null,
    @SerialName("meeting_schedule") val meetingSchedule: String? = null,
    @SerialName("is_online") @Serializable(with = LenientBoolean::class) val isOnline: Boolean = true,
    @SerialName("max_members") val maxMembers: Int = 10,
    @SerialName("moderator_id") val moderatorId: Int,
    @SerialName("moderator_name") val moderatorName: String? = null,
    @SerialName("meeting_link") val meetingLink: String? = null,
    val members: List<ApiGroupMember> = emptyList(),
    /** Only sent to the moderator. */
    val requests: List<ApiJoinRequest> = emptyList(),
    val meetings: List<ApiMeeting> = emptyList(),
    @SerialName("my_role") val myRole: String = "member"
)

@Serializable
data class ApiDiscussion(val id: Int, @SerialName("group_id") val groupId: Int, val title: String,
                         @SerialName("created_by") val createdBy: Int, @SerialName("creator_name") val creatorName: String? = null,
                         @SerialName("created_at") val createdAt: String, @SerialName("message_count") val messageCount: Int = 0)

@Serializable
data class ApiDiscussionMessage(val id: Int, @SerialName("user_id") val userId: Int, @SerialName("user_name") val userName: String? = null,
                                val content: String, @SerialName("posted_at") val postedAt: String)

@Serializable
data class ApiCreated(val id: Int, val message: String? = null)

// Goals, feature toggles, community ---------------------------------------

@Serializable
data class ApiGoal(
    val id: Int,
    @SerialName("patient_id") val patientId: Int,
    val title: String,
    val description: String? = null,
    val category: String? = "general",
    @SerialName("due_date") val dueDate: String? = null,
    @Serializable(with = LenientBoolean::class) val completed: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ApiPost(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("group_id") val groupId: Int? = null,
    val title: String,
    val content: String,
    @SerialName("post_type") val postType: String = "question",
    @SerialName("is_anonymous") @Serializable(with = LenientBoolean::class) val isAnonymous: Boolean = false,
    val upvotes: Int = 0,
    val downvotes: Int = 0,
    @SerialName("reply_count") val replyCount: Int = 0,
    @SerialName("accepted_answer_id") val acceptedAnswerId: Int? = null,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("user_vote") val userVote: Int? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ApiReply(
    val id: Int,
    @SerialName("post_id") val postId: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("parent_reply_id") val parentReplyId: Int? = null,
    val content: String,
    val upvotes: Int = 0,
    @SerialName("is_accepted_answer") @Serializable(with = LenientBoolean::class) val isAcceptedAnswer: Boolean = false,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ApiPostDetail(val post: ApiPost, val replies: List<ApiReply> = emptyList())

// Activities a psychologist proposes -----------------------------------------

/** One technique from the server's library, in the language the app asked for. */
@Serializable
data class ApiActivity(
    val id: String,
    val kind: String,
    val name: String,
    val intro: String,
    val followUp: String = "",
    val fields: List<String> = emptyList(),
    /** «Ensaiar uma conversa»: the situation and the replies the client answers. */
    val scenario: String? = null,
    val replies: List<String> = emptyList(),
    /** «Conversar a dois»: the questions the pair takes turns on. */
    val prompts: List<String> = emptyList()
)

@Serializable
data class ApiActivityLibrary(val activities: List<ApiActivity> = emptyList())

@Serializable
data class ApiActivityProposal(val id: Int, @SerialName("activity_id") val activityId: String, val note: String? = null)

/** A questionnaire the psychologist asked for and the client has not answered. [instrument] is phq9, gad7 or wai_sr. */
@Serializable
data class ApiQuestionnaireRequest(val id: Int, val instrument: String)

/** Each open proposal with its text; one whose technique left the library is dropped. */
fun List<ApiActivityProposal>.withText(library: ApiActivityLibrary): List<Pair<ApiActivityProposal, ApiActivity>> =
    mapNotNull { p -> library.activities.firstOrNull { it.id == p.activityId }?.let { p to it } }

/** What goes to the private journal: each answered question above its answer, as on iOS. */
fun activityJournalText(questions: List<String>, answers: List<String>): String =
    questions.indices.mapNotNull { i -> answers.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() }?.let { "${questions[i]}\n$it" } }
        .joinToString("\n\n")

// In-app inbox --------------------------------------------------------------

@Serializable
data class ApiNotification(
    val id: Int,
    val kind: String,
    val title: String,
    val body: String? = null,
    @SerialName("ref_type") val refType: String? = null,
    @SerialName("ref_id") val refId: Int? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("read_at") val readAt: String? = null
)

@Serializable
data class ApiInboxSummary(@SerialName("unread_total") val unreadTotal: Int = 0, @SerialName("by_kind") val byKind: Map<String, Int> = emptyMap()) {
    fun count(vararg kinds: String) = kinds.sumOf { byKind[it] ?: 0 }
}

// Finding supervision (REA-31) ---------------------------------------------------
// Supervisors post open sessions; therapists ask for a place; the supervisor
// decides. Times are ISO 8601 in UTC, money is integer cents, and verification
// is whatever the server says — never something this app sets.

@Serializable
data class ApiSupervisorListing(
    @SerialName("is_published") @Serializable(with = LenientBoolean::class) val isPublished: Boolean = false,
    @SerialName("accepting_supervisees") @Serializable(with = LenientBoolean::class) val acceptingSupervisees: Boolean = true,
    @SerialName("verification_status") val verificationStatus: String = "self_declared",
    @SerialName("published_at") val publishedAt: String? = null,
    val headline: String? = null,
    val city: String? = null,
    @SerialName("consent_version") val consentVersion: String = ""
)

@Serializable
data class ApiSupervisionOffer(
    val id: Int,
    val kind: String,
    val title: String,
    val description: String? = null,
    val topics: List<String> = emptyList(),
    @SerialName("starts_at") val startsAt: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val format: String,
    val location: String? = null,
    val places: Int,
    @SerialName("places_left") val placesLeft: Int,
    @SerialName("price_cents") val priceCents: Int? = null,
    val currency: String = "EUR",
    val status: String = "open",
    val supervisor: Supervisor,
    @SerialName("my_place") val myPlace: Place? = null,
    /** Only on the supervisor's own list. */
    @SerialName("requests_waiting") val requestsWaiting: Int? = null,
    @SerialName("is_past") @Serializable(with = LenientBoolean::class) val isPast: Boolean = false
) {
    @Serializable
    data class Supervisor(
        @SerialName("user_id") val userId: Int,
        val name: String,
        val headline: String? = null,
        val city: String? = null,
        @SerialName("verification_status") val verificationStatus: String = "self_declared",
        @SerialName("accepting_supervisees") @Serializable(with = LenientBoolean::class) val acceptingSupervisees: Boolean = true
    )

    @Serializable
    data class Place(val id: Int, val status: String)

    val isCancelled: Boolean get() = status == "cancelled"
}

@Serializable
data class ApiSupervisionPlaceRequest(
    val id: Int,
    val status: String,
    val note: String? = null,
    @SerialName("requested_at") val requestedAt: String? = null,
    val therapist: Therapist
) {
    @Serializable
    data class Therapist(val name: String, val headline: String? = null, val city: String? = null)
}

@Serializable
data class ApiSupervisionPlaceStatus(val id: Int, val status: String)

// Topics for the next session (REA-22) -------------------------------------------
// The client's words: only the client edits or deletes one; either side marks
// it talked about, which takes it off the brief.

@Serializable
data class ApiSessionTopic(
    val id: Int,
    val text: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("discussed_at") val discussedAt: String? = null
)

@Serializable
data class ApiSessionTopics(val open: List<ApiSessionTopic> = emptyList(), val discussed: List<ApiSessionTopic> = emptyList())

// Resources (Prática → Recursos) ---------------------------------------------

/** A reference a clinician would cite: guidelines, manuals, instruments. */
@Serializable
data class ApiResource(val id: Int, val title: String, val category: String, val author: String? = null,
                       val description: String? = null, val url: String? = null)

@Serializable
data class ApiResearchArticle(val id: String, val title: String? = null, val source: String? = null, val date: String? = null,
                              val summary: String? = null, val category: String? = null, val url: String? = null)

@Serializable
data class ApiConference(val id: Int, val name: String, val location: String, val date: String, val deadline: String? = null,
                         val category: String = "", val url: String? = null)

