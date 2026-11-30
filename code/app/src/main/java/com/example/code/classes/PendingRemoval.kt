package com.example.code.classes

/** A removal the admin has asked for but not confirmed yet (shown in a confirmation popup).
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property message   The question shown in the popup
 * @property onConfirm Called if the admin confirms the removal
 */
data class PendingRemoval(val message: String, val onConfirm: () -> Unit)
