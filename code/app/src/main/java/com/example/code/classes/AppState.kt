package com.example.code.classes

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.code.database.DatabaseAdmins
import com.example.code.database.DatabaseAlerts
import com.example.code.database.DatabaseCampsiteOwners
import com.example.code.database.DatabaseCampsites
import com.example.code.database.DatabaseChat
import com.example.code.database.DatabaseEntrants

/** # App State
 *  How the App manages the Databases and current user; the main place
 *  for Querying, and assessing who's in charge of the app.
 *
 *  @param admins   the database responsible for caching in admins
 *  @param owners   the database responsible for caching in Campsites
 *  @param entrants the database responsible for caching in Entrants
 *  @param alerts   the database responsible for caching in Alerts (Emulator notifications)
 *  @param chat     the database responsible for caching in the chats between Campsite owners and Entrants
 *
 *  Prototype was gained from a Conversation with Android Studio's agent
 *  Prompt: "Add DatabaseChat instance to AppState for real-time campsite owner messaging"
 *
 */
class AppState @RequiresApi(Build.VERSION_CODES.O) constructor(
    val admins: DatabaseAdmins = DatabaseAdmins(),
    val owners: DatabaseCampsiteOwners = DatabaseCampsiteOwners(),
    val campsites: DatabaseCampsites = DatabaseCampsites(),
    val entrants: DatabaseEntrants = DatabaseEntrants(),
    val alerts: DatabaseAlerts = DatabaseAlerts(),
    val chat: DatabaseChat = DatabaseChat()
) {

    /** [userID]            - used to monitor who's using the screen
     *  [role]              - monitor what role the user is
     *  [viewingCampsiteID] - used to Monitor which campsite they're viewing for campsite details
     */
    var userID: String? by mutableStateOf(null)
    var role: String? by mutableStateOf(null)
    var viewingCampsiteID: String? = null
}
