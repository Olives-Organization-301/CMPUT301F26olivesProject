package com.example.code

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
     * - entrants.removeEntrantCampsite removes it (used when a reservation is cancelled)
     * - chat keeps its messages in a plain list (the fake "messages" collection);
     *   addMessage / updateMessage / conversation / conversationsFor work on it like the real ones
     * - userID is set to loggedIn's ID, as if they had just logged in
     */
    private fun fakeAppState(entrantList: List<Entrant>, loggedIn: Entrant): AppState {
        val messages = mutableStateListOf<ChatMessage>()
        val chat = mockk<DatabaseChat>(relaxed = true)
        every { chat.messages } returns messages
        every { chat.addMessage(any()) } answers {
            val m = firstArg<ChatMessage>()
            if (m.messageID.isBlank()) m.messageID = java.util.UUID.randomUUID().toString()
            messages.add(m)
        }
        every { chat.updateMessage(any()) } answers {
            val m = firstArg<ChatMessage>()
            val i = messages.indexOfFirst { it.messageID == m.messageID }
            if (i != -1) messages[i] = m else messages.add(m)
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

        val campsites = mockk<DatabaseCampsites>(relaxed = true)
        every { campsites.campsites } returns allSites
        every { campsites.searchCampsite(any(), any()) } answers {
            val id = firstArg<String>()
            secondArg<(Campsite?) -> Unit>()(allSites.find { it.campsiteID == id })
        }

        val appState = AppState(
            admins = mockk(relaxed = true),
            owners = mockk(relaxed = true),
            campsites = campsites,
            entrants = entrants,
            alerts = mockk(relaxed = true),
            chat = chat
        )
        appState.userID = loggedIn.getUserID()
        appState.role = "entrant"   // lottery/reservation notifications are only for entrants
        return appState
    }

    private fun openReservations(
        loggedIn: Entrant,
        others: List<Entrant>,
        beforeOpening: (AppState) -> Unit = {}
    ): AppState {
        val appState = fakeAppState(listOf(loggedIn) + others, loggedIn)
        beforeOpening(appState)
        composeTestRule.setContent {
            // Same as MainActivity: posts the phone notifications for lottery results / declines
            LotteryNotificationEffect(appState)
            CampsiteNavController(appState, startDestination = "reservationsListScreen")
        }
        composeTestRule.waitForIdle()
        return appState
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

    // ---------------------------------------------------------------------------------------
    // Calendar widget (ⓘ popup) on each list
    // ---------------------------------------------------------------------------------------

    // Opens the ⓘ popup on [site]'s card (each card's button is tagged with its campsite ID)
    private fun openInfo(site: Campsite) {
        composeTestRule.onNodeWithTag("campsiteInfo_${site.campsiteID}").performClick()
        composeTestRule.waitForIdle()
    }

    private fun closeInfo() {
        composeTestRule.onNodeWithTag("closeReservationInfo").performClick()
        composeTestRule.waitForIdle()
    }

    // Vacation-date calendar (not reserved): every day from [start] to [end] is in the
    // light-blue band, and the days just outside it aren't
    private fun assertVacationCalendar(start: LocalDate, end: LocalDate) {
        composeTestRule.onNodeWithText("Vacation dates").assertIsDisplayed()
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.forEach { day ->
            composeTestRule.onNodeWithTag("calendarDay_$day")
                .assert(SemanticsMatcher.expectValue(DayHighlightedKey, true))
        }
        listOf(start.minusDays(1), end.plusDays(1)).forEach { day ->
            composeTestRule.onNodeWithTag("calendarDay_$day")
                .assert(SemanticsMatcher.expectValue(DayHighlightedKey, false))
        }
        composeTestRule.onNodeWithText("Cancel Reservation").assertDoesNotExist()
    }

    // Reserved/past calendar: exactly [days] are circled, plus the location and date text
    private fun assertReservedCalendar(site: Campsite, days: List<LocalDate>) {
        days.forEach { composeTestRule.onNodeWithTag("reserveDay_$it").assertIsSelected() }
        // The days on either side are inside the vacation band but weren't reserved
        listOf(days.first().minusDays(1), days.last().plusDays(1)).forEach {
            composeTestRule.onNodeWithTag("reserveDay_$it").assertIsNotSelected()
        }
        composeTestRule.onNodeWithText("Location 1: ${locationName(site, 0)}").assertIsDisplayed()
        composeTestRule.onNodeWithText(formatReservedDays(days)).assertIsDisplayed()
    }

    // Test Calendar Widget on Active List, make sure it shows date times
    // Test Calendar Widget on Waiting List, make sure it shows date times
    // Test Calendar Widget on Reserved List, make sure it shows reserved dates
    // Test Calendar Widget on Past List, make sure it shows reserved dates in the past
    // https://claude.ai/share/2de68094-e44b-42b2-88e4-d040633c9b1f
    @Test
    fun testDatesOnListWidget() {
        // For this test only, John is also on Elk Island's (c_6) waiting list
        // (its lottery was in June, so it isn't moved to Active)
        val john = entrantExample().apply { addCampsite(WAITING_LIST, c6.campsiteID) }

        // Vacation dates (mid-month, so the days around each range are in the same month)
        val jasperStart = LocalDate.of(2027, 7, 12)
        val jasperEnd = LocalDate.of(2027, 7, 16)
        val elkStart = LocalDate.of(2027, 8, 9)
        val elkEnd = LocalDate.of(2027, 8, 11)

        // A stay at Waterton Lakes (c_4) that's already over
        val pastStart = LocalDate.now().minusMonths(3).withDayOfMonth(10)
        val pastDays = listOf(pastStart, pastStart.plusDays(1))

        openReservations(john, listOf(entrantExample2())) { appState ->
            c2.setVacationStartTimes(listOf(jasperStart.atStartOfDay() to jasperEnd.atStartOfDay()))
            c6.setVacationStartTimes(listOf(elkStart.atStartOfDay() to elkEnd.atStartOfDay()))
            c4.setVacationStartTimes(listOf(
                pastStart.minusDays(5).atStartOfDay() to pastStart.plusDays(10).atStartOfDay()
            ))
            // Banff (c_1): reserved, still upcoming
            reserveBanff(appState, john)
            // Waterton Lakes: its confirmed dates (entrant = null: it's already on Past Campsites,
            // so no list changes). Zion Canyon (c_5) has no saved dates.
            confirmReservation(appState, c4, null, john.getUserID(), 0, pastDays)
        }

        // Active list: Jasper Lake's vacation dates
        assertCardShown(c2)
        openInfo(c2)
        assertVacationCalendar(jasperStart, jasperEnd)
        closeInfo()
        composeTestRule.onNodeWithText("Vacation dates").assertDoesNotExist()

        // Waiting list: Elk Island's vacation dates
        selectList("Waiting List")
        assertCardShown(c6)
        openInfo(c6)
        assertVacationCalendar(elkStart, elkEnd)
        closeInfo()

        // Reserved list: Banff's reserved days, and it can still be cancelled
        selectList("Reserved Campsites")
        assertCardShown(c1)
        openInfo(c1)
        composeTestRule.onNodeWithText("Your reservation at ${c1.getName()}").assertIsDisplayed()
        assertReservedCalendar(c1, reservedDays)
        composeTestRule.onNodeWithText("Cancel Reservation").assertIsDisplayed()
        closeInfo()

        // Past list: Waterton Lakes shows the (past) days John stayed, with no Cancel button
        selectList("Past Campsites")
        assertCardShown(c4)
        openInfo(c4)
        composeTestRule.onNodeWithText("Your past stay at ${c4.getName()}").assertIsDisplayed()
        assertTrue(pastDays.all { it.isBefore(LocalDate.now()) })
        assertReservedCalendar(c4, pastDays)
        composeTestRule.onNodeWithText("Cancel Reservation").assertDoesNotExist()
        closeInfo()

        // Past list: Zion Canyon has no saved dates, so it says so and shows its vacation calendar
        openInfo(c5)
        composeTestRule.onNodeWithText("Your past stay at ${c5.getName()}").assertIsDisplayed()
        composeTestRule.onNodeWithText("No reserved dates were recorded for this stay.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel Reservation").assertDoesNotExist()
        closeInfo()
    }

    // ---------------------------------------------------------------------------------------
    // Cancelling a reservation from the info (ⓘ) popup on the Reserved Campsites list
    // https://claude.ai/share/2de68094-e44b-42b2-88e4-d040633c9b1f
    // ---------------------------------------------------------------------------------------

    // Three days in a row, two months from now (all in one month, so the popup's calendar
    // shows every one of them, and in the future, so Banff isn't moved to Past Campsites)
    private val stayStart: LocalDate = LocalDate.now().plusMonths(2).withDayOfMonth(10)
    private val reservedDays = listOf(stayStart, stayStart.plusDays(1), stayStart.plusDays(2))

    /** John won location 1 at Banff (c_1) and confirmed [reservedDays]: the same automated
     *  "You won" message drawLottery sends, then the same call as Confirm in the Messages
     *  calendar, so Banff moves from Active to Reserved Campsites with the days saved. */
    private fun reserveBanff(appState: AppState, john: Entrant) {
        c1.setVacationStartTimes(listOf(
            stayStart.minusDays(5).atStartOfDay() to stayStart.plusDays(10).atStartOfDay()
        ))
        c1.addEntrant(john.getUserID())
        c1.setLocationWinners(mapOf("0" to listOf(john.getUserID())))
        sendLotteryMessages(appState, c1)
        confirmReservation(appState, c1, john, john.getUserID(), 0, reservedDays)
    }

    private fun cancelledText() =
        "You cancelled your reservation for ${c1.getName()} in ${locationName(c1, 0)}"

    // Reserved Campsites -> ⓘ on Banff: the popup shows the reservation and its days
    private fun openBanffInfo() {
        selectList("Reserved Campsites")
        assertCardShown(c1)
        composeTestRule.onNodeWithContentDescription("Campsite info").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Your reservation at ${c1.getName()}").assertIsDisplayed()
        composeTestRule.onNodeWithText("Location 1: ${locationName(c1, 0)}").assertIsDisplayed()
        composeTestRule.onNodeWithText(formatReservedDays(reservedDays)).assertIsDisplayed()
        reservedDays.forEach { composeTestRule.onNodeWithTag("reserveDay_$it").assertIsDisplayed() }
    }

    // Cancel Reservation -> "Yes, Cancel"
    private fun cancelReservationFromPopup() {
        composeTestRule.onNodeWithText("Cancel Reservation").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel Reservation?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Yes, Cancel").performClick()
        composeTestRule.waitForIdle()
    }

    // Shared checks after cancelling: popup closed, one automated decline message,
    // no reserved days left, and Banff is off every list
    private fun assertBanffCancelled(appState: AppState, john: Entrant) {
        composeTestRule.onNodeWithText("Your reservation at ${c1.getName()}").assertDoesNotExist()
        composeTestRule.onNodeWithText("Cancel Reservation?").assertDoesNotExist()

        verify(exactly = 1) {
            appState.chat.addMessage(match {
                it.type == RESERVATION_DECLINED && it.automated && it.locationIndex == 0 &&
                    it.campsiteID == c1.campsiteID && it.entrantID == john.getUserID() &&
                    it.text == cancelledText()
            })
        }
        assertTrue(reservedDates(appState.chat.conversation(c1.campsiteID, john.getUserID())).isEmpty())

        assertFalse(c1.campsiteID in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())
        assertFalse(c1.campsiteID in john.getCampsiteLists()[ACTIVE_CAMPSITES].orEmpty())
        assertCardNotShown(c1)

        // The other active campsites weren't touched
        selectList("Active Campsites")
        assertCardShown(c2)
        assertCardShown(c3)
    }

    /** A notification the phone is currently showing for this app */
    private data class PostedNotification(val title: String, val text: String)

    private fun postedNotifications(): List<PostedNotification> =
        notificationManager.activeNotifications
            // Android bundles 4+ notifications under a summary; only count the real ones
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: return@mapNotNull null
                PostedNotification(title, extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty())
            }

    private fun declinedNotifications() =
        postedNotifications().filter { it.title == "Reservation declined for ${c1.getName()}" }

    // On Reserved List, test the button and drop the reservations
    // Check if a notification is sent
    // US 01.07.01, 01.07.02
    @Test
    fun declineReservationWithNotification() {
        val john = entrantExample()   // opted in to notifications (the default)
        val appState = openReservations(john, listOf(entrantExample2())) { reserveBanff(it, john) }
        openBanffInfo()

        // "Keep Reservation" backs out: nothing is cancelled
        composeTestRule.onNodeWithText("Cancel Reservation").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Keep Reservation").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel Reservation?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Your reservation at ${c1.getName()}").assertIsDisplayed()
        assertTrue(c1.campsiteID in john.getCampsiteLists()[RESERVED_CAMPSITES].orEmpty())
        assertTrue(declinedNotifications().isEmpty())

        // Now actually cancel
        cancelReservationFromPopup()
        assertBanffCancelled(appState, john)

        // The phone showed one "Reservation declined" notification with the cancel message
        composeTestRule.waitUntil(timeoutMillis = 5_000) { declinedNotifications().isNotEmpty() }
        assertEquals(1, declinedNotifications().size)
        assertEquals(cancelledText(), declinedNotifications().single().text)
    }

    // On reserved List, test the button and drop the reservation
    // Check if a notification isn't sent
    // US 01.07.01, 01.10.01
    @Test
    fun declineReservationWithoutNotification() {
        // Opted out (Edit User Profile > "Opt in to notifications")
        val john = entrantExample().apply { wantsNotifications = false }
        val appState = openReservations(john, listOf(entrantExample2())) { reserveBanff(it, john) }
        openBanffInfo()

        cancelReservationFromPopup()
        assertBanffCancelled(appState, john)

        // There's no notification to wait for, so wait until Lottery.kt has handled the decline
        // (it marks it handled in SharedPreferences even when it doesn't notify), then give the
        // phone a moment in case a notification was wrongly posted
        val declineID = appState.chat.messages.single { it.type == RESERVATION_DECLINED }.messageID
        val prefs = context.getSharedPreferences("lottery_notifications", Context.MODE_PRIVATE)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            declineID in prefs.getStringSet("handled_message_ids", emptySet()).orEmpty()
        }
        Thread.sleep(1_000)

        // Nothing was posted: not the decline, and not the earlier "You won" either
        assertTrue(postedNotifications().isEmpty())
    }



}
