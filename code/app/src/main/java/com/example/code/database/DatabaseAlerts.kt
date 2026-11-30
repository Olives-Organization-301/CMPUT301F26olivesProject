package com.example.code.database

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.Alert
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.example.code.classes.Entrant
import com.example.code.classes.CampsiteOwner


/**
 * Database of alerts (notifications campsite owners send to entrants), stored in the
 * "alerts" collection. A snapshot listener keeps [alerts] in sync with Firestore.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
class DatabaseAlerts() {
    private val db = Firebase.firestore
    private val alertsRef = db.collection("alerts")
    private val _alerts = mutableStateListOf<Alert>()
    val alerts: List<Alert> get() = _alerts

    init {
        // Real-time listener syncing every alert from Firestore
        alertsRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "alerts listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.mapNotNull { doc ->
                try {
                    doc.toObject(Alert::class.java)
                } catch (e: Exception) {
                    android.util.Log.e("DB", "could not read alert ${doc.id}", e)
                    null
                }
            }
            _alerts.clear()
            _alerts.addAll(list)
        }
    }

    /**
     * Adds an alert to the local list and saves it to Firestore under its alert ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param alert The alert to send
     */
    fun addAlert(alert: Alert){
        _alerts.add(alert)
        alertsRef.document(alert.alertID).set(alert)
    }

    /**
     * Removes an alert from the local list and deletes it from Firestore.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param alert The alert to delete (matched by alert ID)
     */
    fun deleteAlert(alert: Alert){
        _alerts.removeAll { it.alertID == alert.alertID }
        alertsRef.document(alert.alertID).delete()
    }

    /** # Owner Sent Notifications
     * Implementation of US 02.10.02: campsite owner views notifications they sent.
     * Prototype was gained from a Conversation with Android Studio's agent.
     * Prompt: "Show a campsite owner all alerts sent from their account."
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param ownerName The sender name stored on the alerts (the owner's name)
     * @param onResult  Called with every alert that owner sent (empty if none, or if the read failed)
     */
    fun fetchSentBy(ownerName: String, onResult: (List<Alert>) -> Unit) {
        alertsRef.whereEqualTo("sender", ownerName).get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { it.toObject(Alert::class.java) })
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    /**
     * Looks up one alert by its ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param alertId  The alert's ID (its Firestore document ID)
     * @param onResult Called with the alert, or null if it doesn't exist or the read failed
     */
    fun searchAlert(alertId: String, onResult: (Alert?) -> Unit) {
        alertsRef.document(alertId).get()
            .addOnSuccessListener { doc ->
                // toObject returns null if the document doesn't exist
                onResult(doc.toObject(Alert::class.java))
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
}

