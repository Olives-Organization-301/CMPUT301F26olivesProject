package com.example.code

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.ReviewReply
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore

/** # Database Review Replies
 *  Replies to reviews, in the "ReviewReplies" collection (one document per reply, ID = replyID).
 *  Each reply points at its review with parentReviewID. Kept in sync in real time.
 *  Convo: https://claude.ai/share/2de68094-e44b-42b2-88e4-d040633c9b1f
 */
class DatabaseReviewReplies {
    private val db = Firebase.firestore
    private val repliesRef = db.collection("ReviewReplies")
    private val _replies = mutableStateListOf<ReviewReply>()

    val replies: List<ReviewReply> get() = _replies

    init {
        repliesRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "review replies listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.mapNotNull { parseReply(it) }
            _replies.clear()
            _replies.addAll(list)
        }
    }

    private fun parseReply(doc: DocumentSnapshot): ReviewReply? = try {
        ReviewReply(
            replyID = doc.getString("replyID")?.ifBlank { null } ?: doc.id,
            parentReviewID = doc.getString("parentReviewID").orEmpty(),
            entrantID = doc.getString("entrantID").orEmpty(),
            campsiteID = doc.getString("campsiteID").orEmpty(),
            contents = doc.getString("contents").orEmpty(),
            postedAt = (doc.get("postedAt") as? Number)?.toLong() ?: 0L
        )
    } catch (e: Exception) {
        android.util.Log.e("DB", "could not read reply ${doc.id}", e)
        null
    }

    fun addReply(reply: ReviewReply) {
        if (_replies.none { it.replyID == reply.replyID }) _replies.add(reply)
        repliesRef.document(reply.replyID).set(
            mapOf(
                "replyID" to reply.replyID,
                "parentReviewID" to reply.parentReviewID,
                "entrantID" to reply.entrantID,
                "campsiteID" to reply.campsiteID,
                "contents" to reply.contents,
                "postedAt" to reply.postedAt
            )
        )
    }

    /** Replies under [reviewID], oldest first */
    fun repliesFor(reviewID: String): List<ReviewReply> =
        _replies.filter { it.parentReviewID == reviewID }.sortedBy { it.postedAt }

    fun deleteReply(replyID: String) {
        _replies.removeAll { it.replyID == replyID }
        repliesRef.document(replyID).delete()
    }
}
