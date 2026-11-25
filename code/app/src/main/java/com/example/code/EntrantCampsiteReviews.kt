package com.example.code

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.Entrant
import com.example.code.classes.Review
import com.example.code.classes.ReviewReply
import java.util.UUID
import kotlin.math.roundToInt

/** # Campsite Reviews
 *  The Reviews tab of CampsiteDetailsScreen, plus the Post a Review / Reply popups.
 *  - Each review: profile picture, name, username, rating as 5 stars (stored out of 10,
 *    so 7/10 = 3½ stars), the review, and up/down votes on the right
 *  - Tapping a review opens its replies underneath on a "folder tree" line; tapping again hides them
 *  - A horizontal divider goes under each review (under its replies when they're open)
 *  TODO: cite conversation
 *  https://claude.ai/share/2de68094-e44b-42b2-88e4-d040633c9b1f
 */

private val StarGold = Color(0xFFFFC107)
private val VotePurple = Color(0xFF6750A4)

/** Finds the entrant who wrote a review/reply (from the live list of entrants) */
private fun author(appState: AppState, entrantID: String): Entrant? =
    appState.entrants.entrants.firstOrNull { it.getUserID() == entrantID }

private fun displayName(author: Entrant?): String =
    author?.name?.ifBlank { null } ?: author?.username?.ifBlank { null } ?: "Unknown entrant"

/** Reviews tab: highest-voted review first. Takes the space it's given ([modifier] = weight(1f)) */
@Composable
fun CampsiteReviewsTab(
    appState: AppState,
    campsite: Campsite?,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val userID = appState.userID
    // Highest score (upvotes − downvotes) first; ties go to the newest
    val reviews = campsite?.let { appState.reviews.reviewsFor(it.campsiteID) }.orEmpty()
        .sortedWith(
            compareByDescending<Review> { it.calculateTotalUpvote() }
                .thenByDescending { it.postedAt }
        )

    // Reviews whose replies are open (tap a review to toggle)
    val openReplies = remember { mutableStateMapOf<String, Boolean>() }
    // Review being replied to (null = Reply popup closed)
    var replyingTo by remember { mutableStateOf<Review?>(null) }

    if (reviews.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(
                "No reviews yet. Be the first to post one!",
                fontSize = 16.sp,
                color = textColor.copy(alpha = 0.75f)
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth().testTag("reviewsList"),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
        ) {
            items(reviews, key = { it.reviewID }) { review ->
                val isOpen = openReplies[review.reviewID] == true
                val replies = appState.reviewReplies.repliesFor(review.reviewID)
                Column {
                    ReviewItem(
                        review = review,
                        author = author(appState, review.entrantID),
                        replyCount = replies.size,
                        repliesOpen = isOpen,
                        userID = userID,
                        textColor = textColor,
                        onToggleReplies = { openReplies[review.reviewID] = !isOpen },
                        onVote = { up -> if (userID != null) appState.reviews.vote(review, userID, up) },
                        onReply = { replyingTo = review }
                    )
                    if (isOpen) {
                        ReplyTree(appState = appState, replies = replies, textColor = textColor)
                    }
                    // Under the review, or under its replies when they're open
                    HorizontalDivider(color = textColor.copy(alpha = 0.35f))
                }
            }
        }
    }

    // Reply popup
    val target = replyingTo
    if (target != null && userID != null) {
        ReplyDialog(
            replyingToName = displayName(author(appState, target.entrantID)),
            onDismiss = { replyingTo = null },
            onSubmit = { text ->
                appState.reviewReplies.addReply(
                    ReviewReply(
                        replyID = UUID.randomUUID().toString(),
                        parentReviewID = target.reviewID,
                        entrantID = userID,
                        campsiteID = target.campsiteID,
                        contents = text
                    )
                )
                // Show the thread so the new reply is visible
                openReplies[target.reviewID] = true
                replyingTo = null
            }
        )
    }
}

