package com.example.code

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.code.classes.AdminThemeColors
import com.example.code.classes.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the admin confirmation dialog and the User Database list (remove profile,
 * policy violation). These use plain data only, no database.
 * Conversation: https://claude.ai/share/cdf52d32-f73c-4fc2-b19e-b7015e307051
 */
@RunWith(AndroidJUnit4::class)
class AdminComponentsTest {
    @get:Rule
    val compose = createComposeRule()

    private val colors = AdminThemeColors(
        gradient = listOf(Color.White, Color.White),
        title = Color.Black, subtitle = Color.Gray, footer = Color.Black,
        primaryButton = Color.Blue, primaryText = Color.White,
        secondaryButton = Color.Gray, secondaryText = Color.White
    )

    private val profiles = listOf(
        Profile("o1", "Alex", "Campsite Owner"),
        Profile("e1", "Sam", "Entrant")
    )

    @Test
    fun confirmDialogRunsTheActionAndDismissesOnRemove() {
        var confirmed = false
        var dismissed = false
        compose.setContent {
            ConfirmRemoveDialog("Remove \"Pine Camp\"?", onConfirm = { confirmed = true }, onDismiss = { dismissed = true })
        }
        compose.onNodeWithText("Remove \"Pine Camp\"?").assertExists()
        compose.onNodeWithText("Remove").performClick()
        assertTrue(confirmed)
        assertTrue(dismissed)
    }

    @Test
    fun confirmDialogCancelDoesNotRunTheAction() {
        var confirmed = false
        var dismissed = false
        compose.setContent {
            ConfirmRemoveDialog("Remove it?", onConfirm = { confirmed = true }, onDismiss = { dismissed = true })
        }
        compose.onNodeWithText("Cancel").performClick()
        assertFalse(confirmed)
        assertTrue(dismissed)
    }

    @Test
    fun onlyOwnersGetAPolicyViolationButton() {
        compose.setContent {
            UserDatabaseTab(profiles, onRemoveProfile = {}, onRemoveOwner = {}, colors = colors)
        }
        compose.onAllNodesWithText("Policy Violation").assertCountEquals(1)
        compose.onAllNodesWithText("Remove").assertCountEquals(2)
    }

    @Test
    fun removeButtonsReportTheRightProfile() {
        var removed: String? = null
        var flagged: String? = null
        compose.setContent {
            UserDatabaseTab(
                profiles,
                onRemoveProfile = { removed = it.id },
                onRemoveOwner = { flagged = it.id },
                colors = colors
            )
        }
        compose.onNodeWithText("Policy Violation").performClick()
        assertEquals("o1", flagged)
        compose.onAllNodesWithText("Remove")[1].performClick()   // second card is the entrant
        assertEquals("e1", removed)
    }

    @Test
    fun userDatabaseShowsEmptyState() {
        compose.setContent {
            UserDatabaseTab(emptyList(), onRemoveProfile = {}, onRemoveOwner = {}, colors = colors)
        }
        compose.onNodeWithText("No profiles found").assertExists()
    }
}