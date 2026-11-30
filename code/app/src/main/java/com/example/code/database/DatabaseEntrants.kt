package com.example.code.database

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.Entrant
import com.example.code.classes.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.example.code.ACTIVE_CAMPSITES
import com.example.code.PAST_CAMPSITES
import com.example.code.RESERVED_CAMPSITES
import com.example.code.WAITING_LIST
import com.example.code.reservationCancellationMessages

/** Database of Entrants, representing the Entrants' screens
 * The "Entrants" collection is mirrored into [entrants] by a snapshot listener.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param db connect to Firebase API
 */
class DatabaseEntrants(private val db: FirebaseFirestore = Firebase.firestore) {

    /** The "Entrants" collection, and the local copy of every entrant kept in sync with it
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     */
    private val entrantsRef = db.collection("Entrants")
    private val _entrants = mutableStateListOf<Entrant>()

    val entrants: List<Entrant> get() = _entrants
    internal var reservationArchiveVersion by mutableIntStateOf(0)
        private set

    /**
     * Builds an [Entrant] from their Firestore document, including their campsite lists.
     * The profile picture is left blank here; [searchEntrants] loads it from the "images" collection.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param doc The entrant's document
     * @return The entrant (missing fields become blank, username falls back to name, then the ID)
     */
    private fun docToEntrant(doc: DocumentSnapshot): Entrant {
        val entrant = Entrant(
            username = doc.getString("username") ?: doc.getString("name") ?: doc.id,
            email = doc.getString("email") ?: doc.getString("Email") ?: "",
            userID = doc.id,
            phoneNumber = doc.getString("phoneNumber") ?: "",
            description = doc.getString("description") ?: "",
            name = doc.getString("name") ?: "",
            dateOfBirth = doc.getString("dateOfBirth") ?: "",
            wantsNotifications = doc.getBoolean("wantsNotifications") ?: true,
            profileImage = "" // Loaded strictly via scoped images query to ensure device/entrant isolation
        )
        val lists = doc.get("campsiteLists") as? Map<*, *>
        lists?.forEach { (key, value) ->
            if (key is String) {
                entrant.campsiteLists[key] =
                    (value as? List<*>)?.filterIsInstance<String>()?.toMutableList() ?: mutableListOf()
            }
        }
        return entrant
    }

