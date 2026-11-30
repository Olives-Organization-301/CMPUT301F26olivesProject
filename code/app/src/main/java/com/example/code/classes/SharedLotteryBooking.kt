package com.example.code.classes

/**
 * One winner's booking (or decision) in a shared lottery.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property campsiteID The campsite they booked (blank if they declined)
 * @property location   The location they booked (0 = location 1, -1 if they declined)
 * @property dates      The booked days, as "yyyy-MM-dd" strings
 * @property status     RESERVATION_CONFIRMED or RESERVATION_DECLINED
 */
internal data class SharedLotteryBooking(
    val campsiteID: String,
    val location: Int,
    val dates: List<String>,
    val status: String,
)