/** One review: picture + name + username, stars, review text, Reply; votes on the right.
 *  Tapping it opens/closes the replies. */
@Composable
private fun ReviewItem(
    review: Review,
    author: Entrant?,
    replyCount: Int,
    repliesOpen: Boolean,
    userID: String?,
    textColor: Color,
    onToggleReplies: () -> Unit,
    onVote: (up: Boolean) -> Unit,
    onReply: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleReplies() }
            .padding(vertical = 12.dp)
            .testTag("review_${review.reviewID}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // Picture, name, username
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfilePicture(
                    profileImage = author?.profileImage.orEmpty(),
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(displayName(author), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    author?.username?.ifBlank { null }?.let {
                        Text(it, fontSize = 13.sp, color = textColor.copy(alpha = 0.7f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Stars (+ edited)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingStars(rating = review.rating, emptyColor = textColor.copy(alpha = 0.3f))
                if (review.isEdited) {
                    Text("  (edited)", fontSize = 12.sp, color = textColor.copy(alpha = 0.6f))
                }
            }
            Spacer(Modifier.height(6.dp))

            // A rating can be posted without any words
            if (review.review.isNotBlank()) {
                Text(review.review, fontSize = 15.sp)
            }

            // Replies hint + Reply button
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        replyCount == 0 -> "No replies"
                        repliesOpen -> "Hide replies ($replyCount)"
                        else -> "View replies ($replyCount)"
                    },
                    fontSize = 13.sp,
                    color = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onReply,
                    enabled = userID != null,
                    modifier = Modifier.testTag("replyButton_${review.reviewID}")
                ) { Text("Reply", color = textColor) }
            }
        }

        // ▲ score ▼
        val upvoted = userID != null && userID in review.upvotedEntrants
        val downvoted = userID != null && userID in review.downvotedEntrants
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { onVote(true) },
                enabled = userID != null,
                modifier = Modifier.testTag("upvote_${review.reviewID}")
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Upvote",
                    tint = if (upvoted) VotePurple else textColor,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = review.calculateTotalUpvote().toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("voteCount_${review.reviewID}")
            )
            IconButton(
                onClick = { onVote(false) },
                enabled = userID != null,
                modifier = Modifier.testTag("downvote_${review.reviewID}")
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Downvote",
                    tint = if (downvoted) VotePurple else textColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

/** A review's replies, oldest first, hanging off a "folder tree" line:
 *  │ down the left side, ├─ into each reply and └─ into the last one. */
@Composable
private fun ReplyTree(appState: AppState, replies: List<ReviewReply>, textColor: Color) {
    val lineColor = textColor.copy(alpha = 0.45f)
    // The line starts under the centre of the reviewer's 44dp picture
    Column(modifier = Modifier.fillMaxWidth().padding(start = 21.dp, bottom = 8.dp)) {
        if (replies.isEmpty()) {
            Text(
                "No replies yet.",
                fontSize = 13.sp,
                color = textColor.copy(alpha = 0.7f),
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
        }
        replies.forEachIndexed { index, reply ->
            val isLast = index == replies.lastIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .testTag("reply_${reply.replyID}")
            ) {
                // Tree line: vertical (stops at this reply if it's the last) + branch into the reply
                Canvas(modifier = Modifier.width(20.dp).fillMaxHeight()) {
                    val stroke = 2.dp.toPx()
                    val x = stroke / 2
                    val branchY = 22.dp.toPx()   // middle of the reply's 28dp picture
                    drawLine(lineColor, Offset(x, 0f), Offset(x, if (isLast) branchY else size.height), stroke)
                    drawLine(lineColor, Offset(x, branchY), Offset(size.width, branchY), stroke)
                }
                ReplyItem(author = author(appState, reply.entrantID), reply = reply, textColor = textColor)
            }
        }
    }
}

@Composable
private fun ReplyItem(author: Entrant?, reply: ReviewReply, textColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        ProfilePicture(
            profileImage = author?.profileImage.orEmpty(),
            modifier = Modifier.size(28.dp).clip(CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(displayName(author), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(reply.contents, fontSize = 14.sp, color = textColor.copy(alpha = 0.9f))
        }
    }
}

/** 5 stars for a rating out of 10: every 2 points is a full star, 1 point is half a star */
@Composable
fun RatingStars(
    rating: Int,
    emptyColor: Color,
    modifier: Modifier = Modifier,
    starSize: Dp = 20.dp
) {
    Row(modifier = modifier.semantics { contentDescription = "Rated $rating out of 10" }) {
        for (star in 0 until 5) {
            val fill = (rating - star * 2).coerceIn(0, 2) / 2f   // 0, ½ or 1
            Box(modifier = Modifier.size(starSize)) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = emptyColor, modifier = Modifier.matchParentSize())
                if (fill > 0f) {
                    // Gold star clipped to the filled part (left half for ½)
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier
                            .matchParentSize()
                            .clipToBounds()
                            .drawWithContent {
                                clipRect(right = size.width * fill) { this@drawWithContent.drawContent() }
                            }
                    )
                }
            }
        }
    }
}

