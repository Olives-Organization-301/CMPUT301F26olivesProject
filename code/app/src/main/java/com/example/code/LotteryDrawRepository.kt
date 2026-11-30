package com.example.code

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.ChatMessage
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import java.security.MessageDigest
import java.time.LocalDateTime
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.random.Random
import com.example.code.classes.SharedLottery
import com.example.code.classes.LotteryDrawTarget
import com.example.code.classes.Delivery

/** All participating owners may process a shared draw; entrants may process one they entered.
 * Codex prompts: "work on 2.04.08" and "check it correct if it works properly we are going to present with all devices online".
 *
 * Finds the lotteries this user should help draw: ones whose registration has closed but
 * aren't drawn yet, or ones that were drawn but whose results haven't all been delivered.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param userID    The logged-in user
 * @param owner     True if they're a campsite owner (owners process their own listings,
 *                  entrants process lotteries they entered)
 * @param now       The current time, from [lotteryNow]
 * @param campsites Every loaded campsite
 * @param lotteries Every loaded shared lottery
 * @return The solo targets first, then the shared ones
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun dueLotteryTargets(
    userID: String,
    owner: Boolean,
    now: LocalDateTime,
    campsites: List<Campsite>,
    lotteries: List<SharedLottery>,
): List<LotteryDrawTarget> {
    val solo = campsites.filter {
        it.sharedLotteryID == null && (it.lotteryNotificationsPending || it.isReadyToDraw(now)) &&
            if (owner) it.getOwnerID() == userID else it.entrantInList(userID)
    }.map { LotteryDrawTarget(it.campsiteID, shared = false) }
    val shared = lotteries.filter {
        (it.notificationsPending || !it.drawn && !now.isBefore(it.closes)) &&
            if (owner) userID in it.ownerIDs else userID in it.entrants
    }.map { LotteryDrawTarget(it.id, shared = true) }
    return solo + shared
}

/** US 02.05.01. Codex prompt: "work on it so that it does not need to have a paid plan, just something that works"
 *
 * While the app is in the foreground, checks every 15 seconds for lotteries that are due
 * (see [dueLotteryTargets]) and draws them / delivers their results. A failed target is
 * logged and retried on the next check. Does nothing unless an owner or entrant is logged in.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState  The app state (the logged-in user and the loaded listings)
 * @param lifecycle The screen's lifecycle; checks pause while the app is in the background
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
internal fun ForegroundLotteryDrawEffect(appState: AppState, lifecycle: Lifecycle) {
    val userID = appState.userID ?: return
    val role = appState.role
    if (role != "owner" && role != "entrant") return
    LaunchedEffect(appState, lifecycle, userID, role) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val database = appState.campsites
                val targets = dueLotteryTargets(
                    userID, role == "owner", lotteryNow(), database.campsites, database.sharedLotteries.all()
                )
                for (target in targets) {
                    try {
                        database.lotteryDraws.process(target, userID, role == "owner")
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.w("LotteryDraw", "Could not process ${target.id}; will retry", error)
                    }
                }
                delay(15_000)
            }
        }
    }
}

/**
 * Picks this shared lottery's winners at random from its entrants.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param now    The current time, from [lotteryNow]
 * @param random Source of randomness (tests can pass a seeded one)
 * @return Up to winnerCount winners, or null if it's already drawn or registration hasn't closed
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun SharedLottery.drawWinners(now: LocalDateTime, random: Random = Random.Default): List<String>? {
    if (drawn || now.isBefore(closes)) return null
    return entrants.distinct().shuffled(random).take(winnerCount.coerceAtLeast(0))
}

/**
 * Builds the automated result message for every entrant of a shared lottery.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param lottery  The shared lottery
 * @param name     The lottery's display name (shown as the sender)
 * @param entrants Everyone who entered
 * @param winners  Who won
 * @param drawnAt  When it was drawn, in milliseconds (used as every message's sentAt)
 * @return One LOTTERY_WON or LOTTERY_LOST message per entrant, sent from its anchor campsite
 */
internal fun sharedLotteryMessages(
    lottery: SharedLottery,
    name: String,
    entrants: List<String>,
    winners: List<String>,
    drawnAt: Long,
): List<ChatMessage> {
    val winning = winners.toSet()
    return entrants.distinct().map { entrant ->
        val won = entrant in winning
        ChatMessage(
            campsiteID = lottery.anchorID, campsiteName = name, sender = name,
            fromOwner = true, entrantID = entrant, ownerID = lottery.ownerID,
            automated = true, type = if (won) LOTTERY_WON else LOTTERY_LOST,
            text = if (won) "You won a place in a shared lottery. Choose one campsite and your stay dates."
                else "You were not selected in the lottery for $name.",
            lotteryID = lottery.id, sentAt = drawnAt
        )
    }
}

