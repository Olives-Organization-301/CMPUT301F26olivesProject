package com.example.code.classes

/** Representation of an Administrator
 * Use: import com.example.code.classes.Administrator to use it in main files
 * @param username  name of admin user (Passed to username)
 * @param email     email of admin user (Used to log in user)
 * @param userID    userID to identify in database
 */
class Administrator(
    username: String = "",
    email: String = "",
    userID: String = ""
): User(username, email, userID) {


}
