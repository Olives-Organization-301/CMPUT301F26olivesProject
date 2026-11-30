package com.example.code

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.code.classes.AppState
import com.example.code.classes.Entrant
// Added the same functionality as the campsite owner's login screen
// Login screen colours
private val ScreenBackground = Color(0xFFFEF9F3)
private val FieldBackground = Color(0xFFF0E0D0)
private val ButtonBlue = Color(0xFF274690)
private val FieldLine = Color(0xFF333333)

/**
 * Login and sign-up screen for entrants. Entrants sign in with just an email (no password), or
 * with their device ID. Signing up also asks for a name; if it's left blank, the part of the
 * email before "@" is used. On success the entrant's ID is saved to [appState] and to the device
 * ([DeviceIdentity]), and the app opens the main search screen, removing this screen from the
 * back stack.
 *
 * @param navController used to go back, and to open the main search screen after logging in
 * @param appState current app state; [AppState.userID] and [AppState.role] are set on success,
 *        and its entrants database is used to look up and create accounts
 * @param startInSignUp true to open in sign-up mode (from the "Sign up" button), false for login
 */
@Composable
fun EntrantLoginScreen(
    navController: NavController,
    appState: AppState,
    startInSignUp: Boolean = false  // true when opened from the "Sign up" button
) {
    val context = LocalContext.current
    var entrantEmail by remember { mutableStateOf("") }
    var entrantName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(startInSignUp) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    /** Signs up (isSignUp) or logs in with [email]. [username] is only used for a new account.
     *  [deviceLogin] only changes the error messages: "Sign up with Device ID" uses the
     *  device ID as both the email and the username, so it shares this same flow.
     *  Prompt: "Can you
     *
     *  @param email email to look up, already trimmed and lowercased (or the device ID)
     *  @param username name for a new account; ignored when logging in
     *  @param deviceLogin true for the Device ID buttons; only changes the error messages
     */
    fun submit(email: String, username: String, deviceLogin: Boolean = false) {
        appState.entrants.searchEntrantsByEmail(email) { existing ->
            mainHandler.post {
                if (isSignUp) {
                    if (existing != null) {
                        errorMessage = if (deviceLogin) "This device already has an account. Log in with Device ID." else "exists"
                    } else {
                        // Prevent Deleting an Alt account causing to delete every account stored in a device
                        // Always generate a fresh ID for a new account. getOrCreate() returned
                        // whatever ID was last saved on this device (e.g. the previously logged-in
                        // account), so a new sign-up overwrote that account's Firestore document.
                        val newID = java.util.UUID.randomUUID().toString()
                        val newEntrant = Entrant(
                            username = username,
                            email = email,
                            userID = newID,
                            profileImage = ""   // No profile picture yet
                        )
                        appState.entrants.addEntrant(newEntrant)
                        appState.userID = newEntrant.getUserID()
                        appState.role = "entrant"
                        DeviceIdentity.saveEntrantId(context, newEntrant.getUserID())
                        navController.navigate("mainSearchScreen") {
                            popUpTo(ENTRANT_LOGIN_ROUTE) { inclusive = true }
                        }
                    }
                } else {
                    if (existing != null) {
                        appState.userID = existing.getUserID()
                        appState.role = "entrant"
                        DeviceIdentity.saveEntrantId(context, existing.getUserID())
                        navController.navigate("mainSearchScreen") {
                            popUpTo(ENTRANT_LOGIN_ROUTE) { inclusive = true }
                        }
                    } else {
                        errorMessage = if (deviceLogin) "No account for this device yet. Sign up with Device ID." else "does not exist"
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TextButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("Back", color = ButtonBlue)
        }

        Text(
            text = if (isSignUp) "Entrant Sign Up" else "Entrant Login",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Spacer(Modifier.height(36.dp))

        if (isSignUp) {
            LoginField(
                label = "Entrant Name",
                value = entrantName,
                onValueChange = { entrantName = it },
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(16.dp))
        }

        LoginField(
            label = "Entrant Email (No password required)",
            value = entrantEmail,
            onValueChange = { entrantEmail = it },
            keyboardType = KeyboardType.Email
        )

        if (errorMessage != null) {
            Spacer(Modifier.height(12.dp))
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
        }

        Spacer(Modifier.height(36.dp))

        Button(
            onClick = {
                val cleanEmail = entrantEmail.trim().lowercase()
                if (cleanEmail.isBlank()) {
                    errorMessage = "Please enter an email."
                    return@Button
                }
                submit(cleanEmail, entrantName.ifBlank { cleanEmail.substringBefore("@") })
            },
            modifier = Modifier
                .width(243.dp)
                .height(50.dp),
            shape = RoundedCornerShape(25.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ButtonBlue)
        ) {
            Text(if (isSignUp) "Sign Up" else "Log in", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }

        Spacer(Modifier.height(16.dp))

        TextButton(onClick = { isSignUp = !isSignUp; errorMessage = null }) {
            Text(if (isSignUp) "Already have an account? Log in" else "Don't have an account? Sign up", color = ButtonBlue)
        }

        // Device ID account: the device ID is used as both the email and the username
        TextButton(onClick = {
            errorMessage = null
            val deviceID = DeviceIdentity.deviceID(context)
            submit(deviceID, deviceID, deviceLogin = true)
        }) {
            Text(if (isSignUp) "Sign up with Device ID" else "Log in with Device ID", color = ButtonBlue)
        }
    }
}

/**
 * A labelled text field in the login screen's style, with a clear (✕) button at the end.
 *
 * @param label text shown above the field
 * @param value current text in the field
 * @param onValueChange called with the new text when the user types, or with "" when the clear
 *        button is pressed
 * @param keyboardType keyboard to show (e.g. [KeyboardType.Email] for the email field)
 */
@Composable
private fun LoginField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1A1A1A)
        )
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp),
            singleLine = true,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            trailingIcon = {
                IconButton(onClick = { onValueChange("") }) {
                    CancelIcon(tint = FieldLine)
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = FieldBackground,
                unfocusedContainerColor = FieldBackground,
                focusedIndicatorColor = ButtonBlue,
                unfocusedIndicatorColor = FieldLine,
                cursorColor = ButtonBlue
            )
        )
    }
}

/**
 * Draws the clear-field icon: a 26dp circle outline with an ✕ inside.
 *
 * @param tint colour of the circle and the ✕
 */
@Composable
private fun CancelIcon(tint: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 2.dp.toPx()
        val d = size.minDimension * 0.18f
        drawCircle(
            color = tint,
            radius = size.minDimension / 2f - stroke / 2f,
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(center.x - d, center.y - d),
            end = Offset(center.x + d, center.y + d),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(center.x + d, center.y - d),
            end = Offset(center.x - d, center.y + d),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
