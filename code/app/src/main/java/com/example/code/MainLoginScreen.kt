package com.example.code

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.code.classes.AppState
import com.example.code.classes.Entrant
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.code.classes.HomeColors

/** # Search Screen
 *  Implementation of the Entrants' Login screen as seen in the Figma.
 *
 *  Prototype was gained from a Conversation with Android Studio's agent
 *  Prompt: "How do I Correctly Replicate this login screen"
 *
 */

private val LightColors = HomeColors(//sets the colors for light mode and dark modes
    gradient = listOf(Color(0xFFFFF8EE), Color(0xFFFDE8CB)),
    title = Color(0xFF2B1B17),
    subtitle = Color(0xFF7A6A62),
    footer = Color(0xFF1A1A1A),
    primaryButton = Color(0xFF45238A),
    primaryText = Color.White,
    secondaryButton = Color(0xFF6B49B0),
    secondaryText = Color.White
)

private val DarkColors = HomeColors(
    gradient = listOf(Color(0xFF101828), Color(0xFF1F2B45)),
    title = Color.White,
    subtitle = Color(0xFF9AA5BD),
    footer = Color.White,
    primaryButton = Color(0xFFFFB84D),
    primaryText = Color(0xFF1A1A1A),
    secondaryButton = Color(0xFFFFE7BF),
    secondaryText = Color(0xFF1A1A1A)
)

private val Pink = Color(0xFFE91E63)
//band aid login fix for now
/**
 * The app's first screen. "Sign up" and "Log in" both open a "Continue as" popup
 * (Admin / Entrant / Owner) that goes to that role's login screen, in sign-up mode if
 * "Sign up" was pressed.
 * Note: the anonymous-sign-in form below it never opens, because nothing sets `selected` to true.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param navController Navigation controller used to open the role's login screen
 * @param appState      The shared app state
 * @param darkTheme     True to use the dark colours (follows the phone's setting by default)
 */
@Composable
fun LoginScreen(
    navController: NavController,
    appState: AppState,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    var showRoleDialog by rememberSaveable { mutableStateOf(false) }
    // true when "Sign up" was pressed, so the role's login screen opens in sign-up mode
    var signingUp by rememberSaveable { mutableStateOf(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()

    LoginScreenContent(
        onSignUp = { signingUp = true; showRoleDialog = true },
        onLogIn = { signingUp = false; showRoleDialog = true },
        darkTheme = darkTheme
    )

    var selected by remember { mutableStateOf(false) }
    val newUser by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    if (showRoleDialog && backStackEntry?.destination?.route == "loginScreen") {
        AlertDialog(
            onDismissRequest = { showRoleDialog = false },
            confirmButton = {
                TextButton(onClick = { showRoleDialog = false }) { Text("Back") }
            },
            title = { Text("Continue as") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Admin" to "adminLogin",
                        "Entrant" to "entrantLogin",
                        "Owner" to "campsiteOwnerLogin"
                    ).forEach { (label, route) ->
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { navController.navigate("$route?signUp=$signingUp") }
                        ) { Text(label) }
                    }
                } // Role select block end
            }
        )
    }

    // Sign-up form for new users (shown as its own full-screen dialog)
    if (newUser && selected) {
        var newUsername by remember { mutableStateOf("") }
        var newEmail by remember { mutableStateOf("") }
        var newPhoneNumber by remember { mutableStateOf("") }
        var newName by remember { mutableStateOf("") }
        var newDOB by remember { mutableStateOf("") }

        Dialog(
            onDismissRequest = { selected = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(25.dp),
                ) {
                    TextField(
                        label = { Text("Username") },
                        value = newUsername,
                        onValueChange = { newUsername = it }
                    )
                    TextField(
                        label = { Text("Email") },
                        value = newEmail,
                        onValueChange = { newEmail = it }
                    )
                    TextField(
                        label = { Text("Phone Number") },
                        value = newPhoneNumber,
                        onValueChange = { newPhoneNumber = it }
                    )
                    TextField(
                        label = { Text("Name") },
                        value = newName,
                        onValueChange = { newName = it }
                    )
                    TextField(
                        label = { Text("Date of Birth") },
                        value = newDOB,
                        onValueChange = { newDOB = it }
                    )
                    Button(
                        onClick = {
                            signUp(appState, newUsername, newEmail, newPhoneNumber, newName, newDOB)
                            selected = false
                            navController.navigate("mainSearchScreen")
                        }
                    ) { Text("Enter") }
                }
            }
        }
    }

    // Returning user: navigate as a side effect, not directly during composition
    if (!newUser && selected) {
        LaunchedEffect(Unit) {
            selected = false
            navController.navigate("mainSearchScreen")
        }
    }

}

