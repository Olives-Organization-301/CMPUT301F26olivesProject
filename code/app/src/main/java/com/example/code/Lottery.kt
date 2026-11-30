package com.example.code

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.delay
import java.time.format.DateTimeParseException
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.ChatMessage
import com.example.code.classes.Entrant
import androidx.core.content.edit
import kotlin.time.Duration.Companion.milliseconds
import com.example.code.database.DatabaseEntrants

// Kinds of chat messages
// A Normal Chat Message
// TODO: Create a new ENUM Class in order to stop these global variables from polluting the program
const val MESSAGE_TEXT = "text"
const val LOTTERY_WON = "lottery_won"
const val LOTTERY_LOST = "lottery_lost"
// The entrant confirmed / declined their reservation for a location they won
const val RESERVATION_CONFIRMED = "reservation_confirmed"
const val RESERVATION_DECLINED = "reservation_declined"

/** One result message per won location, or one loss when none were won.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsite The drawn campsite (uses its waiting list and locationWinners)
 * @param now      sentAt for the messages, in milliseconds (a win adds its location index,
 *                 so several wins stay in location order)
 *
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * @return One LOTTERY_WON message per location each entrant won, or one LOTTERY_LOST
 *         message for an entrant who won nothing
 */
internal fun lotteryResultMessages(campsite: Campsite, now: Long): List<ChatMessage> =
    campsite.getWaitingList().distinct().flatMap { entrantID ->
        val locations = campsite.getLocationsWon(entrantID)
        if (locations.isEmpty()) {
            listOf(lotteryMessage(campsite, entrantID, LOTTERY_LOST, -1, now,
                "I'm Sorry, you lost the lottery for ${campsite.getName()}."))
        } else {
            locations.map { location ->
                lotteryMessage(campsite, entrantID, LOTTERY_WON, location, now + location,
                    "Congratulations! You won a place in location ${location + 1} at ${campsite.getName()}. " +
                        "Use the button below to select your dates.")
            }
        }
    }

