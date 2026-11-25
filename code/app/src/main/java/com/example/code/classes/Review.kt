package com.example.code.classes

/** Class for Storing Review
 * @param entrantID ID of Entrant (Should be one per campsite)
 * @param campsiteID ID of Campsite the review belongs to
 * @param rating (out of ten, but will be shifted to of 5 for review) integer rating
 * @param review Contents of the string review
 */
class Review(
    val reviewID: String,
    val entrantID: String,
    val campsiteID: String,
    var rating: Int = 0,
    var review: String = "",
) {
    /**
     * isEdited: Track if review was edited
     * replies: List of Replies under a Review
     * upvotedEntrants: Entrants (IDs as proxies) approve review (Cache in their IDs to avoid duplication)
     * downvotedEntrants: Entrants (IDs as proxies) disapproved (Cache in their IDs to avoid duplication)
     * postedAt: When it was posted (millis), for ordering newest first
     */
    var isEdited: Boolean = false;
    var replies = mutableListOf<ReviewReply>()
    var upvotedEntrants = mutableListOf<String>()
    var downvotedEntrants = mutableListOf<String>()
    var postedAt: Long = System.currentTimeMillis()

    fun calculateTotalUpvote(): Int {
        return upvotedEntrants.size - downvotedEntrants.size
    }

    /** Copy with every field (Review isn't a data class), so changes make a new object */
    fun copy(): Review = Review(reviewID, entrantID, campsiteID, rating, review).also {
        it.isEdited = isEdited
        it.replies = replies.toMutableList()
        it.upvotedEntrants = upvotedEntrants.toMutableList()
        it.downvotedEntrants = downvotedEntrants.toMutableList()
        it.postedAt = postedAt
    }

    /** Copy after [entrantID] presses up ([up] = true) or down. Pressing the same arrow again
     *  takes the vote back; pressing the other arrow switches it. */
    fun withVote(entrantID: String, up: Boolean): Review = copy().also {
        val same = if (up) it.upvotedEntrants else it.downvotedEntrants
        val other = if (up) it.downvotedEntrants else it.upvotedEntrants
        if (entrantID in same) {
            same.remove(entrantID)
        } else {
            same.add(entrantID)
            other.remove(entrantID)
        }
    }

}