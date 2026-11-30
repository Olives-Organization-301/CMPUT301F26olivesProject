package com.example.code

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.ChatMessage
import com.example.code.classes.Entrant
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.LocalDate
import java.time.LocalDateTime
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalContext


/**
 *  ReservationListScreen: Where the Entrant can use past and present campsites, and delete them
 *  From Lists
 *  A dropdown picks which of the entrant's lists is shown. Each campsite is a [CampsiteCard];
 *  removing a reserved campsite cancels the reservation, and removing one from the Waiting List
 *  or Active Campsites also takes the entrant off that campsite's waiting list.
 *  I used Sonnet 5.0 to integrate the backend and
 *  Prompt: "Can you make the GUI based on the given Image?"
 *  Conversation: https://claude.ai/share/4dfdf023-c5f7-4f56-b9f3-f9e8bb4d5756
 *
 *  Prompt: "Can you integrate the database with the frontend?"
 *  Conversation: https://claude.ai/share/b0990579-fe55-4946-828d-1830efc58118
 *
 *  @param navController used to open a campsite's details or its chat
 *  @param appState current app state; supplies the signed-in entrant and their campsite lists
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ReservationsListScreen(
    navController: NavController,
    appState: AppState
) {
    val context = LocalContext.current

    val entrant by produceState<Entrant?>(
        initialValue = null,
        key1 = appState.userID,
        key2 = appState.entrants.reservationArchiveVersion
    ) {
        val id = appState.userID
        if (id == null) {
            value = null
        } else {
            appState.entrants.searchEntrants(id) { found ->
                value = found
            }
        }
    }

    val campsites: Map<String, MutableList<String>> = entrant?.getCampsiteLists() ?: emptyMap()

    var selectedList by remember { mutableStateOf("Active_Campsites") }
    var expanded by remember { mutableStateOf(false) }

    // Bumped whenever campsites move between lists, so the shown list refreshes
    var listVersion by remember { mutableIntStateOf(0) }

    // UI-observable copy of the currently selected list
    val displayedCampsites = remember(entrant, selectedList, listVersion) {
        mutableStateListOf<String>().apply {
            addAll(campsites[selectedList] ?: emptyList())
        }
    }

    val campsiteCache = remember { mutableStateMapOf<String, Campsite>() }
    var cancellingCampsiteID by remember { mutableStateOf<String?>(null) }

    // Campsite whose Info popup is open (null = closed)
    var infoCampsiteID by remember { mutableStateOf<String?>(null) }

    // Once a waiting-list campsite's lottery has started, move it to the Active Campsites list
    // At launch, if there's anything on the waiting list whose lottery begun, it's active, so move it there.
    LaunchedEffect(entrant) {
        val e = entrant ?: return@LaunchedEffect
        e.getCampsiteLists()[WAITING_LIST].orEmpty().toList().forEach { id ->
            appState.campsites.searchCampsite(id) { found ->
                if (found != null) {
                    campsiteCache[id] = found
                    if (moveToActiveLotteryIfStarted(appState, e, found)) listVersion++
                }
            }
        }
    }

    // Launch a Coroutine at the start of the app in order to display campsites
    // Then you search campsites and see if you can find their info for displaying
    LaunchedEffect(displayedCampsites.toList()) {
        displayedCampsites
            .filter { it !in campsiteCache }
            .forEach { id ->
                appState.campsites.searchCampsite(id) { found ->
                    if (found != null) campsiteCache[id] = found
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {

        // To avoid clipping it into the top of the screen
        Spacer(Modifier.height(48.dp))

        // Header: title + close button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatListName(selectedList),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "✕",
                fontSize = 24.sp,
                modifier = Modifier.clickable { navController.popBackStack() }
            )
        }

        Spacer(Modifier.height(8.dp))

        // Select Screens list
        // (Box is needed so the DropdownMenu anchors to the button)
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text("Select Your List: ${formatListName(selectedList)}  ▾")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                // Use Lambda to iterate
                campsites.keys.forEach { list ->
                    DropdownMenuItem(
                        text = { Text(formatListName(list)) },
                        onClick = {
                            // TODO: Actually Switch between the Campsites
                            selectedList = list
                            expanded = false // Close menu after selection
                        }
                    )

                }
            }
        }


        // The Cards of Campsites
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(displayedCampsites, key = { it }) { campsite ->
                CampsiteCard(
                    campsiteID = campsite,
                    campsiteData = campsiteCache[campsite],
                    onClick = {
                        // Open this campsite's details screen
                        appState.viewingCampsiteID = campsite
                        navController.navigate("campsiteDetails")
                    },
                    onChat = {
                        // Open the chat between this entrant and this campsite
                        navController.navigate("entrantMessages/$campsite")
                    },
                    onInfo = { infoCampsiteID = campsite },
                    onRemove = onRemove@{
                        if (cancellingCampsiteID == campsite) return@onRemove
                        val list = selectedList
                        val removeFromProfile = {
                            entrant?.let { appState.entrants.removeEntrantCampsite(it, list, campsite) }
                            displayedCampsites.remove(campsite)
                        }
                        val userID = appState.userID
                        val groupID = campsiteCache[campsite]?.sharedLotteryID
                        if (list == RESERVED_CAMPSITES && groupID != null && userID != null) {
                            appState.campsites.sharedLotteries.cancel(groupID, userID, campsite).addOnCompleteListener {
                                if (it.isSuccessful && it.result == true) {
                                    entrant?.removeCampsite(list, campsite)
                                    displayedCampsites.remove(campsite)
                                }
                            }
                        } else if (list == RESERVED_CAMPSITES && userID != null) {
                            // Remove the card only after the cancellation messages and profile
                            // update have committed together. A failed or still-loading chat stays reserved.
                            val currentEntrant = entrant ?: return@onRemove
                            cancellingCampsiteID = campsite
                            appState.entrants.cancelSoloReservation(currentEntrant, campsiteCache[campsite], campsite) { saved ->
                                cancellingCampsiteID = null
                                if (saved) displayedCampsites.remove(campsite)
                                else Toast.makeText(context, "Could not cancel reservation. Try again.", Toast.LENGTH_LONG).show()
                            }
                        } else if ((list == WAITING_LIST || list == ACTIVE_CAMPSITES) && userID != null) {
                            appState.campsites.removeFromWaitingList(campsite, userID) { removed ->
                                if (removed) {
                                    campsiteCache[campsite]?.removeEntrant(userID)
                                    removeFromProfile()
                                }
                            }
                        } else {
                            removeFromProfile()
                        }
                    }
                )
            }
        }


    }

    // Info popup:
    //  - Reserved / Past Campsites: the dates the entrant booked
    //  - Active Campsites / Waiting List: the dates that can be booked
    infoCampsiteID?.let { id ->
        val site = campsiteCache[id]
        if (selectedList == RESERVED_CAMPSITES || selectedList == PAST_CAMPSITES) {
            BookedDatesDialog(
                campsite = site,
                bookings = bookedDates(appState.chat.conversation(id, appState.userID.orEmpty())),
                onDismiss = { infoCampsiteID = null }
            )
        } else {
            // A shared lottery can book any of its campsites, so show all of their dates
            val shared = site?.sharedLotteryID?.let { appState.campsites.sharedLotteries.find(it) }
            val ranges = if (shared != null) {
                appState.campsites.campsites
                    .filter { it.campsiteID in shared.campsiteIDs }
                    .flatMap { it.getVacationStartTimes() }
            } else {
                site?.getVacationStartTimes().orEmpty()
            }
            AvailableDatesDialog(
                ranges = ranges,
                title = "Possible Booking Dates",
                onDismiss = { infoCampsiteID = null }
            )
        }
    }
}

/** The Main Function that puts the Campsite Card
 * Used Sonnet 5.0 in order to get the card
 * Prompt: "Can you make the card its own function?"
 * Conversation: https://claude.ai/share/b0990579-fe55-4946-828d-1830efc58118
 *
 * Shows a campsite's photo, name, location and lottery start/end dates, with buttons to remove
 * it, see its info and open its chat.
 *
 * @param campsiteID ID of the campsite; shown in place of the name until [campsiteData] loads
 * @param campsiteData the campsite, or null while it loads
 * @param onRemove called when the remove button is pressed
 * @param modifier modifier applied to the card
 * @param onClick called when the card is tapped
 * @param onChat called when the chat button is pressed
 * @param onInfo called when the info button is pressed
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CampsiteCard(
    campsiteID: String,
    campsiteData: Campsite?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onChat: () -> Unit = {},
    onInfo: () -> Unit = {}
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFB0B0B0))
    ) {
        // Thumbnail fills the card (desaturated + black gradient), same as the search screen
        // Card has been replaced to accomodate an image in the background
        val thumbnail = campsiteData.thumbnailPhoto()
        CampsiteImageBackground(
            image = thumbnail,
            defaultImage = R.drawable.campsite_thumbnail,
            fallback = Color(0xFFB0B0B0),
            modifier = Modifier.fillMaxSize()
        ) {
            CompositionLocalProvider(
                LocalContentColor provides Color.White
            ) {
                // Put text starts here
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = campsiteData?.getName() ?: campsiteID,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = campsiteData?.getLocationSummary() ?: "Loading…",
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Start: ${formatLotteryDate(campsiteData?.getStartDate())}",
                            fontSize = 12.sp
                        )
                        Text(
                            text = "End: ${formatLotteryDate(campsiteData?.getEndDate())}",
                            fontSize = 12.sp
                        )
                    }

                    // Action icons (remove / info / chat)
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "✕",
                            fontSize = 22.sp,
                            modifier = Modifier.clickable { onRemove() }
                        )
                        // Info: booking dates (possible ones, or the ones you booked)
                        Text(
                            text = "ⓘ",
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clickable { onInfo() }
                                .semantics { contentDescription = "Campsite dates" }
                        )
                        // Chat: opens this campsite's conversation in Messages
                        Text(
                            text = "💬",
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clickable { onChat() }
                                .semantics { contentDescription = "Message campsite" }
                        )
                    }
                }
            }
        }
    }
}

// ----- Entrant list keys + lottery helpers (moved from EntrantMoveCampsiteList.kt) -----

/**
 * Constant Keys of the entrant's campsite lists (as stored in Firestore)
 * Used to move lists based on date for Database and Lottery assignments
 * Model: Opus 5.5
 * Date: Nov 23, 2026
 * Prompt: "Can you make make it so Active Campsite and Past Campsites change"
 * Convo: https://claude.ai/share/e282e67a-f3db-4225-b23d-1cadc614a63f
 */