/** Stable across devices and compatible with result IDs from the earlier Cloud Function.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param message The result message
 * @param drawnAt When the lottery was drawn, in milliseconds
 * @return "lottery-" + a SHA-256 hash of the listing, draw time, entrant and location, so
 *         every device builds the same ID for the same result
 */
internal fun lotteryResultMessageID(message: ChatMessage, drawnAt: Long): String {
    val listing = message.lotteryID.takeIf { it.isNotBlank() }?.let { "shared/$it" } ?: message.campsiteID
    val key = JSONArray(listOf(listing, drawnAt, message.entrantID, message.locationIndex))
        .toString().replace("\\/", "/")
    val hash = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
    return "lottery-" + hash.joinToString("") { "%02x".format(it) }
}

/**
 * Uses Firestore transactions and the existing result outbox. Every client rechecks the
 * live listing at close. A committed draw survives a restart, and stable message IDs
 * allow delivery to resume without sending duplicate results.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param db            The Firestore instance
 * @param parseCampsite Turns a campsite document into a [Campsite] (the Boolean says whether
 *                      one-time legacy fixes may be written; always false here)
 * @param parseShared   Turns a "lotteries" document into a [SharedLottery]
 */
@RequiresApi(Build.VERSION_CODES.O)
internal class LotteryDrawRepository(
    private val db: FirebaseFirestore,
    private val parseCampsite: (DocumentSnapshot, Boolean) -> Campsite?,
    private val parseShared: (DocumentSnapshot) -> SharedLottery?,
) {
    /**
     * Draws one lottery (if it's due) and delivers its results.
     * 1. A transaction re-reads the listing. If it was already drawn but its results are still
     *    pending, the same results are rebuilt from the saved winners; otherwise it draws now and
     *    saves the winners, the entrant list, and lotteryNotificationsPending.
     * 2. Messages are written in batches of 40 with stable IDs, so a retry never duplicates them.
     * 3. Once everything is delivered, lotteryNotificationsPending is cleared.
     * Several devices can run this at once safely; only one draw is ever committed.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param target The lottery to process
     * @param userID The logged-in user (must be its owner or one of its entrants)
     * @param owner  True if the user is a campsite owner
     * @throws Exception if a transaction fails (the caller retries later)
     */
    suspend fun process(target: LotteryDrawTarget, userID: String, owner: Boolean) {
        val ref = db.collection(if (target.shared) "lotteries" else "campsites").document(target.id)
        val delivery = db.runTransaction { tx ->
            val doc = tx.get(ref)
            val pending = doc.getBoolean("lotteryNotificationsPending") == true
            val frozen = doc.entrantIDs("lotteryDrawEntrants")
            val now = lotteryNow()
            val drawnAt = (doc.get("lotteryDrawnAt") as? Number)?.toLong()
            if (pending && drawnAt == null) return@runTransaction null

            if (target.shared) {
                val lottery = parseShared(doc) ?: return@runTransaction null
                if (!authorized(userID, owner, lottery.ownerID, lottery.entrants, frozen) &&
                    !(owner && userID in lottery.ownerIDs)) return@runTransaction null
                val name = doc.getString("name") ?: "Shared lottery"
                if (pending && drawnAt != null) {
                    Delivery(drawnAt, sharedLotteryMessages(lottery, name, frozen, lottery.winners, drawnAt))
                } else {
                    val winners = lottery.drawWinners(now) ?: return@runTransaction null
                    val sentAt = System.currentTimeMillis()
                    val entrants = lottery.entrants.distinct()
                    tx.update(ref, mapOf(
                        "finalList" to winners,
                        "lotteryDrawnAt" to sentAt,
                        "lotteryDrawEntrants" to entrants,
                        "lotteryNotificationsPending" to entrants.isNotEmpty()
                    ))
                    Delivery(sentAt, sharedLotteryMessages(lottery, name, entrants, winners, sentAt))
                }
            } else {
                val site = parseCampsite(doc, false) ?: return@runTransaction null
                if (site.sharedLotteryID != null ||
                    !authorized(userID, owner, site.getOwnerID(), site.getWaitingList(), frozen)) {
                    return@runTransaction null
                }
                if (pending && drawnAt != null) {
                    site.setWaitingList(frozen)
                    Delivery(drawnAt, lotteryResultMessages(site, drawnAt))
                } else {
                    if (!site.isReadyToDraw(now)) return@runTransaction null
                    site.generateFinalList()
                    val sentAt = requireNotNull(site.lotteryDrawnAt)
                    val entrants = site.getWaitingList()
                    tx.update(ref, mapOf(
                        "finalList" to site.getFinalList(),
                        "locationWinners" to site.getLocationWinners(),
                        "lotteryDrawnAt" to sentAt,
                        "lotteryDrawEntrants" to entrants,
                        "lotteryNotificationsPending" to entrants.isNotEmpty()
                    ))
                    Delivery(sentAt, lotteryResultMessages(site, sentAt))
                }
            }
        }.awaitDraw() ?: return

        if (delivery.messages.isEmpty()) return
        for (batch in delivery.messages.chunked(40)) {
            if (!deliverBatch(ref, delivery.drawnAt, batch)) return
        }
        db.runTransaction { tx ->
            if (tx.get(ref).pendingDraw(delivery.drawnAt)) {
                tx.update(ref, mapOf(
                    "lotteryNotificationsPending" to false,
                    "lotteryDrawEntrants" to emptyList<String>()
                ))
            }
        }.awaitDraw()
    }

    /**
     * Writes one batch of result messages, as long as this draw's results are still pending.
     * For shared lotteries, losers also have the anchor campsite removed from their Active
     * Campsites and Waiting List.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param ref     The lottery's document (campsite or shared lottery)
     * @param drawnAt When it was drawn, in milliseconds
     * @param batch   The messages to write (at most 40)
     * @return False if the draw is no longer pending (already delivered by someone else)
     */
    private suspend fun deliverBatch(ref: DocumentReference, drawnAt: Long, batch: List<ChatMessage>): Boolean =
        db.runTransaction { tx ->
            if (!tx.get(ref).pendingDraw(drawnAt)) return@runTransaction false
            val losses = batch.filter { it.type == LOTTERY_LOST && it.lotteryID.isNotBlank() }
                .map { db.collection("Entrants").document(it.entrantID) to it.campsiteID }
                .filter { (profile, _) -> tx.get(profile).exists() }
            for ((profile, anchor) in losses) {
                tx.update(profile,
                    FieldPath.of("campsiteLists", ACTIVE_CAMPSITES), FieldValue.arrayRemove(anchor),
                    FieldPath.of("campsiteLists", WAITING_LIST), FieldValue.arrayRemove(anchor)
                )
            }
            for (message in batch) {
                val id = lotteryResultMessageID(message, drawnAt)
                tx.set(db.collection("messages").document(id), message.copy(messageID = id))
            }
            true
        }.awaitDraw()

    /**
     * True if this listing still has undelivered results for the draw at [drawnAt].
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param drawnAt When the draw happened, in milliseconds
     */
    private fun DocumentSnapshot.pendingDraw(drawnAt: Long) =
        getBoolean("lotteryNotificationsPending") == true && (get("lotteryDrawnAt") as? Number)?.toLong() == drawnAt

    /**
     * Reads a list of entrant IDs from this document.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param field The field name, e.g. "lotteryDrawEntrants"
     * @return The IDs (empty if the field is missing)
     */
    private fun DocumentSnapshot.entrantIDs(field: String) =
        (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

    /**
     * Whether this user may process the lottery: its owner, or one of its entrants (including
     * the entrant list saved when it was drawn).
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param userID   The logged-in user
     * @param owner    True if the user is a campsite owner
     * @param ownerID  The listing's owner
     * @param entrants The current entrants
     * @param frozen   The entrants saved at draw time
     * @return True if they're allowed
     */
    private fun authorized(userID: String, owner: Boolean, ownerID: String, entrants: List<String>, frozen: List<String>) =
        if (owner) userID == ownerID else userID in entrants || userID in frozen
}

/**
 * Suspends until this Firebase Task finishes.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @return The Task's result
 * @throws Exception the Task's error if it failed
 */
private suspend fun <T> Task<T>.awaitDraw(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { result ->
        if (result.isSuccessful) continuation.resume(result.result)
        else continuation.resumeWithException(result.exception ?: CancellationException("Lottery transaction cancelled"))
    }
}
