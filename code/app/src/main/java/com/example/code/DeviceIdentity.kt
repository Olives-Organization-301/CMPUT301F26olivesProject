package com.example.code

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.util.UUID

/**
 * Provides a stable, app-scoped identity for this installation.
 *
 * The generated identifier is stored locally and is reused on later launches,
 * so entrants do not need to create an account or enter credentials.
 */
object DeviceIdentity {
    private const val PREFERENCES_NAME = "device_identity"
    private const val USER_ID_KEY = "entrant_id"
    private const val DEVICE_ID_KEY = "device_id"

    /**
     * This phone's device ID, used as the email AND username of a "Sign up with Device ID"
     * account, so logging in with the Device ID is just an email lookup.
     * Uses Android's ANDROID_ID (stays the same for this app on this phone/emulator until it's
     * factory reset or the emulator's data is wiped). If the phone doesn't give one, falls back to
     * an ID saved for this install (kept apart from entrant_id, which changes on every login).
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param context Any context (the app context is used for storage)
     * @return The device ID, trimmed and lowercased
     */
    @SuppressLint("HardwareIds") // We want a hardware-scoped ID here; it's the whole point
    fun deviceID(context: Context): String {
        val androidID = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        if (!androidID.isNullOrBlank()) return androidID.trim().lowercase()

        val preferences = context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        return preferences.getString(DEVICE_ID_KEY, null) ?: UUID.randomUUID().toString()
            .also { generatedId ->
                preferences.edit().putString(DEVICE_ID_KEY, generatedId).apply()
            }
    }

    /** True if [email] is this phone's device ID, i.e. the account was made with "Sign up with Device ID"
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param context Any context
     * @param email   The account's email (case and spaces are ignored)
     * @return False if [email] is blank or doesn't match
     */
    fun isDeviceAccount(context: Context, email: String): Boolean =
        email.isNotBlank() && email.trim().lowercase() == deviceID(context)

    /**
     * The entrant ID saved on this install (the last account that logged in here). If none is
     * saved, a random ID is created and saved.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param context Any context (the app context is used for storage)
     * @return The saved or new entrant ID
     */
    fun getOrCreate(context: Context): String {
        val preferences = context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

        return preferences.getString(USER_ID_KEY, null) ?: UUID.randomUUID().toString()
            .also { generatedId ->
                preferences.edit().putString(USER_ID_KEY, generatedId).apply()
            }
    }

    /**
     * Remembers which entrant is logged in on this install, so the app can log them back in
     * next time (see [getOrCreate]). Replaces any ID saved before.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param context Any context (the app context is used for storage)
     * @param id      The logged-in entrant's user ID
     */
    fun saveEntrantId(context: Context, id: String) {
        val preferences = context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        preferences.edit().putString(USER_ID_KEY, id).apply()
    }

    /**
     * wipes the saved ID from the device so when app
     * is restarted, it won't auto-login from the previous account
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param context Any context (the app context is used for storage)
     */
    fun clearEntrantId(context: Context) {
        val preferences = context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        preferences.edit().remove(USER_ID_KEY).apply()
    }
}
