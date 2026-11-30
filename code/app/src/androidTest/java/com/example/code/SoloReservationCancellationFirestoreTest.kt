package com.example.code

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.code.classes.ChatMessage
import com.example.code.classes.Entrant
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import com.example.code.database.DatabaseEntrants

/** Integration coverage for atomic solo cancellation against the opt-in Firestore emulator. */
class SoloReservationCancellationFirestoreTest {
    @Test
    fun cancellationUsesServerMessagesAndKeepsUnconfirmedReservations() {
        val arguments = InstrumentationRegistry.getArguments()
        val host = arguments.getString("firestoreEmulatorHost")
        assumeTrue(host == "127.0.0.1" || host == "10.0.2.2")
        val port = arguments.getString("firestoreEmulatorPort")?.toIntOrNull() ?: 8188
        val id = UUID.randomUUID().toString()
        val app = FirebaseApp.initializeApp(
            ApplicationProvider.getApplicationContext<Context>(),
            FirebaseOptions.Builder().setProjectId("demo-olives-cancellation")
                .setApplicationId("1:1234567890:android:solocancellationtest")
                .setApiKey("emulator-only").build(),
            "solo-cancellation-$id"
        )
        try {
            val db = FirebaseFirestore.getInstance(app)
            db.useEmulator(requireNotNull(host), port)
            val bookedID = "$id-booked"
            val unconfirmedID = "$id-unconfirmed"
            val entrant = Entrant(userID = "$id-entrant").apply {
                addCampsite(RESERVED_CAMPSITES, bookedID)
                addCampsite(RESERVED_CAMPSITES, unconfirmedID)
            }
            val profile = db.collection("Entrants").document(entrant.getUserID())
            val confirmed = ChatMessage(
                messageID = "$id-confirmed", campsiteID = bookedID, campsiteName = "Pine",
                entrantID = entrant.getUserID(), ownerID = "owner", type = RESERVATION_CONFIRMED,
                automated = true, locationIndex = 0, sentAt = 100L,
                stayDates = listOf("2026-12-11")
            )
            val batch = db.batch()
            batch.set(profile, mapOf("campsiteLists" to mapOf(
                RESERVED_CAMPSITES to listOf(bookedID, unconfirmedID)
            ), "reservationRevision" to mapOf(bookedID to 100L)))
            batch.set(db.collection("messages").document(confirmed.messageID), confirmed)
            Tasks.await(batch.commit(), 15, TimeUnit.SECONDS)

            // DatabaseEntrants has no local chat snapshot. It must still find the server decision.
            val database = DatabaseEntrants(db)
            assertTrue(cancel(database, entrant, bookedID))
            val messages = Tasks.await(db.collection("messages")
                .whereEqualTo("campsiteID", bookedID).get(), 15, TimeUnit.SECONDS).documents
            assertEquals(2, messages.size)
            assertEquals(RESERVATION_DECLINED, messages.first { it.id != confirmed.messageID }.getString("type"))
            assertEquals(listOf(unconfirmedID), Tasks.await(profile.get(), 15, TimeUnit.SECONDS)
                .get(FieldPath.of("campsiteLists", RESERVED_CAMPSITES)))
            assertFalse(bookedID in entrant.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())

            assertFalse(cancel(database, entrant, unconfirmedID))
            assertTrue(unconfirmedID in entrant.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())
            assertEquals(listOf(unconfirmedID), Tasks.await(profile.get(), 15, TimeUnit.SECONDS)
                .get(FieldPath.of("campsiteLists", RESERVED_CAMPSITES)))
        } finally {
            app.delete()
        }
    }

    private fun cancel(database: DatabaseEntrants, entrant: Entrant, campsiteID: String): Boolean {
        val result = CompletableFuture<Boolean>()
        database.cancelSoloReservation(entrant, null, campsiteID) { result.complete(it) }
        return result.get(15, TimeUnit.SECONDS)
    }
}
