package com.example.code.classes

/**
 * A lottery that is due to be drawn (or still has results to deliver).
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property id     The campsite ID (solo lottery) or shared lottery ID
 * @property shared True for a shared lottery ("lotteries" collection), false for one campsite
 */
internal data class LotteryDrawTarget(val id: String, val shared: Boolean)