/**
 * True once registration has closed and the lottery hasn't been drawn yet.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param now The current time, from [lotteryNow]
 * @return True if the campsite's lottery should be drawn now
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun Campsite.isReadyToDraw(now: java.time.LocalDateTime): Boolean =
    getEndDate()?.let { !now.isBefore(it) } == true && !isLotteryDrawn()

/**
 * Listing dates have no offset. Use Alberta's UTC−06:00 from November 2026 even on
 * devices whose time zone database still switches Edmonton back to UTC−07:00.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param now The moment to convert (defaults to right now)
 *
 * Used Opus 5.5 to implement notifications and the lottery
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * @return [now] as a local date-time in Alberta time
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun lotteryNow(now: Instant = Instant.now()): LocalDateTime {
    val zone = if (now.isBefore(Instant.parse("2026-11-01T06:00:00Z"))) {
        ZoneId.of("America/Edmonton")
    } else {
        ZoneOffset.ofHours(-6)
    }
    return LocalDateTime.ofInstant(now, zone)
}

/**
 * A clock for screens that show whether registration is open: holds [lotteryNow] and
 * updates it every second, so the screen changes the moment registration opens or closes.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @return State holding the current Alberta time
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
internal fun registrationClock() = produceState(lotteryNow()) {
    while (true) {
        delay(1_000)
        value = lotteryNow()
    }
}

/**
 * Result of trying to join a waitlist (also used as the registration state):
 * JOINED = allowed / joined, FULL = the waitlist cap is reached, NOT_OPEN = registration
 * hasn't started, CLOSED = registration ended or the lottery was drawn, FAILED = a database error.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
internal enum class WaitlistJoinResult { JOINED, FULL, NOT_OPEN, CLOSED, FAILED }

/**
 * US 02.04.03. Registration includes its opening instant and excludes its closing instant.
 * Both listing types use this check for the entry UI and the join transaction.
 * See [SharedLotteryRepository] for the original Codex prompts.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param start When registration opens (null = open from the start)
 * @param end   When registration closes (null = never closes)
 * @param drawn True if the lottery has already been drawn
 * @param now   The current time, from [lotteryNow]
 * @return JOINED if registration is open, NOT_OPEN before it opens, CLOSED after it closes or once drawn
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun registrationGate(
    start: LocalDateTime?,
    end: LocalDateTime?,
    drawn: Boolean,
    now: LocalDateTime,
): WaitlistJoinResult = when {
    drawn || end?.let { !now.isBefore(it) } == true -> WaitlistJoinResult.CLOSED
    start?.let { now.isBefore(it) } == true -> WaitlistJoinResult.NOT_OPEN
    else -> WaitlistJoinResult.JOINED
}

/**
 * Joining / leaving the waitlist. Unlike [registrationGate], this is allowed BEFORE the lottery
 * opens: that's what the Waiting List is for (the campsite moves to Active Campsites once the
 * lottery starts, see moveToActiveLotteryIfStarted). Still closed once the end date passes or
 * the lottery is drawn. Keep using [registrationGate] for "has the lottery started?" checks.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param start When registration opens (joining before this is still allowed)
 * @param end   When registration closes (null = never closes)
 * @param drawn True if the lottery has already been drawn
 * @param now   The current time, from [lotteryNow]
 * @return JOINED if the entrant can join or leave now, otherwise CLOSED
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun waitlistGate(
    start: LocalDateTime?,
    end: LocalDateTime?,
    drawn: Boolean,
    now: LocalDateTime,
): WaitlistJoinResult = registrationGate(start, end, drawn, now)
    .let { if (it == WaitlistJoinResult.NOT_OPEN) WaitlistJoinResult.JOINED else it }

/**
 * Whether [entrantID] can join this campsite's waitlist right now (checks the dates,
 * whether it was drawn, and the waitlist cap).
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param entrantID The entrant who wants to join
 * @param now       The current time, from [lotteryNow]
 * @return JOINED if they can join (or are already on it), otherwise why not
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun Campsite.waitlistJoinResult(entrantID: String, now: LocalDateTime): WaitlistJoinResult =
    waitlistAdmission(waitlistGate(getStartDate(), getEndDate(), isLotteryDrawn(), now),
        getWaitingList(), waitlistCapacity, entrantID)

/**
 * Applies the waitlist cap on top of a registration check. Someone already on the list
 * always passes, so they aren't locked out when it's full.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param gate      Result of [waitlistGate] / [registrationGate]
 * @param entrants  Who's on the waitlist now
 * @param capacity  The waitlist cap, or null for no cap
 * @param entrantID The entrant who wants to join
 * @return [gate] if it isn't JOINED, FULL if the cap is reached, otherwise JOINED
 */
internal fun waitlistAdmission(
    gate: WaitlistJoinResult,
    entrants: List<String>,
    capacity: Int?,
    entrantID: String,
): WaitlistJoinResult = when {
    gate != WaitlistJoinResult.JOINED -> gate
    entrantID in entrants -> WaitlistJoinResult.JOINED
    capacity != null && entrants.size >= capacity -> WaitlistJoinResult.FULL
    else -> WaitlistJoinResult.JOINED
}

/**
 * Whether the owner may change this campsite's lottery dates and cap. Not allowed once it's
 * drawn or registration has closed. Once anyone has joined, the start date can't move, and
 * the cap can't drop below the number of people already on the waitlist.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param start    New registration start
 * @param end      New registration end (must be after [start] and in the future)
 * @param capacity New waitlist cap, or null for no cap (must be at least 1)
 * @param now      The current time, from [lotteryNow]
 * @return True if the change is allowed
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun Campsite.canEditLottery(start: LocalDateTime, end: LocalDateTime, capacity: Int?, now: LocalDateTime): Boolean =
    !isLotteryDrawn() && getEndDate()?.let { now.isBefore(it) } != false &&
        start.isBefore(end) && now.isBefore(end) &&
        (getWaitingList().isEmpty() || (getStartDate()?.let { start == it } ?: !now.isBefore(start))) &&
        (capacity == null || capacity > 0 && capacity >= getWaitingList().size)

// ---------------------------------------------------------------------------------------------
// Confirming / declining a won location (the two buttons in ReserveDatesDialog)
// ---------------------------------------------------------------------------------------------

/** The entrant's latest decision for [locationIndex] in one conversation:
 *  RESERVATION_CONFIRMED, RESERVATION_DECLINED, or null if they haven't decided yet
 *
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement reservation notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages      One conversation's messages
 * @param locationIndex The location (0 = location 1)
 * @return RESERVATION_CONFIRMED, RESERVATION_DECLINED, or null if they haven't decided
 */
