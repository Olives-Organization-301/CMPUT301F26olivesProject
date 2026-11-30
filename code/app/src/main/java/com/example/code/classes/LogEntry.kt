package com.example.code.classes

/** One row in the admin's notification or message log.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property heading Who sent it / who it went to
 * @property body    The notification or message text
 * @property meta    Extra details on one line (recipient, campsite, time, "Automated")
 */
data class LogEntry(val heading: String, val body: String, val meta: String)
