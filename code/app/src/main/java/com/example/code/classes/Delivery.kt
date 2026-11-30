package com.example.code.classes

/**
 * Result messages waiting to be delivered for one draw.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property drawnAt  When the lottery was drawn, in milliseconds
 * @property messages The result messages to deliver
 */
internal data class Delivery(val drawnAt: Long, val messages: List<ChatMessage>)
