package com.example.code

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.Review
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore

/** # Database Reviews
 *  Reviews of campsites, in the "Reviews" collection (one document per review, ID = reviewID).
 *  Kept in sync in real time, like DatabaseChat, so a posted review or a vote shows up right away.
 *  Ratings are stored out of 10 (shown out of 5 as stars).
 *  Convo: https://claude.ai/share/2de68094-e44b-42b2-88e4-d040633c9b1f
 */
class DatabaseReviews {
    private val db = Firebase.firestore
    private val reviewsRef = db.collection("Reviews")
    private val _reviews = mutableStateListOf<Review>()

    val reviews: List<Review> get() = _reviews

    init {
        reviewsRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "reviews listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.mapNotNull { parseReview(it) }
            _reviews.clear()
            _reviews.addAll(list)
        }
    }

    /** Builds a Review from a Firestore document, field by field (Review has no no-arg constructor) */
    private fun parseReview(doc: DocumentSnapshot): Review? = try {
        Review(
            reviewID = doc.getString("reviewID")?.ifBlank { null } ?: doc.id,
            entrantID = doc.getString("entrantID").orEmpty(),
            campsiteID = doc.getString("campsiteID").orEmpty(),
            rating = (doc.get("rating") as? Number)?.toInt() ?: 0,
            review = doc.getString("review").orEmpty()
        ).apply {
            isEdited = doc.getBoolean("isEdited") ?: false
            upvotedEntrants = stringList(doc.get("upvotedEntrants"))
            downvotedEntrants = stringList(doc.get("downvotedEntrants"))
            postedAt = (doc.get("postedAt") as? Number)?.toLong() ?: 0L
        }
    } catch (e: Exception) {
        android.util.Log.e("DB", "could not read review ${doc.id}", e)
        null
    }

    private fun stringList(value: Any?): MutableList<String> =
        (value as? List<*>)?.mapNotNull { it?.toString() }.orEmpty().toMutableList()

    private fun toMap(review: Review): Map<String, Any?> = mapOf(
        "reviewID" to review.reviewID,
        "entrantID" to review.entrantID,
        "campsiteID" to review.campsiteID,
        "rating" to review.rating,
        "review" to review.review,
        "isEdited" to review.isEdited,
        "upvotedEntrants" to review.upvotedEntrants,
        "downvotedEntrants" to review.downvotedEntrants,
        "postedAt" to review.postedAt
    )

    /** Saves a new review, or overwrites one with the same reviewID (an edit or a vote) */
    fun saveReview(review: Review) {
        val index = _reviews.indexOfFirst { it.reviewID == review.reviewID }
        if (index != -1) _reviews[index] = review else _reviews.add(review)
        reviewsRef.document(review.reviewID).set(toMap(review))
    }

    /** [campsiteID]'s reviews, newest first */
    fun reviewsFor(campsiteID: String): List<Review> =
        _reviews.filter { it.campsiteID == campsiteID }.sortedByDescending { it.postedAt }

    /** [entrantID]'s review of [campsiteID] (one per campsite), or null if they haven't posted one */
    fun reviewBy(entrantID: String, campsiteID: String): Review? =
        _reviews.firstOrNull { it.entrantID == entrantID && it.campsiteID == campsiteID }

    /** Up/down vote (see Review.withVote) */
    fun vote(review: Review, entrantID: String, up: Boolean) {
        saveReview(review.withVote(entrantID, up))
    }

    fun deleteReview(reviewID: String) {
        _reviews.removeAll { it.reviewID == reviewID }
        reviewsRef.document(reviewID).delete()
    }
}