    init {
        entrantsRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "entrants listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.map { doc ->
                docToEntrant(doc)
            }
            _entrants.clear()
            _entrants.addAll(list)
            android.util.Log.d("DB", "Entrants loaded: ${_entrants.size}")
        }
    }

    /**
     * Reads every entrant once and replaces the local list with them.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param onResult Called with every entrant (empty if the read failed)
     */
    fun fetchAllEntrants(onResult: (List<Entrant>) -> Unit) {
        entrantsRef.get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.map { doc ->
                    docToEntrant(doc)
                }
                _entrants.clear()
                _entrants.addAll(list)
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    /**
     * Adds an entrant to the local list (if they aren't already in it) and saves the whole object
     * to Firestore, using their user ID as the document ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant The entrant to add
     */
    fun addEntrant(entrant: Entrant) {
        if (!_entrants.any { it.getUserID() == entrant.getUserID() }) {
            _entrants.add(entrant)
        }
        entrantsRef.document(entrant.getUserID()).set(entrant)
    }

    /**
     * Changes an entrant's username, both locally and in Firestore (only that field is updated).
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant     The entrant to rename (its username is changed in place)
     * @param newUsername The new username
     */
    fun updateEntrantUsername(entrant: Entrant, newUsername: String) {
        entrant.username = newUsername
        val index = _entrants.indexOfFirst { it.getUserID() == entrant.getUserID() }
        if (index != -1) {
            _entrants[index] = entrant
        }
        entrantsRef.document(entrant.getUserID()).update("username", newUsername)
    }

    /**
     * Removes an entrant from the local list and deletes their Firestore document.
     * Call [DatabaseCampsites.removeEntrantFromAllCampsites] too so no campsite keeps their ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant The entrant to delete (matched by user ID)
     */
    fun deleteEntrant(entrant: Entrant) {
        _entrants.removeAll { it.getUserID() == entrant.getUserID() }
        entrantsRef.document(entrant.getUserID()).delete()
    }

    // Strictly search entrant and load profile image scoped ONLY to this entrantID from images collection
    /**
     * Looks up one entrant by ID, then attaches their latest profile picture from the "images"
     * collection. If the image lookup fails, the entrant is still returned without a picture.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrantID The entrant's user ID (their Firestore document ID)
     * @param onResult  Called with the entrant, or null if they don't exist or the read failed
     */
    fun searchEntrants(entrantID: String, onResult: (Entrant?) -> Unit) {
        entrantsRef.document(entrantID).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val entrant = docToEntrant(doc)
                    db.collection("images")
                        .whereEqualTo("entrantID", entrantID)
                        .get()
                        .addOnSuccessListener { imgSnap ->
                            val latestImgDoc = imgSnap.documents.maxByOrNull { it.getLong("timestamp") ?: 0L }
                            val pfpData = latestImgDoc?.getString("imageData") ?: latestImgDoc?.getString("profileImage")
                            if (!pfpData.isNullOrBlank() && latestImgDoc?.getString("entrantID") == entrantID) {
                                entrant.profileImage = pfpData
                            } else {
                                entrant.profileImage = ""
                            }
                            onResult(entrant)
                        }
                        .addOnFailureListener {
                            entrant.profileImage = ""
                            onResult(entrant)
                        }
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    /**
     * Looks up an entrant by email (used for logging in). The comparison ignores case and spaces,
     * and also checks the older "Email" field. A match is then fully loaded with [searchEntrants].
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param email    The email to search for
     * @param onResult Called with the matching entrant, or null if none matches or the read failed
     */
    fun searchEntrantsByEmail(email: String, onResult: (Entrant?) -> Unit) {
        val cleanEmail = email.trim().lowercase()
        entrantsRef.get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val docEmail = doc.getString("email") ?: doc.getString("Email") ?: ""
                    docEmail.trim().lowercase() == cleanEmail
                }

                if (matchingDoc != null) {
                    val entrant = docToEntrant(matchingDoc).also { if (it.email.isBlank()) it.email = cleanEmail }
                    searchEntrants(entrant.getUserID()) { fullyLoaded ->
                        onResult(fullyLoaded ?: entrant)
                    }
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    /**
     * Saves an entrant's editable profile fields (username, email, name, date of birth, phone
     * number, description, notification setting). Uses update() on just those fields, so their
     * campsite lists and reservations are never overwritten.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant The entrant with their updated fields
     */
    fun updateEntrant(entrant: Entrant) {
        val index = _entrants.indexOfFirst { it.getUserID() == entrant.getUserID() }
        if (index != -1) {
            _entrants[index] = entrant
        }
        entrantsRef.document(entrant.getUserID())
            .update(
                mapOf(
                    "username" to entrant.username,
                    "email" to entrant.email,
                    "name" to entrant.name,
                    "dateOfBirth" to entrant.dateOfBirth,
                    "phoneNumber" to entrant.phoneNumber,
                    "description" to entrant.description,
                    "wantsNotifications" to entrant.wantsNotifications
                )
            )
            .addOnFailureListener { e ->
                android.util.Log.e("DB", "updateEntrant failed for ${entrant.getUserID()}", e)
            }
    }

    /**
     * Adds a campsite to one of the entrant's lists, both locally and in Firestore
     * (arrayUnion, so it's never added twice).
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant    The entrant
     * @param listKey    Which list, e.g. WAITING_LIST or ACTIVE_CAMPSITES
     * @param campsiteID The campsite to add
     * @param onComplete Called with true if it was saved
     */
    fun addEntrantCampsite(
        entrant: Entrant,
        listKey: String,
        campsiteID: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        entrant.addCampsite(listKey, campsiteID)
        entrantsRef.document(entrant.getUserID())
            .update(FieldPath.of("campsiteLists", listKey), FieldValue.arrayUnion(campsiteID))
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                android.util.Log.e("DB", "addEntrantCampsite failed for ${entrant.getUserID()}", e)
                onComplete(false)
            }
    }

    /**
     * Moves a campsite from one of the entrant's lists to another, both locally and in
     * Firestore (one update, so it's never on both lists or neither). Creates the target list if needed.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant    The entrant
     * @param fromKey    The list it's moved out of
     * @param toKey      The list it's moved into
     * @param campsiteID The campsite to move
     * @param onComplete Called with true if it was saved
     */
    fun moveEntrantCampsite(
        entrant: Entrant,
        fromKey: String,
        toKey: String,
        campsiteID: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        entrant.removeCampsite(fromKey, campsiteID)
        entrant.addNewList(toKey)
        entrant.addCampsite(toKey, campsiteID)

        entrantsRef.document(entrant.getUserID())
            .update(
                FieldPath.of("campsiteLists", fromKey), FieldValue.arrayRemove(campsiteID),
                FieldPath.of("campsiteLists", toKey), FieldValue.arrayUnion(campsiteID)
            )
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                android.util.Log.e("DB", "moveEntrantCampsite failed for ${entrant.getUserID()}", e)
                onComplete(false)
            }
    }

    /** US 02.11.01. Reject stale acknowledgements and save the acknowledgement with the booking.
     *
     * In one transaction: refuses if the campsite's published rules changed since the entrant
     * read them; otherwise saves the stay dates and acknowledged rules for that location, moves the
     * campsite into Reserved Campsites (out of every other list), and adds the confirmation message.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant           The entrant reserving (their lists are updated locally on success)
     * @param message           The reservation message, with the campsiteID, locationIndex and stayDates
     * @param acknowledgedRules The rules the entrant agreed to (must match the published ones)
     * @param onComplete        Called with true if the reservation was saved
     */
    internal fun confirmStay(
        entrant: Entrant,
        message: ChatMessage,
        acknowledgedRules: List<String>,
        onComplete: (Boolean) -> Unit,
    ) {
        val campsiteID = message.campsiteID
        val campsiteRef = db.collection("campsites").document(campsiteID)
        val ref = entrantsRef.document(entrant.getUserID())
        val messageRef = db.collection("messages").document()
        val revision = FieldPath.of("reservationRevision", campsiteID)
        val dates = FieldPath.of("reservationDates", campsiteID, message.locationIndex.toString())
        val rulesAtBooking = FieldPath.of("reservationAcknowledgedRules", campsiteID, message.locationIndex.toString())
        db.runTransaction { transaction ->
            val campsite = transaction.get(campsiteRef)
            val publishedRules = (campsite.get("rules") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (!campsite.exists() || publishedRules != acknowledgedRules) return@runTransaction false

            val snapshot = transaction.get(ref)
            val previous = snapshot.get(dates) as? List<*>
            val previousRules = snapshot.get(rulesAtBooking) as? List<*>
            val previousRevision = (snapshot.get(revision) as? Number)?.toLong() ?: 0L
            val reserved = snapshot.get(FieldPath.of("campsiteLists", RESERVED_CAMPSITES)) as? List<*>
            if (message.stayDates != previous || acknowledgedRules != previousRules ||
                reserved?.contains(campsiteID) != true) {
                val sentAt = maxOf(message.sentAt, previousRevision + 1)
                transaction.update(ref,
                    dates, message.stayDates,
                    rulesAtBooking, acknowledgedRules,
                    revision, sentAt,
                    FieldPath.of("campsiteLists", ACTIVE_CAMPSITES), FieldValue.arrayRemove(campsiteID),
                    FieldPath.of("campsiteLists", WAITING_LIST), FieldValue.arrayRemove(campsiteID),
                    FieldPath.of("campsiteLists", PAST_CAMPSITES), FieldValue.arrayRemove(campsiteID),
                    FieldPath.of("campsiteLists", RESERVED_CAMPSITES), FieldValue.arrayUnion(campsiteID)
                )
                transaction.set(messageRef, message.copy(
                    messageID = messageRef.id, sentAt = sentAt, rulesAcknowledged = true
                ))
            }
            true
        }.addOnSuccessListener { saved ->
            if (!saved) {
                onComplete(false)
                return@addOnSuccessListener
            }
            entrant.removeCampsite(ACTIVE_CAMPSITES, campsiteID)
            entrant.removeCampsite(WAITING_LIST, campsiteID)
            entrant.removeCampsite(PAST_CAMPSITES, campsiteID)
            entrant.addCampsite(RESERVED_CAMPSITES, campsiteID)
            onComplete(true)
        }.addOnFailureListener { error ->
            android.util.Log.e("DB", "Could not confirm reservation for $campsiteID", error)
            onComplete(false)
        }
    }

    /** Cancel a solo reservation using server decisions and one atomic Firestore transaction.
     * Reading from the server avoids treating an unfinished chat snapshot as an empty booking.
     * If the profile changed while messages were loading, the caller can retry with fresh data.
     *
     * Prompt: "fix the bugs of the pr after merging, and then create a pr of the fixed with
     * appropriate documentation"
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant    The entrant cancelling (their Reserved list is updated locally on success)
     * @param campsite   The campsite, if it's loaded (used to name locations in the messages)
     * @param campsiteID The campsite whose reservation is cancelled
     * @param onComplete Called with true if it was cancelled; false if there was nothing to cancel,
     *                   the profile changed meanwhile (retry), or a read/write failed
     */
    internal fun cancelSoloReservation(
        entrant: Entrant,
        campsite: com.example.code.classes.Campsite?,
        campsiteID: String,
        onComplete: (Boolean) -> Unit,
    ) {
        val entrantID = entrant.getUserID()
        val profileRef = entrantsRef.document(entrantID)
        val messagesRef = db.collection("messages")
        val reservedPath = FieldPath.of("campsiteLists", RESERVED_CAMPSITES)
        val revisionPath = FieldPath.of("reservationRevision", campsiteID)

        profileRef.get(Source.SERVER).addOnSuccessListener { profile ->
            val reserved = profile.get(reservedPath) as? List<*>
            if (reserved?.contains(campsiteID) != true) {
                onComplete(false)
                return@addOnSuccessListener
            }
            val initialRevision = (profile.get(revisionPath) as? Number)?.toLong() ?: 0L
            messagesRef.whereEqualTo("entrantID", entrantID)
                .whereEqualTo("campsiteID", campsiteID)
                .get(Source.SERVER)
                .addOnSuccessListener { snapshot ->
                    val messages = snapshot.documents.mapNotNull { document ->
                        runCatching { document.toObject(ChatMessage::class.java) }
                            .onFailure { android.util.Log.e("DB", "Could not read reservation message ${document.id}", it) }
                            .getOrNull()
                    }
                    val cancellations = reservationCancellationMessages(
                        messages, campsite, maxOf(System.currentTimeMillis(), initialRevision + 1)
                    )
                    if (cancellations.isEmpty()) {
                        onComplete(false)
                        return@addOnSuccessListener
                    }
                    val refs = cancellations.map { messagesRef.document() }
                    db.runTransaction { transaction ->
                        val current = transaction.get(profileRef)
                        val currentReserved = current.get(reservedPath) as? List<*>
                        val currentRevision = (current.get(revisionPath) as? Number)?.toLong() ?: 0L
                        if (currentReserved?.contains(campsiteID) != true || currentRevision != initialRevision) {
                            return@runTransaction false
                        }
                        transaction.update(profileRef,
                            reservedPath, FieldValue.arrayRemove(campsiteID),
                            revisionPath, cancellations.last().sentAt
                        )
                        cancellations.zip(refs).forEach { (message, ref) ->
                            transaction.set(ref, message.copy(messageID = ref.id))
                        }
                        true
                    }.addOnSuccessListener { saved ->
                        if (saved) entrant.removeCampsite(RESERVED_CAMPSITES, campsiteID)
                        onComplete(saved)
                    }.addOnFailureListener { error ->
                        android.util.Log.e("DB", "Could not cancel reservation for $campsiteID", error)
                        onComplete(false)
                    }
                }.addOnFailureListener { error ->
                    android.util.Log.e("DB", "Could not load reservation messages for $campsiteID", error)
                    onComplete(false)
                }
        }.addOnFailureListener { error ->
            android.util.Log.e("DB", "Could not load entrant reservation for $campsiteID", error)
            onComplete(false)
        }
    }

    /**
     * Moves a finished reservation from Reserved Campsites to Past Campsites. Only happens if
     * it's still reserved and hasn't been changed since [revision] (so a newer booking isn't
     * archived by mistake). Bumps reservationArchiveVersion so screens can refresh.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant    The entrant (their lists are updated locally if it's moved)
     * @param campsiteID The campsite whose stay has ended
     * @param revision   The reservationRevision the caller saw when it decided the stay ended
     */
    internal fun archiveReservation(entrant: Entrant, campsiteID: String, revision: Long) {
        val ref = entrantsRef.document(entrant.getUserID())
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            val reserved = snapshot.get(FieldPath.of("campsiteLists", RESERVED_CAMPSITES)) as? List<*>
            val currentRevision = (snapshot.get(FieldPath.of("reservationRevision", campsiteID)) as? Number)?.toLong()
            if (reserved?.contains(campsiteID) != true || currentRevision != revision) return@runTransaction false
            transaction.update(ref,
                FieldPath.of("campsiteLists", RESERVED_CAMPSITES), FieldValue.arrayRemove(campsiteID),
                FieldPath.of("campsiteLists", PAST_CAMPSITES), FieldValue.arrayUnion(campsiteID)
            )
            true
        }.addOnSuccessListener { moved ->
            if (moved) {
                entrant.removeCampsite(RESERVED_CAMPSITES, campsiteID)
                entrant.addCampsite(PAST_CAMPSITES, campsiteID)
                reservationArchiveVersion++
            }
        }.addOnFailureListener { error ->
            android.util.Log.e("DB", "Could not archive reservation for $campsiteID", error)
        }
    }

    /**
     * Removes a campsite from one of the entrant's lists, both locally and in Firestore.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrant    The entrant
     * @param listKey    Which list to remove it from
     * @param campsiteID The campsite to remove
     */
    fun removeEntrantCampsite(entrant: Entrant, listKey: String, campsiteID: String) {
        entrant.removeCampsite(listKey, campsiteID)
        entrantsRef.document(entrant.getUserID())
            .update(FieldPath.of("campsiteLists", listKey), FieldValue.arrayRemove(campsiteID))
    }
}
