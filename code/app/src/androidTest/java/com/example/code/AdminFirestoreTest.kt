package com.example.code

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.code.classes.AdminThemeColors
import com.example.code.classes.Alert
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.ChatMessage
import com.example.code.classes.Coordinates
import com.example.code.database.DatabaseCampsites
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests that touch Firestore: opening a campsite's reviews (read only), and checking that a sent
 * alert (US 03.08.01) and an owner message (US 03.12.01) show up in the admin Logs tab.
 * The log tests write one test alert and one test message and delete them in @After. If anything
 * is left behind, delete the "test_alert_1" alert and the "Test message body" message in the console.
 * Conversation: https://claude.ai/share/cdf52d32-f73c-4fc2-b19e-b7015e307051
 */
@RunWith(AndroidJUnit4::class)
class AdminFirestoreTest {
    @get:Rule
    val compose = createComposeRule()

    private val colors = AdminThemeColors(
        gradient = listOf(Color.White, Color.White),
        title = Color.Black, subtitle = Color.Gray, footer = Color.Black,
        primaryButton = Color.Blue, primaryText = Color.White,
        secondaryButton = Color.Gray, secondaryText = Color.White
    )

    private val appState = AppState()
    private val testAlert = Alert("test_alert_1", "Test notification title", "Test notification body", "test_entrant", "Test Owner")
    private val testMessage = ChatMessage(
        campsiteID = "no_such_camp", campsiteName = "Test Camp", sender = "Test Owner", timestamp = "",
        text = "Test message body", fromOwner = true, entrantID = "test_entrant", ownerID = "test_owner",
        automated = false, type = MESSAGE_TEXT, locationIndex = -1, sentAt = System.currentTimeMillis()
    )

    @After
    fun deleteTestData() {
        appState.alerts.deleteAlert(testAlert)
        if (testMessage.messageID.isNotBlank()) appState.chat.deleteMessage(testMessage.messageID)
    }

    @Test
    fun reviewsTabOpensACampsiteAndGoesBack() {
        val campsite = Campsite(
            name = "Pine Camp", ownerID = "owner_1", campsiteID = "no_such_camp",
            maxOccupancy = mutableListOf(4), price = 45.0f, rating = null,
            coordinates = mutableListOf(Coordinates("Canada", "Alberta", "Edmonton", "")),
            lotteryStartDate = null, lotteryEndDate = null
        )
        compose.setContent {
            ReviewsTab(
                campsites = listOf(campsite),
                campsiteDb = DatabaseCampsites(),
                askRemove = { _, _ -> },
                colors = colors
            )
        }
        compose.onNodeWithText("Pine Camp").performClick()
        compose.onNodeWithText("Reviews for Pine Camp").assertExists()
        compose.onNodeWithText("No reviews yet").assertExists()

        compose.onNodeWithText("← Back to campsites").performClick()
        compose.onNodeWithText("Pine Camp").assertExists()
    }

    @Test
    fun sentAlertAppearsInTheNotificationLog() {
        appState.alerts.addAlert(testAlert)
        compose.setContent { AdminMainSearchScreen(navController = rememberNavController(), appState = appState) }

        compose.onNodeWithText("Logs").performScrollTo().performClick()
        // The real list may be long, so scroll the lazy list to our alert
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Test notification title"))
        compose.onNodeWithText("Test notification body").assertExists()
    }

    @Test
    fun ownerMessageAppearsInTheMessageLog() {
        appState.chat.addMessage(testMessage)
        compose.setContent { AdminMainSearchScreen(navController = rememberNavController(), appState = appState) }

        compose.onNodeWithText("Logs").performScrollTo().performClick()
        compose.onNodeWithText("Messages").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Test message body"))
        compose.onNodeWithText("Test message body").assertExists()
    }
}