const val ACTIVE_CAMPSITES = "Active_Campsites"
const val PAST_CAMPSITES = "Past_Campsites"
const val RESERVED_CAMPSITES = "Reserved_Campsites" // Campsites the entrant actually reserved
const val WAITING_LIST = "Waiting_List"

/** List key shown to the user: "Waiting_List" -> "Waiting List"
 * Display Keys without the underscore
 * Model: Opus 5.5
 * Date: Nov 23, 2026
 * Prompt: "Can you make the keys remove their underscore?"
 * Convo: https://claude.ai/share/e282e67a-f3db-4225-b23d-1cadc614a63f
 *
 * @param key list key as stored in Firestore (e.g. [WAITING_LIST])
 * @return the key with its underscores replaced by spaces
 */
fun formatListName(key: String): String = key.replace('_', ' ')

/** Format Lottery date shown on cards: "November 20, 2026" ("Not set" if there is no date)
 * Model: Opus 5.5
 * Date: Nov 23, 2026
 * Prompt: "Can you format the date?"
 * Convo: https://claude.ai/share/e282e67a-f3db-4225-b23d-1cadc614a63f
 *
 * @param date the lottery date, or null if it isn't set
 * @return the date written out (e.g. "November 20, 2026"), or "Not set" if [date] is null
 */