/** "Post a Review" popup: rating slider (1–10, whole numbers), the review, Submit and ✕.
 *  Also used to edit the entrant's own review (prefilled). */
@Composable
fun ReviewComposerDialog(
    title: String,
    submitLabel: String,
    initialRating: Int = 5,
    initialText: String = "",
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, text: String) -> Unit
) {
    var rating by remember { mutableIntStateOf(initialRating.coerceIn(1, 10)) }
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f))
                Text(
                    text = "✕",
                    fontSize = 22.sp,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(start = 8.dp)
                        .testTag("closeReviewDialog")
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Rating: $rating/10", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    RatingStars(rating = rating, emptyColor = LocalContentColor.current.copy(alpha = 0.3f))
                }
                // 1..10 in whole steps (8 stops between the two ends)
                Slider(
                    value = rating.toFloat(),
                    onValueChange = { rating = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.testTag("reviewRatingSlider")
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Your review (optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("reviewTextField")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(rating, text.trim()) }
            ) { Text(submitLabel) }
        }
    )
}

/** "Reply" popup: the reply, Post Reply and ✕ */
@Composable
private fun ReplyDialog(
    replyingToName: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Reply to $replyingToName", modifier = Modifier.weight(1f))
                Text(
                    text = "✕",
                    fontSize = 22.sp,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(start = 8.dp)
                        .testTag("closeReplyDialog")
                )
            }
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Your reply") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("replyTextField")
            )
        },
        confirmButton = {
            Button(enabled = text.isNotBlank(), onClick = { onSubmit(text.trim()) }) { Text("Post Reply") }
        }
    )
}

/** Posts the entrant's review of [campsite], or saves their edit of [existing]
 *  (one review per entrant per campsite), then updates the campsite's rating:
 *  the average of its reviews, out of 5, to one decimal. */
fun postReview(
    appState: AppState,
    campsite: Campsite,
    entrantID: String,
    existing: Review?,
    rating: Int,
    text: String
) {
    val saved = if (existing == null) {
        Review(
            reviewID = UUID.randomUUID().toString(),
            entrantID = entrantID,
            campsiteID = campsite.campsiteID,
            rating = rating,
            review = text
        )
    } else {
        existing.copy().apply {
            this.rating = rating
            this.review = text
            isEdited = true
        }
    }
    appState.reviews.saveReview(saved)

    val ratings = appState.reviews.reviewsFor(campsite.campsiteID).map { it.rating }
    if (ratings.isNotEmpty()) {
        val outOfFive = (ratings.average() / 2 * 10).roundToInt() / 10f
        appState.campsites.updateCampsiteRating(campsite, outOfFive)
    }
}
