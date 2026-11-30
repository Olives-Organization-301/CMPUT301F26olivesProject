package com.example.code.classes

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.code.RESERVATION_CONFIRMED
import com.example.code.lotteryNow
import com.example.code.registrationGate
import com.example.code.waitlistAdmission
import com.example.code.waitlistGate
import java.time.LocalDateTime

/**
 * One lottery covering several campsites (possibly from different owners). Entrants join
 * once; each winner then books one campsite and location. Stored in the "lotteries" collection.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property id                   The lottery's document ID
 * @property ownerID              The coordinating owner (owns the first campsite)
 * @property campsiteIDs          The campsites in the lottery; the first one is the anchor
 * @property opens                When registration opens
 * @property closes               When registration closes (the draw happens after this)
 * @property capacity             Waitlist cap, or null for no cap
 * @property winnerCount          How many entrants win
 * @property entrants             Everyone on the waitlist
 * @property winners              Who won (empty until drawn)
 * @property drawn                True once the lottery has been drawn
 * @property bookings             entrantID -> their booking or decline
 * @property notificationsPending True while result messages are still being delivered
 * @property ownerIDs             Every owner with a campsite in the lottery
 */
internal data class SharedLottery(
    val id: String,
    val ownerID: String,
    val campsiteIDs: List<String>,
    val opens: LocalDateTime,
    val closes: LocalDateTime,
    val capacity: Int?,
    val winnerCount: Int,
    val entrants: List<String>,
    val winners: List<String>,
    val drawn: Boolean,
    val bookings: Map<String, SharedLotteryBooking>,
    val notificationsPending: Boolean = false,
    val ownerIDs: List<String> = listOf(ownerID),
) {
    val anchorID: String get() = campsiteIDs.first()

    /**
     * Whether registration is open, using [registrationGate].
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param now The current time, from [lotteryNow]
     * @return JOINED if open, NOT_OPEN before it opens, CLOSED after it closes or once drawn
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun gate(now: LocalDateTime) = registrationGate(opens, closes, drawn, now)

    /** Joining / leaving: also allowed before the lottery opens (waiting list), see [waitlistGate]
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param now The current time, from [lotteryNow]
     * @return JOINED if entrants can join or leave now, otherwise CLOSED
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun entryGate(now: LocalDateTime) = waitlistGate(opens, closes, drawn, now)

    /**
     * Whether [entrantID] can join right now (dates, drawn, and the waitlist cap).
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrantID The entrant who wants to join
     * @param now       The current time, from [lotteryNow]
     * @return JOINED if they can (or already have), otherwise why not
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun admission(entrantID: String, now: LocalDateTime) =
        waitlistAdmission(entryGate(now), entrants, capacity, entrantID)

    /**
     * Days already taken at one campsite location by confirmed bookings.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param campsiteID The campsite
     * @param location   The location (0 = location 1)
     * @return The booked days, as "yyyy-MM-dd" strings
     */
    fun bookedDates(campsiteID: String, location: Int): Set<String> = bookings.values
        .filter { it.campsiteID == campsiteID && it.location == location && it.status == RESERVATION_CONFIRMED }
        .flatMap { it.dates }.toSet()

    /**
     * Whether a winner may book these dates: the lottery is drawn, they won and haven't booked
     * or declined yet, the campsite is in the lottery, and none of the days are taken.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrantID  The winner
     * @param campsiteID The campsite they want
     * @param location   The location they want (0 = location 1)
     * @param dates      The days they want, as "yyyy-MM-dd" strings
     * @return True if the booking is allowed
     */
    fun canBook(entrantID: String, campsiteID: String, location: Int, dates: List<String>): Boolean =
        drawn && entrantID in winners && entrantID !in bookings && campsiteID in campsiteIDs &&
            location >= 0 && dates.isNotEmpty() && dates.none { it in bookedDates(campsiteID, location) }
}