@RequiresApi(Build.VERSION_CODES.O)
fun formatLotteryDate(date: LocalDateTime?): String =
    date?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())) ?: "Not set"

/** Once a campsite's lottery has started, moves it from the entrant's Waiting List to their
 *  Active Campsites list. The entrant stays on the campsite's waitingList, which is the lottery pool.
 *  For a shared lottery, only its first (anchor) campsite is moved, once the shared lottery opens.
 * Model: Opus 5.5
 * Date: Nov 23, 2026
 * Prompt: "Can you make make it so Active Campsite and Past Campsites change"
 * Convo: https://claude.ai/share/e282e67a-f3db-4225-b23d-1cadc614a63f
 *
 *  @param appState current app state; used to look up shared lotteries and save the entrant's lists
 *  @param entrant entrant whose lists are updated
 *  @param campsite campsite to move
 *  @return true if the campsite was moved, false if nothing changed (the lottery hasn't
 *          started, or the campsite isn't on the entrant's Waiting List)
 */
@RequiresApi(Build.VERSION_CODES.O)
fun moveToActiveLotteryIfStarted(appState: AppState, entrant: Entrant, campsite: Campsite): Boolean {
    val now = lotteryNow()
    val groupID = campsite.sharedLotteryID
    if (groupID != null) {
        // Shared lottery: the entry sits on its first (anchor) campsite; move it once the group opens
        val group = appState.campsites.sharedLotteries.find(groupID) ?: return false
        if (campsite.campsiteID != group.anchorID || group.gate(now) != WaitlistJoinResult.JOINED) return false
    } else if (!campsite.isLotteryActive(now.toLocalDate()) ||
        registrationGate(campsite.getStartDate(), campsite.getEndDate(), campsite.isLotteryDrawn(), now) != WaitlistJoinResult.JOINED) return false
    if (entrant.getCampsiteLists()[WAITING_LIST]?.contains(campsite.campsiteID) != true) return false
    appState.entrants.moveEntrantCampsite(entrant, WAITING_LIST, ACTIVE_CAMPSITES, campsite.campsiteID)
    return true
}

