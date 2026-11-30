package com.example.code

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.code.classes.AdminThemeColors
import com.example.code.classes.Campsite
import com.example.code.classes.Coordinates
import com.example.code.classes.LogEntry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the admin tabs: browsing and removing campsites, US 03.06.01 / US 03.03.01 (images),
 * US 03.08.01 / US 03.12.01 (logs). These use plain data only, no database.
 * Conversation: https://claude.ai/share/cdf52d32-f73c-4fc2-b19e-b7015e307051
 */
@RunWith(AndroidJUnit4::class)
class AdminTabsTest {
    @get:Rule
    val compose = createComposeRule()

    private val colors = AdminThemeColors(
        gradient = listOf(Color.White, Color.White),
        title = Color.Black, subtitle = Color.Gray, footer = Color.Black,
        primaryButton = Color.Blue, primaryText = Color.White,
        secondaryButton = Color.Gray, secondaryText = Color.White
    )

    private fun samplePhoto(): String {
        val bitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.MAGENTA)
        return try { requireNotNull(encodeCampsitePhoto(bitmap)) } finally { bitmap.recycle() }
    }

    private fun campsite(id: String, name: String, photo: String? = null) = Campsite(
        name = name, ownerID = "owner_1", campsiteID = id,
        maxOccupancy = mutableListOf(4), price = 45.0f, rating = null,
        coordinates = mutableListOf(Coordinates("Canada", "Alberta", "Edmonton", "")),
        detailsImage = photo, thumbnailImage = photo,
        lotteryStartDate = null, lotteryEndDate = null
    )

    @Test
    fun topTabsShowEveryTabAndReportTheSelection() {
        var picked = ""
        compose.setContent { TopTabs(selected = "Campsites", onSelect = { picked = it }, colors = colors) }

        listOf("User Database", "Campsites", "Images", "Reviews", "Logs").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNodeWithText("Logs").performScrollTo().performClick()   // the row scrolls sideways
        assertEquals("Logs", picked)
    }

    @Test
    fun campsiteCardShowsDetailsAndRemoves() {
        var removedID: String? = null
        compose.setContent {
            CampsitesTab(listOf(campsite("1", "Pine Camp")), onRemove = { removedID = it.campsiteID }, colors = colors)
        }
        compose.onNodeWithText("Pine Camp").assertExists()
        compose.onNodeWithText("Edmonton, Canada").assertExists()
        compose.onNodeWithText("Remove").performClick()
        assertEquals("1", removedID)
    }

    @Test
    fun imagesTabListsOnlyCampsitesWithPhotosAndRemovesTheChosenOne() {
        var removedID: String? = null
        compose.setContent {
            ImagesTab(
                campsites = listOf(campsite("1", "Pine Camp", samplePhoto()), campsite("2", "Bare Camp")),
                onRemove = { removedID = it.campsiteID },
                colors = colors
            )
        }
        compose.onNodeWithText("Pine Camp").assertExists()
        compose.onNodeWithText("Bare Camp").assertDoesNotExist()

        compose.onNodeWithText("Remove").performClick()
        assertEquals("1", removedID)
    }

    @Test
    fun imagesTabShowsEmptyStateWhenNoPhotosExist() {
        compose.setContent {
            ImagesTab(campsites = listOf(campsite("2", "Bare Camp")), onRemove = {}, colors = colors)
        }
        compose.onNodeWithText("No uploaded images").assertExists()
    }

    @Test
    fun logsTabSwitchesBetweenNotificationsAndMessages() {
        compose.setContent {
            LogsTab(
                notifications = listOf(LogEntry("Draw results", "You won", "To: Sam")),
                messages = listOf(LogEntry("Alex → Sam", "See you Friday", "Pine Camp")),
                colors = colors
            )
        }
        compose.onNodeWithText("Draw results").assertExists()
        compose.onNodeWithText("See you Friday").assertDoesNotExist()

        compose.onNodeWithText("Messages").performClick()
        compose.onNodeWithText("See you Friday").assertExists()
        compose.onNodeWithText("Draw results").assertDoesNotExist()
    }

    @Test
    fun logsTabShowsEmptyStatesForBothViews() {
        compose.setContent { LogsTab(notifications = emptyList(), messages = emptyList(), colors = colors) }
        compose.onNodeWithText("No notifications logged").assertExists()
        compose.onNodeWithText("Messages").performClick()
        compose.onNodeWithText("No messages logged").assertExists()
    }
}