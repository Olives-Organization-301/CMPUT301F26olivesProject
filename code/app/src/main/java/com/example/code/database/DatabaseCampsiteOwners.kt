package com.example.code.database

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.CampsiteOwner
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.SetOptions

/** Database used to let campsite owners persist in the database
 *
 * The "CampsiteOwners" collection is mirrored into [campsiteOwners] by a snapshot listener.
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
class DatabaseCampsiteOwners {
    private val db = Firebase.firestore
    private val campsiteOwnersRef = db.collection("CampsiteOwners")
    private val _campsiteOwners = mutableStateListOf<CampsiteOwner>()

    val campsiteOwners: List<CampsiteOwner> get() = _campsiteOwners

    init {
        campsiteOwnersRef.addSnapshotListener { snapshots, error ->
            if (error != null) {
                android.util.Log.e("DB", "owners listener failed", error)
                return@addSnapshotListener
            }
            if (snapshots == null) return@addSnapshotListener
            val list = snapshots.documents.map { doc ->
                val owner = doc.toObject(CampsiteOwner::class.java) ?: CampsiteOwner()
                owner.setUserID(doc.id)
                owner
            }
            _campsiteOwners.clear()
            _campsiteOwners.addAll(list)
            android.util.Log.d("DB", "Owners loaded: ${_campsiteOwners.size}")
        }
    }

    /**
     * Reads every campsite owner from Firestore once and replaces the local list with them.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param onResult Called with every owner (empty if the read failed)
     */
    fun fetchAllOwners(onResult: (List<CampsiteOwner>) -> Unit) {
        campsiteOwnersRef.get()
            .addOnSuccessListener { snapshot ->
                val list = snapshot.documents.map { doc ->
                    val owner = doc.toObject(CampsiteOwner::class.java) ?: CampsiteOwner()
                    owner.setUserID(doc.id)
                    owner
                }
                _campsiteOwners.clear()
                _campsiteOwners.addAll(list)
                onResult(list)
            }
            .addOnFailureListener {
                onResult(emptyList())
            }
    }

    /**
     * Adds an owner to the local list (if they aren't already in it) and saves them to Firestore,
     * using their user ID as the document ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param campsiteOwner The owner to add
     */
    fun addCampsiteOwner(campsiteOwner: CampsiteOwner) {
        if (!_campsiteOwners.any { it.getUserID() == campsiteOwner.getUserID() }) {
            _campsiteOwners.add(campsiteOwner)
        }
        campsiteOwnersRef.document(campsiteOwner.getUserID()).set(campsiteOwner)
    }

    /**
     * Saves an owner's changes. Uses a merge, so fields that aren't on the object
     * (e.g. defaultCampsiteRules) are kept.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param owner The owner with their updated fields
     */
    fun updateCampsiteOwner(owner: CampsiteOwner) {
        val index = _campsiteOwners.indexOfFirst { it.getUserID() == owner.getUserID() }
        if (index != -1) {
            _campsiteOwners[index] = owner
        }
        campsiteOwnersRef.document(owner.getUserID()).set(owner, SetOptions.merge())
    }

    /**
     * Changes an owner's username, both locally and in Firestore (merged, other fields are kept).
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param campsiteOwner The owner to rename (its username is changed in place)
     * @param newUsername   The new username
     */
    fun updateCampsiteOwnerUsername(campsiteOwner: CampsiteOwner, newUsername: String) {
        campsiteOwner.username = newUsername
        val index = _campsiteOwners.indexOfFirst { it.getUserID() == campsiteOwner.getUserID() }
        if (index != -1) {
            _campsiteOwners[index] = campsiteOwner
        }
        campsiteOwnersRef.document(campsiteOwner.getUserID()).set(campsiteOwner, SetOptions.merge())
    }

    /**
     * Removes an owner from the local list and deletes their Firestore document.
     * Their campsites and images are not deleted here.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param campsiteOwner The owner to delete (matched by user ID)
     */
    fun deleteCampsiteOwner(campsiteOwner: CampsiteOwner) {
        _campsiteOwners.removeAll { it.getUserID() == campsiteOwner.getUserID() }
        campsiteOwnersRef.document(campsiteOwner.getUserID()).delete()
    }

    /** Loads the template saved by this owner's last successful campsite creation.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param ownerID The owner's user ID
     * @return A Task with the owner's saved rules (empty if they have none)
     */
    fun getDefaultCampsiteRules(ownerID: String) =
        campsiteOwnersRef.document(ownerID).get().continueWith { result ->
            (result.result.get("defaultCampsiteRules") as? List<*>)?.filterIsInstance<String>().orEmpty()
        }

    // Search for campsite owner by document ID
    /**
     * Looks up one owner by ID, then attaches their latest profile picture from the "images"
     * collection (images tied to a campsite are skipped). If the image lookup fails, the owner
     * is still returned, just without a picture.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param ownerID  The owner's user ID (their Firestore document ID)
     * @param onResult Called with the owner, or null if they don't exist or the read failed
     */
    fun searchCampsiteOwner(ownerID: String, onResult: (CampsiteOwner?) -> Unit) {
        campsiteOwnersRef.document(ownerID).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val owner = doc.toObject(CampsiteOwner::class.java)
                    if (owner != null) {
                        owner.setUserID(doc.id)
                        // Scope image to this owner using campsiteownerID
                        db.collection("images")
                            .whereEqualTo("campsiteownerID", ownerID)
                            .get()
                            .addOnSuccessListener { imgSnap ->
                                val latestImgDoc = imgSnap.documents
                                    .filterNot { it.contains("campsiteID") }
                                    .maxByOrNull { it.getLong("timestamp") ?: 0L }
                                val pfpData = latestImgDoc?.getString("imageData") ?: latestImgDoc?.getString("profileImage")
                                if (!pfpData.isNullOrBlank() && latestImgDoc?.getString("campsiteownerID") == ownerID) {
                                    owner.profileImage = pfpData
                                }
                                onResult(owner)
                            }
                            .addOnFailureListener {
                                onResult(owner)
                            }
                    } else {
                        onResult(null)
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
     * Looks up an owner by email (used for logging in). The comparison ignores case and spaces,
     * and also checks the older "Email" field. A match is then fully loaded with
     * [searchCampsiteOwner] so it includes their profile picture.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param email    The email to search for
     * @param onResult Called with the matching owner, or null if none matches or the read failed
     */
    fun searchCampsiteOwnerByEmail(email: String, onResult: (CampsiteOwner?) -> Unit) {
        val cleanEmail = email.trim().lowercase()
        campsiteOwnersRef.get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val docEmail = doc.getString("email") ?: doc.getString("Email") ?: ""
                    docEmail.trim().lowercase() == cleanEmail
                }

                if (matchingDoc != null) {
                    val owner = matchingDoc.toObject(CampsiteOwner::class.java)
                    if (owner != null) {
                        owner.setUserID(matchingDoc.id)
                        searchCampsiteOwner(owner.getUserID()) { fullyLoaded ->
                            onResult(fullyLoaded ?: owner)
                        }
                    } else {
                        val fallback = CampsiteOwner(
                            username = matchingDoc.getString("username") ?: cleanEmail.substringBefore("@"),
                            email = cleanEmail,
                            userID = matchingDoc.id
                        )
                        onResult(fallback)
                    }
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
}
