package com.example.code.database

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.example.code.MESSAGE_TEXT

/** # Database Chat
 *  Implementation of US 02.12.01: Campsite owner messaging a user who is reserving their campsite.
 *
 *  Prototype was gained from a Conversation with Android Studio's agent
 *  Prompt: "Create a Firestore database class for real-time chat message synchronization"
 *
 * Every message lives in the flat "messages" collection; a conversation is all the messages
 * with the same campsiteID and entrantID. A snapshot listener keeps [messages] in sync.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param db The Firestore instance (tests can pass their own)
 */
class DatabaseChat(private val db: FirebaseFirestore = Firebase.firestore) {
    private val messagesRef = db.collection("messages")
    private val _messages = mutableStateListOf<ChatMessage>()

    val messages: List<ChatMessage> get() = _messages

    init {
        // Real-time listener syncing all chat messages from Firestore
        messagesRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "chat listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.mapNotNull { doc -> parseMessage(doc) }
            _messages.clear()
            _messages.addAll(list)
        }
    }

    /**
     * Builds a ChatMessage from a Firestore document, field by field.
     * toObject() throws if any field has the wrong type (e.g. sentAt saved as a Timestamp or
     * String, or fromOwner saved as "true" from the Firebase console), and that message would
     * silently vanish. Reading each field leniently keeps those messages.
     * Prompt: https://claude.ai/share/a85f01c0-dfd7-4bfa-9315-8d607e4416f0
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param doc A document from the "messages" collection
     * @return The message, or null if it can't be read at all
     */
    private fun parseMessage(doc: DocumentSnapshot): ChatMessage? {
        return try {
            ChatMessage(
                messageID = doc.getString("messageID")?.ifBlank { null } ?: doc.id,
                campsiteID = doc.get("campsiteID")?.toString().orEmpty().trim(),
                campsiteName = doc.get("campsiteName")?.toString().orEmpty(),
                sender = doc.get("sender")?.toString().orEmpty(),
                timestamp = doc.get("timestamp")?.toString().orEmpty(),
                text = doc.get("text")?.toString().orEmpty(),
                fromOwner = asBoolean(doc.get("fromOwner")) ?: true,
                entrantID = doc.get("entrantID")?.toString().orEmpty().trim(),
                ownerID = doc.get("ownerID")?.toString().orEmpty().trim(),
                automated = asBoolean(doc.get("automated")) ?: false,
                type = doc.get("type")?.toString()?.ifBlank { null } ?: MESSAGE_TEXT,
                locationIndex = asLong(doc.get("locationIndex"))?.toInt() ?: -1,
                sentAt = asLong(doc.get("sentAt")) ?: 0L,
                stayDates = (doc.get("stayDates") as? List<*>)?.filterIsInstance<String>().orEmpty(),
                lotteryID = doc.getString("lotteryID").orEmpty(),
                rulesAcknowledged = asBoolean(doc.get("rulesAcknowledged")) ?: false
            )
        } catch (e: Exception) {
            android.util.Log.e("DB", "could not read message ${doc.id}", e)
            null
        }
    }

    /**
     * Reads a Boolean that may have been saved as a real Boolean or as a "true"/"false" String.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param value The raw Firestore value
     * @return The Boolean, or null if it's missing or not a Boolean
     */
    private fun asBoolean(value: Any?): Boolean? = when (value) {
        is Boolean -> value
        is String -> value.trim().lowercase().toBooleanStrictOrNull()
        else -> null
    }

    /** Millis from a Long/Double, a Firestore Timestamp, or a numeric String
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param value The raw Firestore value
     * @return The value in milliseconds, or null if it's missing or not a number
     */
    private fun asLong(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        is Timestamp -> value.toDate().time
        is String -> value.trim().toLongOrNull()
        else -> null
    }

    /**
     * Persists a new ChatMessage object into the Firestore database collection.
     *
     * Gives the message a random ID if it doesn't have one, and adds it to the local list straight
     * away so it shows up before Firestore confirms it.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param message The message to send (its messageID is filled in if blank)
     */
    fun addMessage(message: ChatMessage) {
        val id = if (message.messageID.isBlank()) java.util.UUID.randomUUID().toString() else message.messageID
        message.messageID = id
        if (!_messages.any { it.messageID == id }) {
            _messages.add(message)
        }
        messagesRef.document(id).set(message)
    }

    /** Every message between [entrantID] and [campsiteID], oldest first
     * Filter Messages to capture correspondence between an Entrant and its Campsite,
     * Using its strings; Return it as a list
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param campsiteID The campsite side of the conversation
     * @param entrantID  The entrant side of the conversation
     * @return The conversation's messages, oldest first (empty if there are none)
     */
    fun conversation(campsiteID: String, entrantID: String): List<ChatMessage> =
        _messages.filter { it.campsiteID == campsiteID && it.entrantID == entrantID }
            .sortedBy { it.sentAt }

    /** [entrantID]'s conversations: campsiteID -> its messages (oldest first),
     *  with the most recently active conversation first
     *  From an Entrant, get the campsites it has messaged and return
     *  the campsites it has messaged from
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrantID The entrant whose conversations to list
     * @return campsiteID -> that conversation's messages (oldest first), most recently active first
     */
    fun conversationsFor(entrantID: String): Map<String, List<ChatMessage>> =
        _messages.filter { it.entrantID == entrantID && it.campsiteID.isNotBlank() }
            .groupBy { it.campsiteID }
            .mapValues { (_, msgs) -> msgs.sortedBy { it.sentAt } }
            .entries
            .sortedByDescending { (_, msgs) -> msgs.last().sentAt }
            .associate { it.key to it.value }

    /**
     * Deletes a ChatMessage document from Firestore by message ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param messageID The ID of the message to delete (also removed from the local list)
     */
    fun deleteMessage(messageID: String) {
        _messages.removeAll { it.messageID == messageID }
        messagesRef.document(messageID).delete()
    }
}
