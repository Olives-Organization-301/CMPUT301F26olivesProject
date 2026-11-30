package com.example.code.classes

/** One row in the conversation list. [latest] is null if nobody has messaged yet.
 * Date: November 22, 2026
 * Prompt: "Make a message board for me"
 * Model: Opus 5.5
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 *
 * I Used Opus 5.5 to move this function
 * Prompt: "Can you move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsiteID ID of the campsite the conversation is with
 * @param campsiteName campsite name shown in the row
 * @param latest the conversation's most recent message, or null if nobody has messaged yet
 */
internal data class ConversationSummary(
    val campsiteID: String,
    val campsiteName: String,
    val latest: ChatMessage?
)
