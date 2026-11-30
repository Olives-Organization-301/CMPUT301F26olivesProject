package com.example.code.classes

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.code.database.DatabaseCampsites

/** CampsiteOwner Class used to represent the campsite Owner Actor
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param username              username for User
 * @param email                 Email for User
 * @param userID                userID for identifying with User ID
 * @param phoneNumber           Phone number to store owner with
 * @param description           Profile Description
 * @param name                  Given Name
 * @param dateOfBirth           Birthday
 * @param wantsNotifications    Boolean to see if they want notifications
 * @param profileImage          Profile picture data (blank if they have none)
 */
class CampsiteOwner(
    username: String = "",
    email: String = "",
    userID: String = "",
    var phoneNumber: String = "",
    var description: String = "",
    var name: String = "",
    var dateOfBirth: String = "",
    var wantsNotifications: Boolean = true,
    var profileImage: String = "",
): User(username, email, userID) {

    // Have a list of Campsites
    private var campsites = mutableListOf<Campsite>()

    /**
     * Asynchronously fetches all campsites owned by this CampsiteOwner from Firestore database.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param databaseCampsites The campsite database to search
     * @param onResult          Called with this owner's campsites (empty if the read failed)
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun viewCampsites(databaseCampsites: DatabaseCampsites, onResult: (List<Campsite>) -> Unit) {
        databaseCampsites.getCampsitesForOwner(getUserID(), onResult)
    }
}