/**
 * The login screen's layout: the "fyreserve." title, a banner card, the Sign up and
 * Log in buttons, and the footer. Kept separate from [LoginScreen] so previews can show it.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param onSignUp        Called when "Sign up" is pressed
 * @param onLogIn         Called when "Log in" is pressed
 * @param onPrivacyPolicy Not used yet (the "Privacy policy" text isn't clickable)
 * @param darkTheme       True to use the dark colours
 */
@Composable
fun LoginScreenContent(
    onSignUp: () -> Unit = {},
    onLogIn: () -> Unit = {},
    onPrivacyPolicy: () -> Unit = {},
    darkTheme: Boolean = isSystemInDarkTheme()//checks for dark theme
) {
    val colors = if (darkTheme) DarkColors else LightColors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(colors.gradient))//fills the background with the gradient colours
            .systemBarsPadding()
    ) {
        Column(//adds the spacing  for the children vertically
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Section
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = buildAnnotatedString {//adds the fyreserve and the pink dot(has to be done seperately)
                        append("fyreserve")
                        withStyle(SpanStyle(color = Pink)) { append(".") }
                    },
                    style = TextStyle(
                        color = colors.title,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                )
                Text(
                    text = "your one-stop shop for campsite reservation",
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth(0.7f),
                    color = colors.subtitle,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Scenic Image Card Placeholder with Badge
            Box(
                modifier = Modifier//this is for the image that will be placed soon
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF2E4053), Color(0xFF1B2631))
                        )
                    )
            ) {
                Surface(
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopStart),
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "National Park Access",//the image that will be added soon.
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Buttons Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HomeButton("Sign up", colors.primaryButton, colors.primaryText, onSignUp)//login and signup buttons
                HomeButton("Log in", colors.secondaryButton, colors.secondaryText, onLogIn)
            }

            // Footer Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {//footers
                Text(
                    text = "© Olive Inc. 2026. All rights reserved",
                    color = colors.footer,
                    fontSize = 12.sp
                )
                Text(
                    text = "Privacy policy",

                    color = colors.footer,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}

/**
 * A full-width rounded button on the login screen.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param label     The button's text
 * @param container The button's colour
 * @param content   The text colour
 * @param onClick   Called when it's pressed
 */
@Composable
private fun HomeButton(
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Signs in to Firebase anonymously, then saves a new entrant under that anonymous user ID.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param appState       The app state (its entrant database)
 * @param newUsername    The new entrant's username
 * @param newEmail       Their email
 * @param newPhoneNumber Their phone number
 * @param newName        Their name
 * @param newDOB         Their date of birth
 */
fun signUp(appState: AppState, newUsername: String, newEmail: String, newPhoneNumber: String, newName: String, newDOB: String){
    Firebase.auth.signInAnonymously().addOnSuccessListener {
        val newUID = Firebase.auth.uid
        val newEntrant = Entrant(username = newUsername, email = newEmail, userID = newUID!!, phoneNumber = newPhoneNumber, name = newName, dateOfBirth = newDOB, profileImage = "")
        appState.entrants.addEntrant(newEntrant)
    }
}


/**
 * Android Studio preview of the login screen in light mode.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
@Preview(name = "Light Mode", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
fun LoginScreenLightPreview() {
    LoginScreenContent(darkTheme = false)
}

/**
 * Android Studio preview of the login screen in dark mode.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
@Preview(name = "Dark Mode", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
fun LoginScreenDarkPreview() {
    LoginScreenContent(darkTheme = true)
}