fun reservationStatus(messages: List<ChatMessage>, locationIndex: Int): String? =
    latestReservation(messages, locationIndex)?.type

/** Display name of a campsite location: "Country, Province, City", or "location N" if it has none
 *
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsite      The campsite
 * @param locationIndex The location (0 = location 1)
 * @return The location's display name
 */
fun locationName(campsite: Campsite, locationIndex: Int): String =
    campsite.getCoordinates().getOrNull(locationIndex)?.getLocationText()?.ifBlank { null }
        ?: "location ${locationIndex + 1}"

/** Find latest reservation for message
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages      One conversation's messages
 * @param locationIndex The location (0 = location 1)
 * @return The newest confirm/decline message for that location, or null if there is none
 */
internal fun latestReservation(messages: List<ChatMessage>, locationIndex: Int): ChatMessage? =
    messages.filter {
        it.locationIndex == locationIndex &&
            (it.type == RESERVATION_CONFIRMED || it.type == RESERVATION_DECLINED)
    }.maxByOrNull { it.sentAt }

/**
 * The stay dates saved on a reservation message, as dates. Dates that can't be read are skipped.
 *
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @return The parsed stay dates (empty if the message has none)
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun ChatMessage.reservationDates(): List<LocalDate> =
    stayDates.mapNotNull { date ->
        try { LocalDate.parse(date) } catch (_: DateTimeParseException) { null }
    }

/**
 * True once every confirmed location in this conversation has all of its stay dates in the
 * past, so the campsite can move from Reserved to Past Campsites.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages One conversation's messages
 * @param today    Today's date
 * @return False if nothing is confirmed, or any stay date is today or later (or unreadable)
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun reservationHasEnded(messages: List<ChatMessage>, today: LocalDate): Boolean {
    val confirmed = messages.filter { it.locationIndex >= 0 }
        .map { it.locationIndex }.distinct().mapNotNull { latestReservation(messages, it) }
        .filter { it.type == RESERVATION_CONFIRMED }
    return confirmed.isNotEmpty() && confirmed.all { message ->
        val dates = message.reservationDates()
        dates.isNotEmpty() && dates.size == message.stayDates.size && dates.all { it.isBefore(today) }
    }
}

/** Reconciles expired stays while the entrant is signed in, including after a relaunch.
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * Every 30 seconds, moves each finished reservation from Reserved to Past Campsites with
 * [DatabaseEntrants.archiveReservation]. Does nothing unless an entrant is logged in.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState The app state (the logged-in entrant and their messages)
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
internal fun ReservationHistoryEffect(appState: AppState) {
    val entrantID = appState.userID
    if (appState.role != "entrant" || entrantID.isNullOrBlank()) return
    val entrant = appState.entrants.entrants.firstOrNull { it.getUserID() == entrantID } ?: return
    val conversations = appState.chat.messages
        .filter { it.entrantID == entrantID && it.type in listOf(RESERVATION_CONFIRMED, RESERVATION_DECLINED) }
        .groupBy { it.campsiteID }
    LaunchedEffect(entrant, conversations) {
        while (true) {
            val today = LocalDate.now()
            entrant.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty().toList().forEach { id ->
                val messages = conversations[id].orEmpty()
                if (reservationHasEnded(messages, today)) {
                    val revision = messages.filter { it.type == RESERVATION_CONFIRMED }.maxOf { it.sentAt }
                    appState.entrants.archiveReservation(entrant, id, revision)
                }
            }
            delay(30_000.milliseconds)
        }
    }
}


/**
 * Reserves the chosen dates at one won location: builds the RESERVATION_CONFIRMED message
 * and saves it with [DatabaseEntrants.confirmStay], which also moves the campsite to
 * Reserved Campsites.
 *
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState          The app state
 * @param campsite          The campsite being reserved
 * @param entrant           The entrant reserving
 * @param locationIndex     The location they won (0 = location 1)
 * @param dates             The days they picked (duplicates are dropped, stored in order)
 * @param acknowledgedRules The campsite rules they agreed to
 * @param onComplete        Called with true if the reservation was saved
 */