/** The entrant's booked stay dates in one conversation: location index -> sorted dates.
 *  Uses the latest decision per location, so declined or changed bookings don't show up.
 * Model: Opus 5.5
 * Date: Nov 23, 2026
 * Prompt: "Can you make it so Active Campsite and Past Campsites change"
 * Convo: https://claude.ai/share/e282e67a-f3db-4225-b23d-1cadc614a63f
 *
 *  @param messages the conversation's messages with one campsite
 *  @return location index -> that location's booked dates, sorted; locations with no confirmed
 *          booking are left out
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun bookedDates(messages: List<ChatMessage>): Map<Int, List<LocalDate>> =
    messages.map { it.locationIndex }
        .filter { it >= 0 }
        .distinct()
        .sorted()
        .mapNotNull { location ->
            latestReservation(messages, location)
                ?.takeIf { it.type == RESERVATION_CONFIRMED }
                ?.let { location to it.reservationDates().distinct().sorted() }
        }
        .filter { (_, dates) -> dates.isNotEmpty() }
        .toMap()

/** Groups sorted dates into runs of consecutive days: [5, 6, 7, 10] -> [5..7, 10..10]
 * Model: Opus 5.5
 * Date: Nov 28, 2026
 * Prompt: "Can you add an info button for dates?"
 * Convo: https://claude.ai/share/e5566799-ec14-41ff-8dea-3ac3b47d85b1
 *
 * @param dates dates to group (they're sorted and de-duplicated first, so any order works)
 * @return each run as a (first day, last day) pair, earliest first
 */
@RequiresApi(Build.VERSION_CODES.O)
internal fun consecutiveRanges(dates: List<LocalDate>): List<Pair<LocalDate, LocalDate>> {
    val runs = mutableListOf<Pair<LocalDate, LocalDate>>()
    dates.distinct().sorted().forEach { date ->
        val last = runs.lastOrNull()
        if (last != null && last.second.plusDays(1) == date) runs[runs.lastIndex] = last.first to date
        else runs += date to date
    }
    return runs
}

/** Popup listing the dates the entrant booked at [campsite], per location, plus a calendar
 * Model: Opus 5.5
 * Date: Nov 28, 2026
 * Prompt: "Can you add an info button for dates?"
 * Convo: https://claude.ai/share/e5566799-ec14-41ff-8dea-3ac3b47d85b1
 *
 * @param campsite campsite the dates were booked at, or null while it loads (locations are then
 *        shown as "Location 1", "Location 2", ...)
 * @param bookings location index -> the dates booked at that location
 * @param onDismiss called when the dialog is closed
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BookedDatesDialog(
    campsite: Campsite?,
    bookings: Map<Int, List<LocalDate>>,
    onDismiss: () -> Unit
) {
    val format = DateTimeFormatter.ofPattern("MMM d, yyyy", LocalLocale.current.platformLocale)
    val runs = bookings.mapValues { (_, dates) -> consecutiveRanges(dates) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your Booked Dates") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (runs.isEmpty()) {
                    Text("No booked dates found for this campsite.", fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                }
                runs.forEach { (location, ranges) ->
                    Text(
                        text = campsite?.let { locationName(it, location) } ?: "Location ${location + 1}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    ranges.forEach { (start, end) ->
                        Text(
                            text = if (start == end) start.format(format)
                                   else "${start.format(format)} – ${end.format(format)}",
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                // Same calendar as the campsite's "Dates" popup, highlighting the booked days
                AvailableDatesCalendar(
                    ranges = runs.values.flatten().map { (start, end) -> start.atStartOfDay() to end.atStartOfDay() }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
