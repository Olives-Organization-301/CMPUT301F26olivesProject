package com.example.code.classes

/**
 * Represents abstract user; or the actors in general
 * Has a few get and set functions for usage in the ID
 * @param username user's name (Custom name, not given name)
 * @param email    email for entry
 * @param userID   ID for database storage
 */
abstract class User(
    var username: String = "",
    var email: String = "",
    private var userID: String = "",
) {
    // Getter and Setters
    fun getUserID(): String = userID
    fun setUserID(id: String) { userID = id }
}