@RequiresApi(Build.VERSION_CODES.O)
fun confirmReservation(
    appState: AppState,
    campsite: Campsite,
    entrant: Entrant,
    locationIndex: Int,
    dates: List<LocalDate>,
    acknowledgedRules: List<String>,
    onComplete: (Boolean) -> Unit
) {
    val storedDates = dates.distinct().sorted().map(LocalDate::toString)
    val message = lotteryMessage(
        campsite, entrant.getUserID(), RESERVATION_CONFIRMED, locationIndex,
        System.currentTimeMillis(), "You reserved spots for location ${locationIndex + 1} for ${campsite.getName()}"
    ).copy(stayDates = storedDates)
    appState.entrants.confirmStay(entrant, message, acknowledgedRules, onComplete)
}

/** "Decline reservation": sends the automated "You declined..." message (which also becomes a
 *  phone notification through LotteryNotificationEffect), which locks that location's Select
 *  Dates button. Then fixes the entrant's lists:
 *  - another location here is confirmed -> stays in Reserved Campsites
 *  - other locations are still undecided -> stays in (or goes back to) Active Campsites
 *  - nothing left to reserve -> removed from their lists
 * Used Opus 5.5 to implement notifications
 * Convo: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
 * Prompt: "Can you implement lottery notifications?"
 * Date: Nov 22, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState      The app state
 * @param campsite      The campsite
 * @param entrant       The entrant, or null if not loaded (then only the message is sent)
 * @param entrantID     The entrant's ID
 * @param locationIndex The location they declined (0 = location 1)
 */
fun declineReservation(
    appState: AppState,
    campsite: Campsite,
    entrant: Entrant?,
    entrantID: String,
    locationIndex: Int
) {
    val campsiteID = campsite.campsiteID
    appState.chat.addMessage(
        lotteryMessage(campsite, entrantID, RESERVATION_DECLINED, locationIndex,
            System.currentTimeMillis(),
            "You declined a reservation for ${campsite.getName()} in ${locationName(campsite, locationIndex)}")
    )
    if (entrant == null) return

    /**
     * [messages] - get messages between campsite and entrant
     * [statuses] - check how user has reserved the locations a campsite has gotten
     * [lists] - get the entrant's campsites
     * [inList] - if entrant's in the campsite
     */
    val messages = appState.chat.conversation(campsiteID, entrantID)
    val statuses = messages
        .filter { it.type == LOTTERY_WON && it.locationIndex >= 0 }
        .map { it.locationIndex }
        .distinct()
        .map { reservationStatus(messages, it) }
    val lists = entrant.getCampsiteLists()
    val inList = { key: String -> lists[key]?.contains(campsiteID) == true }

    // Handle Firebase operations when declining a reservation
    when {
        // Do not change if there was already a confirmed reservation
        RESERVATION_CONFIRMED in statuses -> {}
        // If one status has been reserved but you didn't move it
        null in statuses -> if (inList(RESERVED_CAMPSITES)) {
            appState.entrants.moveEntrantCampsite(entrant, RESERVED_CAMPSITES, ACTIVE_CAMPSITES, campsiteID)
        }
        // Remove campsite if we declined every reservation
        else -> listOf(ACTIVE_CAMPSITES, WAITING_LIST, RESERVED_CAMPSITES)
            .filter(inList)
            .forEach { appState.entrants.removeEntrantCampsite(entrant, it, campsiteID) }
    }
}

/** Build a cancellation for each location whose latest saved decision is confirmed.
 * The caller supplies messages read from Firestore's server, then commits these messages and
 * the entrant's Reserved Campsites update in one transaction. [campsite] is optional because
 * the location name can fall back to the confirmed message while the listing is loading.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages One conversation's messages, read from the server
 * @param campsite The campsite, or null if it isn't loaded yet
 * @param now      The earliest sentAt to use (always after the newest existing message)
 * @return One RESERVATION_DECLINED (cancellation) message per confirmed location, with
 *         blank IDs; empty if nothing is confirmed
 */
