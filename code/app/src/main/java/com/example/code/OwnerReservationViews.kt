package com.example.code

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.code.classes.ChatMessage
import java.time.LocalDate

/** # Owner Reservation Views
 * Implementation of US 02.06.01, US 02.07.01, US 02.07.03, and US 02.08.01.
 * Prototype was gained from a Conversation with Android Studio's agent.
 * Prompt: "Add owner views for booked dates and active/cancelled reservations, with reservation rejection."
 */

/** Latest reservation decision per campsite, entrant, and location.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages Chat messages to look through (any campsites and entrants)
 * @return The newest confirm/decline message for each (campsite, entrant, location)
 */
internal fun ownerReservationDecisions(messages: List<ChatMessage>): List<ChatMessage> =
    messages.filter { it.locationIndex >= 0 && it.type in setOf(RESERVATION_CONFIRMED, RESERVATION_DECLINED) }
        .groupBy { Triple(it.campsiteID, it.entrantID, it.locationIndex) }
        .values.mapNotNull { decisions -> decisions.maxByOrNull { it.sentAt } }

/**
 * Lists the owner's latest confirmed reservations across their campsites. A reservation
 * is past when all its booked dates have ended. Today is still active.
 *
 * Codex prompt: "so for campsite owner, when list is clicked, I want there to be options
 * for past reservations and active reservations"
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages Chat messages to look through
 * @param ownerID  The owner whose reservations to list
 * @param today    Today's date
 * @param past     True for past reservations, false for active ones
 * @return The confirmed reservations, latest stay date first
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun ownerReservationList(
    messages: List<ChatMessage>,
    ownerID: String,
    today: LocalDate,
    past: Boolean,
): List<ChatMessage> =
    ownerReservationDecisions(messages.filter { it.ownerID == ownerID })
        .filter { it.type == RESERVATION_CONFIRMED }
        .filter { reservationHasEnded(listOf(it), today) == past }
        .sortedByDescending { it.reservationDates().maxOrNull() }

/** Unique booked date strings from confirmed reservations.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages Chat messages to look through (filter to one campsite first for its dates)
 * @return The booked days as sorted "yyyy-MM-dd" strings, without duplicates
 */
internal fun ownerBookedDates(messages: List<ChatMessage>): List<String> =
    ownerReservationDecisions(messages)
        .filter { it.type == RESERVATION_CONFIRMED }
        .flatMap { it.stayDates }
        .distinct()
        .sorted()
