package com.example.code.database

import androidx.compose.runtime.mutableStateListOf
import com.example.code.classes.Administrator
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

/** A main database representing every Admin the system has
 * Used it to access, edit and set admins
 * added search function which check emails for log in (change this later to make it more secure)
 *
 * I Used Opus 5.5 to move this function
 * Prompt: "Can you move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
class DatabaseAdmins {
    private val db = Firebase.firestore
    private val adminsRef = db.collection("Admin")
    private val _admins = mutableStateListOf<Administrator>()

    val admins: List<Administrator> get() = _admins

    /**
     * Adds an admin to the local list (if they aren't already in it) and saves them to the
     * "Admin" collection, using their user ID as the document ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param admin The admin to add
     */
    fun addAdmin(admin: Administrator) {
        if (!_admins.any { it.getUserID() == admin.getUserID() }) {
            _admins.add(admin)
        }
        adminsRef.document(admin.getUserID()).set(admin)
    }

    /**
     * Changes an admin's username, both locally and in Firestore (overwrites the whole document).
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param admin       The admin to rename (its username is changed in place)
     * @param newUsername The new username
     */
    fun updateAdminUsername(admin: Administrator, newUsername: String) {
        admin.username = newUsername
        val index = _admins.indexOfFirst { it.getUserID() == admin.getUserID() }
        if (index != -1) {
            _admins[index] = admin
        }
        adminsRef.document(admin.getUserID()).set(admin)
    }

    /**
     * Removes an admin from the local list and deletes their Firestore document.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param admin The admin to delete (matched by user ID)
     */
    fun deleteAdmin(admin: Administrator) {
        _admins.removeAll { it.getUserID() == admin.getUserID() }
        adminsRef.document(admin.getUserID()).delete()
    }

    /**
     * Looks up one admin by their ID.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param adminID  The admin's user ID (their Firestore document ID)
     * @param onResult Called with the admin, or null if they don't exist or the read failed
     */
    fun searchAdmin(adminID: String, onResult: (Administrator?) -> Unit) {
        adminsRef.document(adminID).get()
            .addOnSuccessListener { doc ->
                val admin = doc.toObject(Administrator::class.java)
                if (admin != null) {
                    admin.setUserID(doc.id)
                }
                onResult(admin)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    /**
     * Looks up an admin by email (used for logging in). The comparison ignores case and spaces,
     * and also checks the older "Email" field. If the document can't be turned into an
     * Administrator, a basic one is built from its username and email instead.
     *
     * I Used Opus 5.5 to document and Move this function
     * Prompt: "Can you document and Move this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param email    The email to search for
     * @param onResult Called with the matching admin, or null if none matches or the read failed
     */
    fun searchAdminByEmail(email: String, onResult: (Administrator?) -> Unit) {
        val cleanEmail = email.trim().lowercase()
        adminsRef.get()
            .addOnSuccessListener { snapshot ->
                val matchingDoc = snapshot.documents.find { doc ->
                    val docEmail = doc.getString("email") ?: doc.getString("Email") ?: ""
                    docEmail.trim().lowercase() == cleanEmail
                }

                if (matchingDoc != null) {
                    val admin = matchingDoc.toObject(Administrator::class.java)
                    if (admin != null) {
                        admin.setUserID(matchingDoc.id)
                    } else {
                        val fallback = Administrator(
                            username = matchingDoc.getString("username") ?: cleanEmail.substringBefore("@"),
                            email = cleanEmail,
                            userID = matchingDoc.id
                        )
                        onResult(fallback)
                        return@addOnSuccessListener
                    }
                    onResult(admin)
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
}