internal fun reservationCancellationMessages(
    messages: List<ChatMessage>,
    campsite: Campsite?,
    now: Long = System.currentTimeMillis(),
): List<ChatMessage> {
    val firstSentAt = maxOf(now, (messages.maxOfOrNull { it.sentAt } ?: 0L) + 1)
    return messages.map { it.locationIndex }
        .filter { it >= 0 }
        .distinct()
        .mapNotNull { latestReservation(messages, it) }
        .filter { it.type == RESERVATION_CONFIRMED }
        .mapIndexed { index, confirmed ->
            val location = campsite?.let { locationName(it, confirmed.locationIndex) }
                ?: "location ${confirmed.locationIndex + 1}"
            confirmed.copy(
                messageID = "", // The transaction supplies the Firestore document ID.
                type = RESERVATION_DECLINED,
                text = "You cancelled your reservation for ${confirmed.campsiteName} in $location",
                automated = true,
                fromOwner = true,
                stayDates = emptyList(),
                rulesAcknowledged = false,
                sentAt = firstSentAt + index
            )
        }
}

/**
 * Builds an automated message from [campsite] to an entrant (shown as coming from the
 * campsite, not a person).
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsite      The campsite sending it
 * @param entrantID     The entrant receiving it
 * @param type          LOTTERY_WON, LOTTERY_LOST, RESERVATION_CONFIRMED or RESERVATION_DECLINED
 * @param locationIndex The location it's about (0 = location 1), or -1 for none
 * @param sentAt        When it was sent, in milliseconds
 * @param text          The message text
 * @return The message (its ID is filled in when it's saved)
 */
private fun lotteryMessage(
    campsite: Campsite,
    entrantID: String,
    type: String,
    locationIndex: Int,
    sentAt: Long,
    text: String
) = ChatMessage(
    campsiteID = campsite.campsiteID,
    campsiteName = campsite.getName(),
    sender = campsite.getName(),
    text = text,
    fromOwner = true,
    entrantID = entrantID,
    ownerID = campsite.getOwnerID(),
    automated = true,
    type = type,
    locationIndex = locationIndex,
    sentAt = sentAt
)


// ---------------------------------------------------------------------------------------------
// Lottery result notifications
// ---------------------------------------------------------------------------------------------
/* Shows a phone notification when the logged-in entrant receives a lottery result
 * (the automated LOTTERY_WON / LOTTERY_LOST messages sent above), or confirms / declines a
 * reservation (RESERVATION_CONFIRMED / RESERVATION_DECLINED).
 *
 * DatabaseChat already listens to the "messages" collection in real time, so this watches that
 * list. A result for the current entrant that hasn't been handled yet becomes a notification,
 * if the entrant opted in (Edit User Profile > "Opt in to notifications") and the phone allows
 * this app to notify. Handled message IDs are kept in SharedPreferences so the same result isn't
 * shown again every time the app opens.
 *
 * The app never asks for notification permission by itself; the profile settings do that
 * (see requestNotificationPermission).
 *
 * Limitation: only works while the app is running (open or in recent apps). Notifying a closed
 * app needs Firebase Cloud Messaging plus a server
 */

/**
 * Const variables that handle lottery results, entrant notification preferences
 * and whether they already got their notification
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 */
private const val CHANNEL_ID = "lottery_results"
private const val PREFS = "lottery_notifications"
private const val KEY_HANDLED = "handled_message_ids"

/** Put once at the top of the app (MainActivity). Re-checks for new lottery results whenever
 *  someone logs in/out or the messages change.
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState The app state (who's logged in, and the chat messages to watch)
 */
@Composable
fun LotteryNotificationEffect(appState: AppState) {
    val context = LocalContext.current.applicationContext
    // The launch effect that handles sending notifications after it was allowed
    LaunchedEffect(Unit) {
        createLotteryChannel(context)
        snapshotFlow { Triple(appState.role, appState.userID, lotteryResultsFor(appState).size) }
            .collect { notifyLotteryResults(context, appState) }
    }
}

/** Posts a notification for each lottery result the logged-in entrant hasn't been told about.
 *  Also call this right after notifications get turned on, so waiting results show up.
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param context  Context used to post the notifications and read SharedPreferences
 * @param appState The app state (the logged-in entrant and their messages)
 */
