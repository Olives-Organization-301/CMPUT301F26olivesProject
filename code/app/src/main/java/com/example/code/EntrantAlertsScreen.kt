package com.example.code

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.code.classes.Alert
import com.example.code.classes.AppState
import com.example.code.classes.Entrant
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.firestore

/** Leftover Screen that was meant to be notifications-only message
 *  merged into EntrantMessagesScreen so that handles notifications and messages now
 *  Lists the alerts sent to the signed-in Firebase user, with an Opt In / Opt Out button (it only
 *  flips the button for now; the Firestore update is commented out) and a ✕ to go back.
 *
 *  @param navController used to go back (the ✕ pops the back stack)
 *  @param appState current app state; supplies the alerts to show
 */
@Composable
fun EntrantAlertsScreen(navController: NavController, appState: AppState){
    val alerts : List<Alert> = appState.alerts.alerts
    var wantsNotifications by remember { mutableStateOf(true) }
    Column(
        modifier = Modifier.fillMaxSize().padding(15.dp)
    ) {
        // To avoid clipping it into the top of the screen
        Spacer(Modifier.height(48.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Alerts",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )


            Button(onClick = {
                wantsNotifications = !wantsNotifications
//                Firebase.auth.uid?.let{ uid ->
//                    Firebase.firestore.collection("entrants")
//                        .document(uid)
//                        .update("wantsNotifications", wantsNotifications)
//                }
            }, modifier = Modifier.weight(0.4f)) {
                Text(if(wantsNotifications) "Opt Out" else "Opt In")
            }

            Text(
                text = "✕",
                fontSize = 24.sp,
                modifier = Modifier.clickable { navController.popBackStack() }
            )
        }
        LazyColumn() {
            itemsIndexed(alerts){
                 index, alert ->
                if(alert.recipient == Firebase.auth.uid){
                    AlertRow(alert.title, alert.body)
                }

            }
        }
    }
}

/** One alert in the list: its title in large text with the body underneath
 *
 *  @param name the alert's title
 *  @param body the alert's message
 */
@Composable
fun AlertRow(
    name: String,
    body: String
){
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column() {
            Text(
            text = name,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = body,
            fontSize = 15.sp,
        )

        }
    }
}