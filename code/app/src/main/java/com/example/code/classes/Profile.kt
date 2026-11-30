package com.example.code.classes

/** One account in the admin's user list (a campsite owner or an entrant).
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property id   The account's user ID
 * @property name Display name (username, or email / ID if that's blank)
 * @property role "Campsite Owner" or "Entrant" (decides which database it's deleted from)
 */
data class Profile(val id: String, val name: String, val role: String)