fun notifyLotteryResults(context: Context, appState: AppState) {
    val userID = appState.userID ?: return
    if (appState.role != "entrant" || lotteryResultsFor(appState).isEmpty()) return

    appState.entrants.searchEntrants(userID) { entrant ->
        if (entrant == null || appState.userID != userID) return@searchEntrants
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val handled = prefs.getStringSet(KEY_HANDLED, emptySet()).orEmpty().toMutableSet()
        val fresh = lotteryResultsFor(appState)
            .filter { it.messageID.isNotBlank() && it.messageID !in handled }
            .sortedBy { it.sentAt }

        when {
            fresh.isEmpty() -> return@searchEntrants
            // Opted out: mark them handled, so opting in later doesn't dump old results
            !entrant.wantsNotifications -> {}
            // Opted in but the phone blocks it: leave them for when it's allowed
            !hasNotificationPermission(context) -> return@searchEntrants
            else -> fresh.forEach { showLotteryNotification(context, it) }
        }
        handled += fresh.map { it.messageID }
        prefs.edit { putStringSet(KEY_HANDLED, handled) }
    }
}

/** Lottery results addressed to the logged-in entrant (empty if no entrant is logged in)
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState The app state (the logged-in user and the chat messages)
 * @return The automated lottery and reservation messages sent to that entrant
 */
private fun lotteryResultsFor(appState: AppState): List<ChatMessage> {
    val userID = appState.userID ?: return emptyList()
    if (appState.role != "entrant") return emptyList()
    return appState.chat.messages.filter {
        it.automated && it.entrantID == userID &&
            (it.type == LOTTERY_WON || it.type == LOTTERY_LOST ||
                it.type == RESERVATION_CONFIRMED || it.type == RESERVATION_DECLINED)
    }
}

/** True if the phone lets this app show notifications
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param context App Context
 * @return True if notifications are allowed (and, on Android 13+, the permission was granted)
 */
fun hasNotificationPermission(context: Context): Boolean {
    // Check if they have notifications
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) return false
    // Return true if they have notifications
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

/** Asks the phone to allow notifications. Called from the profile settings only.
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 *  Android 13+: shows the system "Allow notifications?" prompt through [launcher].
 *  Older Android (or the prompt was already declined): opens this app's notification settings.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 *  @param context      App context
 *  @param launcher     from rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())
 *  @param alreadyAsked True if the system prompt was already shown; opens the app's
 *                      notification settings instead of asking again
 */
fun requestNotificationPermission(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<String>,
    alreadyAsked: Boolean = false
) {
    // The if statements are used for version checking
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !alreadyAsked &&
        // Give the Phone Emulator permission to notify
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) {
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        // Give the Phone Emulator permission to notify
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** Notification channel for lottery results (required on Android 8+; safe to call repeatedly)
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 * @param context Global app Context
 */
private fun createLotteryChannel(context: Context) {
    // Create a channel to handle which lottery channels you have gotten or not
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val channel = NotificationChannel(
        CHANNEL_ID,
        "Lottery results",
        NotificationManager.IMPORTANCE_HIGH
    ).apply { description = "Tells you when a campsite lottery you entered has been drawn" }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

/** Shows one lottery result. Tapping it opens the app.
 *  Only called after hasNotificationPermission() passes, hence the lint suppression.
 *  @param context global app context
 *  @param message message contents
 * Prompt: "How do I deal with sending notifications to the phone emulator?"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/9c41f27c-83b1-4829-a2cc-41cecd741c16
 * Date: Nov 23, 2026
 */
@SuppressLint("MissingPermission") // Suppress notifications if you've opted out
private fun showLotteryNotification(context: Context, message: ChatMessage) {
    // Message to send in phone emulator notification
    val title = when (message.type) {
        LOTTERY_WON -> "You won the lottery for ${message.campsiteName}!"
        RESERVATION_CONFIRMED -> "Reservation confirmed for ${message.campsiteName}"
        RESERVATION_DECLINED -> "Reservation declined for ${message.campsiteName}"
        else -> "Lottery results for ${message.campsiteName}"
    }

    // Open the emulator and start sending notification if there's permission
    val openApp = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Build the UI for notification (Builds the UI)
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(message.text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message.text))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .build()

    try {
        // Each message gets its own notification (several wins = several notifications)
        // Send a notification
        NotificationManagerCompat.from(context).notify(message.messageID.hashCode(), notification)
    } catch (e: SecurityException) {
        // No notification if they reject
        android.util.Log.e("Notifications", "notification permission missing", e)
    }
}
