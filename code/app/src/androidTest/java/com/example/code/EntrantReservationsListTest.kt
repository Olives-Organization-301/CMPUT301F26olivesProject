package com.example.code

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.ChatMessage
import com.example.code.classes.Coordinates
import com.example.code.classes.Entrant
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.code.database.DatabaseCampsites
import com.example.code.database.DatabaseChat
import com.example.code.database.DatabaseEntrants

/** Test Entrant Reservations List Screen
 * Uses MockK in order to Simulate the database without adding actual Data.
 *
 * Mock data: 2 entrants, 6 campsites
 *   Entrant 1 (John): Active = c_1, c_2, c_3   Past = c_4, c_5
 *   Entrant 2 (Jane): Active = c_1, c_6        Past = c_4, c_5
 *   c_6 is the disjoint campsite: only Jane has it, so John should never see it.
 *
 * I used Opus 5.5 the Generate the testcases
 * Prompt: "Can you make a testcase to make sure they see the appropriate campsites?"
 * Date: November 16, 2026
 * Conversation: https://claude.ai/share/d56f8081-64ea-4907-9fa0-896b2350b5a4
 */
@RunWith(AndroidJUnit4::class)
class EntrantReservationsListTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Same format the screen uses for the lottery dates
    private val dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())

    // Each campsite gets a different start date so its date line is unique on screen
    private fun testSite(id: String, name: String, country: String, month: Int) = Campsite(
        name = name,
        ownerID = "owner_1",
        campsiteID = id,
        maxOccupancy = mutableListOf(4),
        price = 50.0f,
        rating = 4.5f,
        coordinates = mutableListOf(Coordinates(country, "", "", "")),
        lotteryStartDate = LocalDateTime.of(2026, month, 1, 9, 0),
        lotteryEndDate = LocalDateTime.of(2026, month, 6, 17, 0)
    )

    private val c1 = testSite("c_1", "Banff National Park", "Canada", 1)
    private val c2 = testSite("c_2", "Jasper Lake", "Canada", 2)
    private val c3 = testSite("c_3", "Yosemite Valley", "USA", 3)
    private val c4 = testSite("c_4", "Waterton Lakes", "Canada", 4)
    private val c5 = testSite("c_5", "Zion Canyon", "USA", 5)
    private val c6 = testSite("c_6", "Elk Island", "Canada", 6)   // disjoint: only Jane has it
    private val allSites = listOf(c1, c2, c3, c4, c5, c6)

    private fun entrantExample() = Entrant(
        username = "jdoe",
        email = "jdoe@example.com",
        userID = "e_1",
        name = "John Doe"
    ).apply {
        addCampsite("Active_Campsites", "c_1")
        addCampsite("Active_Campsites", "c_2")
        addCampsite("Active_Campsites", "c_3")
        addCampsite("Past_Campsites", "c_4")
        addCampsite("Past_Campsites", "c_5")
    }

    private fun entrantExample2() = Entrant(
        username = "jsmith",
        email = "jsmith@example.com",
        userID = "e_2",
        name = "Jane Smith"
    ).apply {
        addCampsite("Active_Campsites", "c_1")
        addCampsite("Active_Campsites", "c_6")
        addCampsite("Past_Campsites", "c_4")
        addCampsite("Past_Campsites", "c_5")
    }

    /**
     * Builds an AppState whose databases are MockK stand-ins, so the UI tests never touch Firestore.
     * - entrants.searchEntrants(id) hands back the entrant with that ID (what the screen loads)
     * - campsites.searchCampsite(id) hands back the campsite with that ID (what each card loads)
     * - entrants.moveEntrantCampsite / addEntrantCampsite actually move/add the campsite in the
     *   entrant's lists (e.g. reserving a spot moves it into Reserved_Campsites)
     * - userID is set to loggedIn's ID, as if they had just logged in
     */
    private fun fakeAppState(
        entrantList: List<Entrant>,
        loggedIn: Entrant,
        chat: DatabaseChat? = null
    ): AppState {
        val entrants = mockk<DatabaseEntrants>(relaxed = true)
        every { entrants.entrants } returns entrantList
        every { entrants.searchEntrants(any(), any()) } answers {
            val id = firstArg<String>()
            secondArg<(Entrant?) -> Unit>()(entrantList.find { it.getUserID() == id })
        }
        every { entrants.moveEntrantCampsite(any(), any(), any(), any(), any()) } answers {
            val e = firstArg<Entrant>()
            val id = arg<String>(3)
            e.removeCampsite(arg(1), id)
            e.addNewList(arg(2))
            e.addCampsite(arg(2), id)
            arg<(Boolean) -> Unit>(4)(true)
        }
        every { entrants.addEntrantCampsite(any(), any(), any(), any()) } answers {
            val e = firstArg<Entrant>()
            e.addNewList(secondArg())
            e.addCampsite(secondArg(), thirdArg())
            arg<(Boolean) -> Unit>(3)(true)
        }
        every { entrants.removeEntrantCampsite(any(), any(), any()) } answers {
            firstArg<Entrant>().removeCampsite(secondArg(), thirdArg())
        }
        every { entrants.cancelSoloReservation(any(), any(), any(), any()) } answers {
            val current = firstArg<Entrant>()
            val site = secondArg<Campsite?>()
            val campsiteID = thirdArg<String>()
            val decisions = chat?.conversation(campsiteID, current.getUserID()).orEmpty()
            val cancellations = reservationCancellationMessages(decisions, site)
            if (cancellations.isNotEmpty()) {
                cancellations.forEach { chat?.addMessage(it) }
                current.removeCampsite(RESERVED_CAMPSITES, campsiteID)
            }
            arg<(Boolean) -> Unit>(3)(cancellations.isNotEmpty())
        }

        val campsites = mockk<DatabaseCampsites>(relaxed = true)
        every { campsites.campsites } returns allSites
        every { campsites.searchCampsite(any(), any()) } answers {
            val id = firstArg<String>()
            secondArg<(Campsite?) -> Unit>()(allSites.find { it.campsiteID == id })
        }

        val appState = if (chat == null) AppState(
            admins = mockk(relaxed = true),
            owners = mockk(relaxed = true),
            campsites = campsites,
            entrants = entrants,
            alerts = mockk(relaxed = true)
        ) else AppState(
            admins = mockk(relaxed = true),
            owners = mockk(relaxed = true),
            campsites = campsites,
            entrants = entrants,
            alerts = mockk(relaxed = true),
            chat = chat
        )
        appState.userID = loggedIn.getUserID()
        return appState
    }

    // ---------- Leaving a reservation: phone notifications + chat messages ----------

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val notificationManager get() = context.getSystemService(NotificationManager::class.java)

    @Before
    fun allowNotifications() {
        // Android 13+: grant the permission the profile settings would normally ask for
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        notificationManager.cancelAll()
    }

    @After
    fun clearNotifications() {
        notificationManager.cancelAll()
    }

    /** Titles + texts of the notifications the phone is showing for this app */
    private fun postedNotifications(): List<Pair<String, String>> =
        notificationManager.activeNotifications
            // Android bundles 4+ notifications under a summary; only count the real ones
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return@mapNotNull null
                title to extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            }

    /** A chat whose messages live in a plain list, so the screens and the test both see them */
    private fun fakeChat(messages: MutableList<ChatMessage>): DatabaseChat {
        val chat = mockk<DatabaseChat>(relaxed = true)
        every { chat.messages } returns messages
        every { chat.addMessage(any()) } answers {
            val m = firstArg<ChatMessage>()
            if (m.messageID.isBlank()) m.messageID = java.util.UUID.randomUUID().toString()
            messages.add(m)
        }
        every { chat.conversation(any(), any()) } answers {
            messages.filter { it.campsiteID == firstArg<String>() && it.entrantID == secondArg<String>() }
                .sortedBy { it.sentAt }
        }
        every { chat.conversationsFor(any()) } answers {
            messages.filter { it.entrantID == firstArg<String>() }
                .groupBy { it.campsiteID }
                .mapValues { (_, msgs) -> msgs.sortedBy { it.sentAt } }
        }
        return chat
    }

    /** Automated message from [site] to e_1 about location 1 */
    private fun automated(site: Campsite, type: String, text: String, sentAt: Long, stayDates: List<String> = emptyList()) =
        ChatMessage(
            messageID = "${type}_${site.campsiteID}",
            campsiteID = site.campsiteID,
            campsiteName = site.getName(),
            sender = site.getName(),
            text = text,
            fromOwner = true,
            entrantID = "e_1",
            ownerID = site.getOwnerID(),
            automated = true,
            type = type,
            locationIndex = 0,
            sentAt = sentAt,
            stayDates = stayDates
        )

    private fun openReservations(
        loggedIn: Entrant,
        others: List<Entrant>,
        beforeOpening: (AppState) -> Unit = {}
    ) {
        val appState = fakeAppState(listOf(loggedIn) + others, loggedIn)
        beforeOpening(appState)
        composeTestRule.setContent {
            CampsiteNavController(appState, startDestination = "reservationsListScreen")
        }
        composeTestRule.waitForIdle()
    }

    // Opens the dropdown and picks a list
    private fun selectList(list: String) {
        composeTestRule.onNodeWithText("Select Your List", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(list).performClick()
        composeTestRule.waitForIdle()
    }

    // A campsite card is shown with its name and both lottery dates
    private fun assertCardShown(site: Campsite) {
        composeTestRule.onNodeWithText(site.getName()).assertIsDisplayed()
        composeTestRule.onNodeWithText("Start: ${site.getStartDate()!!.format(dateFormatter)}")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("End: ${site.getEndDate()!!.format(dateFormatter)}")
            .assertIsDisplayed()
    }

    private fun assertCardNotShown(site: Campsite) {
        composeTestRule.onNodeWithText(site.getName()).assertDoesNotExist()
        composeTestRule.onNodeWithText(site.campsiteID).assertDoesNotExist()
    }

    // US 01.06.01
    @Test
    fun viewActiveCampsites() {
        openReservations(entrantExample(), listOf(entrantExample2()))

        // Active list is the default
        composeTestRule.onNodeWithText("Active Campsites").assertIsDisplayed()

        // John's 3 active campsites are shown
        assertCardShown(c1)
        assertCardShown(c2)
        assertCardShown(c3)

        // Past campsites and Jane's disjoint campsite are not
        assertCardNotShown(c4)
        assertCardNotShown(c5)
        assertCardNotShown(c6)
    }

    // US 01.06.02
    @Test
    fun viewPastCampsites() {
        openReservations(entrantExample(), listOf(entrantExample2()))

        // Underscore was removed, so reflect that in tests
        selectList("Past Campsites")
        composeTestRule.onNodeWithText("Past Campsites").assertIsDisplayed()

        // John's 2 past campsites are shown
        assertCardShown(c4)
        assertCardShown(c5)

        // Active campsites and Jane's disjoint campsite are not
        assertCardNotShown(c1)
        assertCardNotShown(c2)
        assertCardNotShown(c3)
        assertCardNotShown(c6)
    }

    // Extra test to see if they're not colliding
    @Test
    fun disjointCampsiteNotShown() {
        openReservations(entrantExample(), listOf(entrantExample2()))

        // John never sees Jane's disjoint campsite in any of his lists
        // Underscore was removed, so reflect that in tests
        assertCardNotShown(c6)
        selectList("Past Campsites")
        assertCardNotShown(c6)
        selectList("Waiting List")
        composeTestRule.onNodeWithText("Waiting List").assertIsDisplayed()
        assertCardNotShown(c6)
    }

    // Extra test so entrant sees their own list
    @Test
    fun secondEntrantSeesOwnLists() {
        openReservations(entrantExample2(), listOf(entrantExample()))

        // Jane's active list: the shared campsite and her disjoint one
        assertCardShown(c1)
        assertCardShown(c6)
        // John's other active campsites are not shown to Jane
        assertCardNotShown(c2)
        assertCardNotShown(c3)

        // Jane's past list
        // Underscore was removed, so reflect that in tests
        selectList("Past Campsites")
        assertCardShown(c4)
        assertCardShown(c5)
        assertCardNotShown(c1)
        assertCardNotShown(c6)
    }

    // John wins Banff (c_1) and reserves his dates, so Banff moves from Active to Reserved
    @Test
    fun reservedCampsiteMovesToReservedList() {
        val john = entrantExample()
        openReservations(john, listOf(entrantExample2())) { appState ->
            // Same call the Messages screen makes after "Select Dates" -> Confirm
            reserveCampsite(appState, john, "c_1")
        }

        // Moved in the entrant's own lists
        assertTrue("c_1" in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())
        assertFalse("c_1" in john.getCampsiteLists()[ACTIVE_CAMPSITES].orEmpty())

        // Reserved Campsites shows Banff only
        selectList("Reserved Campsites")
        assertCardShown(c1)
        composeTestRule.onNodeWithText(c2.getName()).assertDoesNotExist()

        // Active Campsites no longer has Banff, but still has the others
        selectList("Active Campsites")
        composeTestRule.onNodeWithText(c1.getName()).assertDoesNotExist()
        assertCardShown(c2)
        assertCardShown(c3)
    }

    // John won Banff (c_1). From the Reservations list he opens Banff's chat, reserves Dec 11-12,
    // then comes back and leaves that reservation with the card's ✕.
    // Each step sends an automated chat message AND a phone notification:
    //   reserving -> "Reservation confirmed for Banff National Park"
    //   leaving   -> "Reservation declined for Banff National Park" ("You cancelled your reservation...")
    // US 01.07.01 (leave reservation), US 01.07.02 (get notified)
    // November 28th 2026, Claude Opus 5.5 "can you write a test for leaving a reservation via
    // EntrantReservationsListTest? Make sure a notification in the phone emulator is sent and a
    // message as well" / "I want it to reserve a date and then cancel it, and then get a notification"
    // prompt: https://claude.ai/share/e5566799-ec14-41ff-8dea-3ac3b47d85b1
    @Test
    fun reserveThenCancelSendsNotificationsAndMessages() {
        val john = entrantExample()   // Banff (c_1) is on his Active Campsites
        c1.setVacationStartTimes(listOf(
            LocalDateTime.of(2026, 12, 10, 0, 0) to LocalDateTime.of(2026, 12, 14, 0, 0)
        ))

        // He won location 1 at Banff (the automated message the lottery sends)
        val messages = mutableStateListOf(
            automated(c1, LOTTERY_WON, "Congratulations! You won a place in location 1 at ${c1.getName()}.",
                System.currentTimeMillis() - 1_000)
        )
        val chat = fakeChat(messages)
        val appState = fakeAppState(listOf(john, entrantExample2()), john, chat).apply { role = "entrant" }
        // Saving a reservation: same as the real confirmStay (message only if the dates changed + move lists)
        every { appState.entrants.confirmStay(any(), any(), any(), any()) } answers {
            val entrant = firstArg<Entrant>()
            val message = secondArg<ChatMessage>()
            val latest = latestReservation(chat.conversation(message.campsiteID, message.entrantID), message.locationIndex)
            if (latest?.stayDates != message.stayDates) chat.addMessage(message.copy(rulesAcknowledged = true))
            entrant.removeCampsite(ACTIVE_CAMPSITES, message.campsiteID)
            entrant.removeCampsite(WAITING_LIST, message.campsiteID)
            entrant.addCampsite(RESERVED_CAMPSITES, message.campsiteID)
            arg<(Boolean) -> Unit>(3)(true)
        }

        lateinit var nav: NavHostController
        composeTestRule.setContent {
            // Same as MainActivity: posts the phone notifications for automated messages
            LotteryNotificationEffect(appState)
            nav = rememberNavController()
            CampsiteNavController(appState, startDestination = "reservationsListScreen", navController = nav)
        }
        composeTestRule.waitForIdle()

        // ---------- 1. Reserve Dec 11-12 ----------
        assertCardShown(c1)
        // Banff is the first card on Active Campsites: open its chat with the card's 💬
        composeTestRule.onAllNodesWithContentDescription("Message campsite")[0].performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Select Dates").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Select Dates: Location 1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reserveDay_2026-12-11").performClick()
        composeTestRule.onNodeWithTag("reserveDay_2026-12-12").performClick()
        composeTestRule.onNodeWithText("2 day(s) selected").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm reservation").performClick()
        composeTestRule.onNodeWithText("Agree").performClick()
        composeTestRule.waitForIdle()

        // Message: the confirmation is in the chat, with the dates he picked
        val reservedText = "You reserved spots for location 1 for ${c1.getName()}"
        composeTestRule.onNodeWithText(reservedText).assertIsDisplayed()
        assertEquals(listOf("2026-12-11", "2026-12-12"),
            latestReservation(messages, 0)?.takeIf { it.type == RESERVATION_CONFIRMED }?.stayDates)
        assertTrue("c_1" in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())

        // Notification: "Reservation confirmed"
        val confirmedTitle = "Reservation confirmed for ${c1.getName()}"
        composeTestRule.waitUntil(timeoutMillis = 5_000) { postedNotifications().any { it.first == confirmedTitle } }
        assertEquals(listOf(reservedText), postedNotifications().filter { it.first == confirmedTitle }.map { it.second })

        // ---------- 2. Cancel it from the Reservations list ----------
        // Back from a chat opened with 💬 returns to the Reservations list
        composeTestRule.onNodeWithText("‹ Back").performClick()
        composeTestRule.waitForIdle()
        selectList("Reserved Campsites")
        assertCardShown(c1)

        // The card's ✕ (the first ✕ on screen closes the whole list)
        composeTestRule.onAllNodesWithText("✕")[1].performClick()
        composeTestRule.waitForIdle()

        // Off the list, on screen and in John's lists
        composeTestRule.onNodeWithText(c1.getName()).assertDoesNotExist()
        assertFalse("c_1" in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())

        // Message: one automated cancellation for location 1, now the latest decision
        // (so the owner sees it as cancelled and Dec 11-12 are free again)
        val cancelText = "You cancelled your reservation for ${c1.getName()} in Canada"
        verify(exactly = 1) {
            chat.addMessage(match {
                it.type == RESERVATION_DECLINED && it.automated && it.locationIndex == 0 &&
                    it.campsiteID == "c_1" && it.entrantID == "e_1" && it.ownerID == "owner_1" &&
                    it.text == cancelText
            })
        }
        assertEquals(RESERVATION_DECLINED, reservationStatus(messages, 0))

        // Notification: "Reservation declined", with the cancellation as its text
        val declinedTitle = "Reservation declined for ${c1.getName()}"
        composeTestRule.waitUntil(timeoutMillis = 5_000) { postedNotifications().any { it.first == declinedTitle } }
        assertEquals(listOf(cancelText), postedNotifications().filter { it.first == declinedTitle }.map { it.second })
        // The confirmation notification is still there too: one of each
        assertEquals(1, postedNotifications().count { it.first == confirmedTitle })

        // Not moved back to Active Campsites either
        selectList("Active Campsites")
        composeTestRule.onNodeWithText(c1.getName()).assertDoesNotExist()

        // ---------- 3. Check Messages ----------
        // Banff has no card left, so open its chat from the Messages list
        // (no button goes from the Reservations list to Messages, so navigate directly)
        composeTestRule.runOnUiThread { nav.navigate("entrantMessages") }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(c1.getName()).performClick()
        composeTestRule.waitForIdle()

        // The chat shows the reservation, then the cancellation, and location 1 can't be reserved again
        composeTestRule.onNodeWithText(reservedText).assertIsDisplayed()
        composeTestRule.onNodeWithText(cancelText).assertIsDisplayed()
        composeTestRule.onNodeWithText("Reservation Declined").assertIsNotEnabled()
        val chatOrder = chat.conversation("c_1", "e_1").map { it.type }
        assertEquals(listOf(LOTTERY_WON, RESERVATION_CONFIRMED, RESERVATION_DECLINED), chatOrder)
    }

    /** An unsynced conversation must not make a reserved campsite disappear. */
    @Test
    fun cancellationWithoutLoadedDecisionKeepsReservation() {
        val john = entrantExample().apply {
            removeCampsite(ACTIVE_CAMPSITES, c1.campsiteID)
            addCampsite(RESERVED_CAMPSITES, c1.campsiteID)
        }
        openReservations(john, listOf(entrantExample2()))
        // Use the same empty-chat condition as an incomplete Firestore snapshot.
        selectList("Reserved Campsites")
        assertCardShown(c1)
        composeTestRule.onAllNodesWithText("✕")[1].performClick()
        composeTestRule.waitForIdle()
        assertCardShown(c1)
        assertTrue(c1.campsiteID in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())
    }
}
