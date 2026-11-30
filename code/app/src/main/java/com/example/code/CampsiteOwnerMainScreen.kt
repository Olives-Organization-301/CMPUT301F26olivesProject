/**
 * Campsite owner screens and workflows.
 *
 * [CampsiteOwnerLoginScreen]    Owner sign-up and login. Supports US 02.01.01.
 * [CampsiteOwnerMainScreen]     Owner campsite dashboard and management actions:
 *                               US 02.01.02–02.01.04, US 02.02.01, US 02.03.01,
 *                               US 02.04.01–02.04.08, US 02.05.01, US 02.06.01,
 *                               US 02.07.01–02.07.03, US 02.08.01, US 02.09.01,
 *                               US 02.10.01–02.10.02, and US 02.12.01.
 * [AddEditCampsite]             Register a campsite and create or update its details:
 *                               name, location, amenities, occupancy, map coordinates,
 *                               optional image, tags, and rules. Supports US 02.01.01–02.01.03.
 * [LotteryDialog]               Configure individual and shared lottery listings, periods,
 *                               participating campsites, winner count, and optional waitlist
 *                               capacity. Supports US 02.04.01–02.04.08.
 * [NotificationDialog]          Send messages to lottery waitlist entrants and view sent
 *                               notifications. Supports US 02.10.01–02.10.02.
 * [CampsiteOwnerProfileScreen]  View and manage campsite owner profile details.
 * [EditCampsiteOwnerProfileDialog] Edit owner contact information and profile image.
 * [QRCodeImage]                 Display the unique campsite QR code. Supports US 02.02.01.
 *
 * Reservation actions on the dashboard support viewing currently booked dates
 * (US 02.06.01), active, past, and cancelled reservations (US 02.07.01–02.07.03),
 * rejecting a reservation (US 02.08.01), and messaging a reserving user (US 02.12.01).
 * Lottery waitlist tools support viewing entrants (US 02.09.01) and automatic winner
 * selection after registration closes (US 02.05.01).
 */
package com.example.code

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar
import java.util.Date
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.DialogProperties
import com.example.code.classes.Alert
import com.example.code.classes.AppState
import com.example.code.classes.Campsite
import com.example.code.classes.CampsiteOwner
import com.example.code.classes.ChatMessage
import com.example.code.classes.Coordinates
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import com.example.code.classes.OwnerThemeColors
import com.example.code.classes.SharedLottery

private val OwnerLightColors = OwnerThemeColors(
    gradient = listOf(Color(0xFFFFF8EE), Color(0xFFFDE8CB)),
    title = Color(0xFF2B1B17),
    subtitle = Color(0xFF7A6A62),
    footer = Color(0xFF1A1A1A),
    primaryButton = Color(0xFF45238A),
    primaryText = Color.White,
    secondaryButton = Color(0xFF6B49B0),
    secondaryText = Color.White
)

private val OwnerDarkColors = OwnerThemeColors(
    gradient = listOf(Color(0xFF101828), Color(0xFF1F2B45)),
    title = Color.White,
    subtitle = Color(0xFF9AA5BD),
    footer = Color.White,
    primaryButton = Color(0xFFFFB84D),
    primaryText = Color(0xFF1A1A1A),
    secondaryButton = Color(0xFFFFE7BF),
    secondaryText = Color(0xFF1A1A1A)
)

/**
 * **This was made using Codex on November 27, 2026. Prompt: Can you please document the campsite owner screens?
 * Campsite owner dashboard for managing owned campsites, lottery listings, reservations,
 * entrant notifications, and campsite QR codes.
 *
 * Supports US 02.01.03 (update details), US 02.01.04 (view details), US 02.02.01 (QR code),
 * US 02.03.01 (view owned campsites), US 02.04.01–02.04.08 (create and update individual
 * or shared lottery listings, registration and booking periods, winner count, and waitlist
 * capacity), US 02.05.01 (draw winners after registration closes), US 02.06.01 (view booked
 * dates), US 02.07.01–02.07.03 (active, past, and cancelled reservations), US 02.08.01
 * (reject reservations), US 02.09.01 (view waitlist entrants), US 02.10.01–02.10.02
 * (send and review notifications), and US 02.12.01 (message a reserving user).
 *
 * @param navController Navigation controller used to open related owner screens.
 * @param appState Shared application state containing the signed-in owner and repositories.
 * @param darkTheme Whether the dashboard uses its dark color palette.
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CampsiteOwnerMainScreen(
    navController: NavController,
    appState: AppState,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val context = LocalContext.current
    var searchString by remember { mutableStateOf("") }
    var newCampsiteRules by remember(appState.userID) { mutableStateOf<List<String>?>(null) }
    var loadingDefaultRules by remember(appState.userID) { mutableStateOf(false) }
    var creatingCampsite by remember(appState.userID) { mutableStateOf(false) }
    var showQRCodeDialog by remember { mutableStateOf(false) }
    var selectedQRCampsite by remember { mutableStateOf<Campsite?>(null) }
    var ownerName by remember { mutableStateOf("Campsite Owner") }
    var currentOwnerObj by remember { mutableStateOf<CampsiteOwner?>(null) }
    var showEdit by remember { mutableStateOf<Campsite?>(null) }
    var showLottery by remember { mutableStateOf<Campsite?>(null) }
    var savingLottery by remember { mutableStateOf(false) }
    var showAlert by remember { mutableStateOf<Campsite?>(null) }
    var showReservations by remember { mutableStateOf<Campsite?>(null) }
    var showReservationList by remember(appState.userID) { mutableStateOf(false) }
    val format = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    val colors = if (darkTheme) OwnerDarkColors else OwnerLightColors

    // The owner's campsites, as loaded when the screen opens (plus ones added/edited here)
    val previewCampsites = remember {
        mutableStateListOf<Campsite>()
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    // Load real campsites and owner name using viewCampsites function
    LaunchedEffect(appState.userID) {
        val ownerID = appState.userID
        if (!ownerID.isNullOrBlank()) {
            try {
                appState.owners.searchCampsiteOwner(ownerID) { owner ->
                    mainHandler.post {
                        if (owner != null) {
                            ownerName = owner.username.ifBlank { owner.email }
                            owner.viewCampsites(appState.campsites) { campsites ->
                                mainHandler.post {
                                    previewCampsites.clear()
                                    previewCampsites.addAll(campsites)
                                }
                            }
                        } else {
                            appState.campsites.getCampsitesForOwner(ownerID) { campsites ->
                                mainHandler.post {
                                    previewCampsites.clear()
                                    previewCampsites.addAll(campsites)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Prevent crash
            }
        }
    }

    val filteredCampsites = if (searchString.isBlank()) {
        previewCampsites
    } else {
        previewCampsites.filter { it.getName().contains(searchString, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(colors.gradient))
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            Box(modifier = Modifier.weight(1f)) {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    // Signed in owner verification banner
                    Text(
                        text = "Signed in as: $ownerName",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colors.title,
                        modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                    )

                    // Search Bar
                    TextField(
                        value = searchString,
                        onValueChange = { searchString = it },
                        placeholder = { Text("Search for your campsite", color = colors.subtitle) },
                        shape = RoundedCornerShape(28.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.title.copy(alpha = 0.06f),
                            unfocusedContainerColor = colors.title.copy(alpha = 0.04f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.title,
                            unfocusedTextColor = colors.title
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )

                    // The Cards of Campsites
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(filteredCampsites) { preview ->
                            val matchedCampsite = appState.campsites.campsites.firstOrNull {
                                it.campsiteID == preview.campsiteID
                            }
                            // Prefer the live copy, so saved lottery dates and photos show up straight away
                            val site = matchedCampsite ?: preview
                            val shared = site.sharedLotteryID?.let { appState.campsites.sharedLotteries.find(it) }
                            val thumbnail = matchedCampsite.thumbnailPhoto() ?: preview.thumbnailPhoto()

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(135.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFB0B0B0))
                            ) {
                                CampsiteImageBackground(
                                    image = thumbnail,
                                    defaultImage = R.drawable.campsite_thumbnail,
                                    fallback = Color(0xFFB0B0B0),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides Color.White
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(preview.getName().ifBlank { "Campsite" }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                                                Text(preview.ownerLocation(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f))
                                                Text("Entry: " + ((shared?.opens ?: site.getStartDate())?.pickerMillis()?.let { format.format(Date(it)) } ?: "Not set"), fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                                Text("End: " + ((shared?.closes ?: site.getEndDate())?.pickerMillis()?.let { format.format(Date(it)) } ?: "Not set"), fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            var showMenu by remember { mutableStateOf(false) }

                                            Button(
                                                onClick = { showMenu = true },
                                                shape = RoundedCornerShape(20.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryButton, contentColor = colors.primaryText),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text("Menu", maxLines = 1, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            // Codex prompts: "for when menu is clicked on a campsite for campsite owner, i can't scroll down fix that"
                                            // "check the stash changes, there was a menu re-work so apply the logic of the change on that"
                                            // "remove the older menu code"
                                            if (showMenu) {
                                                AlertDialog(
                                                    onDismissRequest = { showMenu = false },
                                                    title = { Text(preview.getName()) },
                                                    confirmButton = {
                                                        TextButton(onClick = { showMenu = false }) {
                                                            Text("Close")
                                                        }
                                                    },
                                                    text = {
                                                        Column(Modifier.verticalScroll(rememberScrollState())) {
                                                            TextButton(onClick = {
                                                                showMenu = false
                                                                showEdit = preview
                                                            }) { Text("Edit") }
                                                            TextButton(onClick = {
                                                                showMenu = false
                                                                showLottery = preview
                                                            }) { Text("Lottery") }
                                                            TextButton(onClick = {
                                                                showMenu = false
                                                                showAlert = preview
                                                            }) { Text("Alert") }
                                                            TextButton(onClick = {
                                                                showMenu = false
                                                                showReservations = preview
                                                            }) { Text("Reservations") }
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                FloatingActionButton(
                    onClick = {
                        val ownerID = appState.userID
                        if (ownerID != null && !loadingDefaultRules && newCampsiteRules == null) {
                            loadingDefaultRules = true
                            appState.owners.getDefaultCampsiteRules(ownerID)
                                .addOnCompleteListener { result ->
                                    loadingDefaultRules = false
                                    if (appState.userID == ownerID) {
                                        if (result.isSuccessful) {
                                            newCampsiteRules = result.result
                                        } else {
                                            Toast.makeText(context, "Could not load default rules and policies", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                        }
                    },
                    containerColor = colors.primaryButton,
                    contentColor = colors.primaryText,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) { Icon(Icons.Filled.Add, contentDescription = "Add campsite") }
            }

            // Bottom Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.title.copy(alpha = 0.05f))
                    .navigationBarsPadding()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showReservationList = true },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondaryButton.copy(alpha = 0.4f), contentColor = colors.title),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp)
                ) { Text("List", maxLines = 1, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

                Button(
                    onClick = { showQRCodeDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondaryButton.copy(alpha = 0.4f), contentColor = colors.title),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp)
                ) { Text("QR Code", maxLines = 1, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

                Button(
                    // Codex prompt: "is it possible to have that version of account back"
                    onClick = { navController.navigate("campsiteOwnerProfileScreen") },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondaryButton.copy(alpha = 0.4f), contentColor = colors.title),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp)
                ) { Text("Account", maxLines = 1, fontSize = 13.sp, fontWeight = FontWeight.Bold) }

                Button(
                    onClick = { navController.navigate("campsiteChat") },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondaryButton.copy(alpha = 0.4f), contentColor = colors.title),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(4.dp)
                ) { Text("Messages", maxLines = 1, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showQRCodeDialog) {
        AlertDialog(
            onDismissRequest = { showQRCodeDialog = false },
            title = {
                Text(
                    text = "Generate QR Code",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (previewCampsites.isEmpty()) {
                        Text(
                            text = "No campsites available to generate QR code.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 300.dp)
                        ) {
                            items(previewCampsites) { campsite ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0E0D0))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(campsite.getName(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text(campsite.ownerLocation(), fontSize = 12.sp, color = Color.DarkGray)
                                        }
                                        Button(
                                            onClick = {
                                                selectedQRCampsite = campsite
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF274690))
                                        ) {
                                            Text("Generate QR code", fontSize = 11.sp, color = Color.White, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQRCodeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    selectedQRCampsite?.let { campsite ->
        AlertDialog(
            onDismissRequest = { selectedQRCampsite = null },
            title = {
                Text(
                    text = "QR Code: ${campsite.getName()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Scanning this QR code links entrants to Campsite Details.", fontSize = 13.sp, color = Color.Gray)
                    Spacer(Modifier.height(16.dp))

                    QRCodeImage(
                        data = campsite.campsiteID.ifBlank { campsite.getName() },
                        modifier = Modifier
                            .size(180.dp)
                            .background(Color.White, RoundedCornerShape(8.dp))
                    )

                    Spacer(Modifier.height(16.dp))
                    Text("Location: ${campsite.ownerLocation()}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matchedCampsite = appState.campsites.campsites.firstOrNull {
                            it.campsiteID == campsite.campsiteID
                        }
                        if (matchedCampsite != null) {
                            appState.viewingCampsiteID = matchedCampsite.campsiteID
                            selectedQRCampsite = null
                            showQRCodeDialog = false
                            navController.navigate("campsiteDetails")
                        } else {
                            selectedQRCampsite = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF274690))
                ) {
                    Text("Test Scan (View Details)", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedQRCampsite = null }) {
                    Text("Close")
                }
            }
        )
    }

    newCampsiteRules?.let { defaultRules ->
        AddEditCampsite(
            title = "Add Campsite",
            initial = null,
            defaultRules = defaultRules,
            saving = creatingCampsite,
            onDismiss = { if (!creatingCampsite) newCampsiteRules = null },
            onSave = save@{ newCampsite ->
                val ownerID = appState.userID ?: return@save
                if (creatingCampsite) return@save
                creatingCampsite = true
                appState.campsites.generateUniqueCampsiteID { uniqueId ->
                    val opens = lotteryNow().withNano(0)
                    val closes = opens.plusDays(7)
                    // The form's draft has no owner or ID yet, so build the real campsite from it
                    val realCampsite = Campsite(
                        name = newCampsite.getName(),
                        ownerID = ownerID,
                        campsiteID = uniqueId,
                        maxOccupancy = newCampsite.getMaxOccupancy().toMutableList(),
                        price = 50.0f,
                        rating = 5.0f,
                        coordinates = newCampsite.getCoordinates().toMutableList(),
                        detailsImage = newCampsite.getDetailsImage(),
                        thumbnailImage = newCampsite.getThumbnailImage(),
                        lotteryStartDate = opens,
                        lotteryEndDate = closes,
                        vacationStartTimes = newCampsite.getVacationStartTimes().toMutableList()
                    )
                    realCampsite.setDescription(newCampsite.getDescription())
                    realCampsite.setTags(newCampsite.getTags())
                    realCampsite.setRules(newCampsite.getRules())
                    appState.campsites.addCampsite(realCampsite, saveRulesAsOwnerDefault = true)
                        .addOnSuccessListener {
                            if (appState.userID == ownerID) {
                                previewCampsites.add(realCampsite)
                                newCampsiteRules = null
                            }
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Could not save campsite", Toast.LENGTH_LONG).show()
                        }
                        .addOnCompleteListener { creatingCampsite = false }
                }
            }
        )
    }

    showEdit?.let { current ->
        AddEditCampsite(
            title = "Edit Campsite",
            initial = current,
            onDismiss = { showEdit = null },
            onSave = { updated ->
                val coordinates = updated.getMainCoordinates()
                val newImage = updated.thumbnailPhoto().orEmpty()
                appState.campsites.updateCampsiteDetails(
                    current.campsiteID,
                    updated.getName(),
                    coordinates?.getCity().orEmpty(),
                    updated.getDescription(),
                    updated.getPeakOccupancy(),
                    coordinates?.getLatitude(),
                    coordinates?.getLongitude(),
                    updated.getTags(),
                    updated.getRules(),
                    // Only send the stay dates if the owner changed them
                    updated.getVacationStartTimes().singleOrNull().takeIf {
                        updated.getVacationStartTimes() != current.getVacationStartTimes()
                    }
                ).addOnSuccessListener {
                    // Keep showing the old photo until the new one is saved
                    updated.setThumbnailImage(current.getThumbnailImage())
                    updated.setDetailsImage(current.getDetailsImage())
                    val index = previewCampsites.indexOfFirst { it.campsiteID == current.campsiteID }
                    if (index >= 0) previewCampsites[index] = updated
                    val changedImage = newImage.takeIf { it != current.thumbnailPhoto().orEmpty() }
                    appState.campsites.updateCampsiteListing(current.campsiteID, updated.getName(), changedImage)
                        .addOnSuccessListener {
                            updated.setThumbnailImage(newImage.ifBlank { null })
                            updated.setDetailsImage(newImage.ifBlank { null })
                            val index = previewCampsites.indexOfFirst { it.campsiteID == current.campsiteID }
                            if (index >= 0) previewCampsites[index] = updated
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Could not save campsite image", Toast.LENGTH_LONG).show()
                        }
                }.addOnFailureListener {
                    Toast.makeText(context, "Could not save campsite changes", Toast.LENGTH_LONG).show()
                }
                showEdit = null
            }
        )
    }

    // US 02.04.08. Prompt: "work on 2.04.08". Offer a site's participation in its
    // owner's dialog; the coordinator may select offered sites from other owners.
    showLottery?.let { current ->
        val live = appState.campsites.campsites.firstOrNull { it.campsiteID == current.campsiteID }
        val groupID = if (live == null) current.sharedLotteryID else live.sharedLotteryID
        val group = groupID?.let { appState.campsites.sharedLotteries.find(it) }
        val eligibleSites = appState.campsites.campsites.filter {
            (it.getOwnerID() == appState.userID || it.allowSharedLottery) && it.sharedLotteryID == null &&
                    !it.isLotteryDrawn() && it.getWaitingList().isEmpty()
        }
        val options = (eligibleSites + appState.campsites.campsites.filter {
            it.campsiteID in group?.campsiteIDs.orEmpty()
        }).distinctBy { it.campsiteID }
        LotteryDialog(
            campsite = current,
            liveCampsite = live,
            group = group,
            groupLoading = groupID != null && group == null,
            canEditGroup = group == null || group.ownerID == appState.userID,
            campsiteOptions = options,
            offered = live?.allowSharedLottery == true,
            onOffer = { offered ->
                val ownerID = appState.userID ?: return@LotteryDialog
                appState.campsites.setSharedLotteryOffer(current.campsiteID, ownerID, offered)
                    .addOnCompleteListener { result ->
                        if (!result.isSuccessful || result.result != true)
                            Toast.makeText(context, "Could not update shared lottery offer", Toast.LENGTH_LONG).show()
                    }
            },
            entrantNames = appState.entrants.entrants.associate { it.getUserID() to it.name.ifBlank { it.username } },
            saving = savingLottery,
            onDismiss = { if (!savingLottery) showLottery = null },
            onSave = save@{ startMillis, endMillis, capacity, selected, winnerCount ->
                if (savingLottery) return@save
                val ownerID = appState.userID
                val start = Instant.ofEpochMilli(startMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                val end = Instant.ofEpochMilli(endMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                if (ownerID == null) return@save
                if (end.isBefore(start) || end.isBefore(lotteryNow().toLocalDate())) {
                    Toast.makeText(context, "Choose valid lottery dates", Toast.LENGTH_LONG).show()
                    return@save
                }
                savingLottery = true
                val savedStart = if (startMillis == (live ?: current).getStartDate()?.pickerMillis()) {
                    live?.getStartDate() ?: Instant.ofEpochMilli(startMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
                } else start.atStartOfDay()
                val savedEnd = if (endMillis == (live ?: current).getEndDate()?.pickerMillis()) {
                    live?.getEndDate() ?: Instant.ofEpochMilli(endMillis).atZone(ZoneId.systemDefault()).toLocalDateTime()
                } else end.atTime(23, 59, 59)
                val saveTask = if (group != null || selected.size > 1) {
                    appState.campsites.sharedLotteries.save(
                        groupID, ownerID, selected,
                        if (group?.opens?.pickerMillis() == startMillis) group.opens else start.atStartOfDay(),
                        if (group?.closes?.pickerMillis() == endMillis) group.closes else end.atTime(23, 59, 59),
                        capacity, winnerCount
                    )
                } else {
                    appState.campsites.updateLotteryListing(current.campsiteID, ownerID, savedStart, savedEnd, capacity)
                }
                saveTask.addOnCompleteListener { result ->
                    savingLottery = false
                    if (result.isSuccessful && result.result == true) {
                        // The card reads the live campsite, which picks up the new dates and capacity
                        showLottery = null
                    } else {
                        Toast.makeText(context, "Could not save. Check the registration dates, campsite selection, and waitlist size.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    showAlert?.let { current ->
        NotificationDialog(
            campsite = appState.campsites.campsites.firstOrNull { it.campsiteID == current.campsiteID } ?: current,
            onDismiss = { showAlert = null },
            ownerName = ownerName,
            appState = appState
        )
    }

    val ownerID = appState.userID
    if (showReservationList && ownerID != null) {
        OwnerReservationListDialog(
            messages = appState.chat.messages,
            ownerID = ownerID,
            campsiteNames = previewCampsites.associate { it.campsiteID to it.getName() },
            entrantNames = appState.entrants.entrants.associate {
                it.getUserID() to it.name.ifBlank { it.username }
            },
            onDismiss = { showReservationList = false }
        )
    }

    showReservations?.let { current ->
        val siteMessages = appState.chat.messages.filter {
            it.campsiteID == current.campsiteID && it.ownerID == appState.userID
        }
        val decisions = ownerReservationDecisions(siteMessages)
        val entrantsById = appState.entrants.entrants.associateBy { it.getUserID() }
        val confirmed = decisions.filter { it.type == RESERVATION_CONFIRMED }
        val declined = decisions.filter { it.type == RESERVATION_DECLINED }
        AlertDialog(
            onDismissRequest = { showReservations = null },
            title = { Text("Reservations: ${current.getName()}", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Booked dates: ${ownerBookedDates(siteMessages).joinToString().ifBlank { "None" }}")
                    Text("Active reservations", fontWeight = FontWeight.Bold)
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 170.dp)) {
                        items(confirmed) { decision ->
                            val entrant = entrantsById[decision.entrantID]
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(entrant?.name?.ifBlank { entrant.username } ?: decision.entrantID)
                                Text("Location ${decision.locationIndex + 1}: ${decision.stayDates.joinToString()}")
                                if (decision.rulesAcknowledged) Text("Campsite rules acknowledged")
                                TextButton(onClick = reject@{
                                    if (decision.lotteryID.isNotBlank()) {
                                        val ownerID = appState.userID ?: return@reject
                                        appState.campsites.sharedLotteries.reject(decision, ownerID)
                                            .addOnCompleteListener {
                                                if (!it.isSuccessful || it.result != true) {
                                                    Toast.makeText(context, "Could not reject reservation", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        return@reject
                                    }
                                    val now = System.currentTimeMillis()
                                    appState.chat.addMessage(ChatMessage(
                                        campsiteID = current.campsiteID, campsiteName = current.getName(),
                                        sender = ownerName, timestamp = Date(now).toString(),
                                        text = "The owner rejected your reservation for Location ${decision.locationIndex + 1}.",
                                        fromOwner = true, entrantID = decision.entrantID,
                                        ownerID = appState.userID.orEmpty(), automated = true,
                                        type = RESERVATION_DECLINED, locationIndex = decision.locationIndex, sentAt = now
                                    ))
                                    entrantsById[decision.entrantID]?.let { entrant ->
                                        val hasOtherConfirmed = ownerReservationDecisions(
                                            appState.chat.conversation(current.campsiteID, decision.entrantID) +
                                                    appState.chat.messages.filter {
                                                        it.campsiteID == current.campsiteID && it.entrantID == decision.entrantID
                                                    }
                                        ).any { it.type == RESERVATION_CONFIRMED && it.locationIndex != decision.locationIndex }
                                        if (!hasOtherConfirmed) appState.entrants.removeEntrantCampsite(
                                            entrant, RESERVED_CAMPSITES, current.campsiteID
                                        )
                                    }
                                }) { Text("Reject reservation") }
                            }
                        }
                    }
                    Text("Cancelled reservations", fontWeight = FontWeight.Bold)
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 120.dp)) {
                        items(declined) { decision ->
                            Text("${entrantsById[decision.entrantID]?.name ?: decision.entrantID} · Location ${decision.locationIndex + 1}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReservations = null }) { Text("Close") } }
        )
    }
}

/** Codex prompt: "so for campsite owner, when list is clicked, I want there to be options for past reservations and active reservations"
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param messages      Every chat message (reservations are read from these)
 * @param ownerID       The logged-in owner
 * @param campsiteNames campsiteID -> name, for the rows
 * @param entrantNames  entrantID -> name, for the rows (falls back to the ID)
 * @param onDismiss     Called when the popup is closed
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun OwnerReservationListDialog(
    messages: List<ChatMessage>,
    ownerID: String,
    campsiteNames: Map<String, String>,
    entrantNames: Map<String, String>,
    onDismiss: () -> Unit,
) {
    var past by rememberSaveable { mutableStateOf(false) }
    val reservations = ownerReservationList(messages, ownerID, LocalDate.now(), past)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reservations") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !past,
                    onClick = { past = false },
                    label = { Text("Active reservations") }
                )
                FilterChip(
                    selected = past,
                    onClick = { past = true },
                    label = { Text("Past reservations") }
                )
                if (reservations.isEmpty()) {
                    Text(if (past) "No past reservations" else "No active reservations")
                } else {
                    key(past) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(reservations) { reservation ->
                                Column {
                                    Text(
                                        campsiteNames[reservation.campsiteID]
                                            ?: reservation.campsiteName.ifBlank { "Campsite unavailable" },
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(entrantNames[reservation.entrantID]?.ifBlank { null } ?: reservation.entrantID)
                                    Text("Location ${reservation.locationIndex + 1}")
                                    Text(reservation.reservationDates().distinct().sorted().joinToString()
                                        .ifBlank { "Booked stay dates unavailable" })
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/** Popup form for campsite owners to add or edit campsite details.
 *  Captures name, location, description and amenities, maximum occupancy, map coordinates,
 *  optional image URL, tags, booking dates, registration dates, and rules and policies.
 *
 *  A new listing starts with the owner's [defaultRules] and requires nonblank rules.
 *  An existing listing starts with its own published rules. Closing the rules editor
 *  keeps the draft in this form. Saving the campsite publishes the nonblank lines.
 *
 *  Codex prompt: "for campsite being added in campsite owner let there be an option at the
 *  bottom that requires to be filled and it be about rules and policies, can be exited but its
 *  automatically saved, and then if there is content inside let there be an edit option,
 *  when campsite is made, for that certain owner let there rules and policies be the default
 *  for a new campsite that can be edited"
 *
 *  Prompt: "US 02.01.02 As a campsite owner, I want to provide campsite details including
 *  name, location, description (amenities), maximum occupancy, map location, optional image, and tags."
 *  Implemented with Android Studio AI Agent.
 *
 * Dialog for creating a campsite or editing its owner-provided details.
 * Supports US 02.01.01 (register a campsite) and US 02.01.02–02.01.03 (provide and update
 * its name, location, amenities, occupancy, map coordinates, optional image, tags, and rules).
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param title        Heading shown at the top (e.g. "Add Campsite" or "Edit Campsite")
 * @param initial      The campsite being edited, or null to create a new one
 * @param onDismiss    Called when the form is closed without saving
 * @param defaultRules The owner's saved rules, used to start a new campsite's rules
 * @param saving       True while a save is in progress (disables saving again)
 * @param onSave       Called with the filled-in draft campsite. A new campsite has a blank
 *                     owner and ID; the caller fills those in
 */
@Composable
fun AddEditCampsite(
    title: String,
    initial: Campsite?,
    onDismiss: () -> Unit,
    defaultRules: List<String> = emptyList(),
    saving: Boolean = false,
    onSave: (Campsite) -> Unit,
) {
    val initialCoordinates = initial?.getMainCoordinates()
    // The form edits one stay-date range (the date picker can't show several)
    val initialStay = initial?.getVacationStartTimes()?.singleOrNull()
    var name by remember { mutableStateOf(initial?.getName() ?: "") }
    var location by remember { mutableStateOf(initialCoordinates?.getCity() ?: "") }
    var stayStartMillis by remember { mutableStateOf(initialStay?.first?.pickerMillis()) }
    var stayEndMillis by remember { mutableStateOf(initialStay?.second?.pickerMillis()) }
    var campsiteImage by remember { mutableStateOf(initial.thumbnailPhoto().orEmpty()) }
    var description by remember { mutableStateOf(initial?.getDescription() ?: "") }
    var occupancy by remember { mutableStateOf(initial?.getPeakOccupancy()?.toString() ?: "4") }
    var tagsText by remember { mutableStateOf(initial?.getTags()?.joinToString(", ") ?: "") }
    var latitude by remember { mutableStateOf(initialCoordinates?.getLatitude()?.toString() ?: "") }
    var longitude by remember { mutableStateOf(initialCoordinates?.getLongitude()?.toString() ?: "") }
    var rulesText by rememberSaveable(initial?.campsiteID) {
        mutableStateOf((initial?.getRules() ?: defaultRules).joinToString("\n"))
    }
    var showRulesEditor by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val format = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    val (processingPhoto, takePhoto, openPhotoPicker) = rememberPhotoPicker { campsiteImage = it }

    val startText = stayStartMillis?.let { format.format(Date(it)) } ?: "Not set"
    val endText = stayEndMillis?.let { format.format(Date(it)) } ?: "Not set"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            // Untouched stay dates keep the campsite's own ranges; picked ones become one range
                            val stays = if (stayStartMillis == initialStay?.first?.pickerMillis() &&
                                stayEndMillis == initialStay?.second?.pickerMillis()
                            ) initial?.getVacationStartTimes().orEmpty()
                            else listOfNotNull(stayRange(stayStartMillis, stayEndMillis))
                            // A draft: a new campsite gets its owner, ID and lottery dates when it's saved
                            val draft = Campsite(
                                name = name,
                                ownerID = initial?.getOwnerID().orEmpty(),
                                campsiteID = initial?.campsiteID.orEmpty(),
                                maxOccupancy = mutableListOf(occupancy.toIntOrNull() ?: 4),
                                price = initial?.getPrice() ?: 50.0f,
                                rating = initial?.getRating(),
                                coordinates = mutableListOf(Coordinates(
                                    country = "Canada",
                                    region = "",
                                    city = location,
                                    address = location,
                                    latitude = latitude.toDoubleOrNull(),
                                    longitude = longitude.toDoubleOrNull()
                                )),
                                detailsImage = campsiteImage.ifBlank { null },
                                thumbnailImage = campsiteImage.ifBlank { null },
                                lotteryStartDate = initial?.getStartDate(),
                                lotteryEndDate = initial?.getEndDate(),
                                vacationStartTimes = stays.toMutableList()
                            ).apply {
                                setDescription(description.trim())
                                setTags(tagsText.split(",").map(String::trim).filter(String::isNotEmpty))
                                setRules(rulesText.lineSequence().map(String::trim).filter(String::isNotEmpty).toList())
                                // Keep the lottery details the rest of the owner screen reads
                                waitlistCapacity = initial?.waitlistCapacity
                                sharedLotteryID = initial?.sharedLotteryID
                                allowSharedLottery = initial?.allowSharedLottery == true
                                initial?.let { setWaitingList(it.getWaitingList()) }
                            }
                            onSave(draft)
                        },
                        enabled = !saving && name.isNotBlank() &&
                                ((stayStartMillis == null && stayEndMillis == null) ||
                                        (stayStartMillis != null && stayEndMillis != null &&
                                                !stayEndMillis!!.pickerDate().isBefore(stayStartMillis!!.pickerDate()))) &&
                                (initial != null || rulesText.isNotBlank()) &&
                                occupancy.toIntOrNull()?.let { it > 0 } == true &&
                                ((latitude.isBlank() && longitude.isBlank()) ||
                                        (latitude.toDoubleOrNull()?.let { lat ->
                                            longitude.toDoubleOrNull()?.let { lon -> lat in -90.0..90.0 && lon in -180.0..180.0 }
                                        } == true)) &&
                                !processingPhoto
                    ) {
                        Text("Save")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Campsite name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Location")
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Address or place name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description and amenities") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                    OutlinedTextField(
                        value = occupancy,
                        onValueChange = { occupancy = it.filter(Char::isDigit) },
                        label = { Text("Maximum occupancy") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it },
                        label = { Text("Map latitude (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it },
                        label = { Text("Map longitude (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Campsite Picture", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfilePicture(
                            profileImage = campsiteImage,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = takePhoto,
                                enabled = !processingPhoto,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Take a Picture", fontSize = 11.sp, maxLines = 1)
                            }

                            Button(
                                onClick = openPhotoPicker,
                                enabled = !processingPhoto,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Choose from Gallery", fontSize = 11.sp, maxLines = 1)
                            }

                            if (campsiteImage.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { campsiteImage = "" },
                                    enabled = !processingPhoto,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Remove", fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }

                    Text("Available stay dates")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickDate(context, null) { stayStartMillis = it } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Entry: $startText", maxLines = 1) }

                        OutlinedButton(
                            onClick = { pickDate(context, stayStartMillis) { stayEndMillis = it } },
                            modifier = Modifier.weight(1f)
                        ) { Text("End: $endText", maxLines = 1) }
                    }

                    Text(
                        if (initial == null) "Rules and policies (required)" else "Rules and policies",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedButton(
                        enabled = !saving,
                        onClick = { showRulesEditor = true }
                    ) {
                        Text(if (rulesText.isBlank()) "Add rules and policies" else "Edit rules and policies")
                    }
                }
            }
        }
    }

    if (showRulesEditor) {
        AlertDialog(
            onDismissRequest = { showRulesEditor = false },
            title = { Text("Rules and policies") },
            text = {
                OutlinedTextField(
                    value = rulesText,
                    onValueChange = { rulesText = it },
                    label = { Text("Campsite rules and policies") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(onClick = { showRulesEditor = false }) { Text("Done") }
            }
        )
    }
}

/**
 * Edits a solo lottery, or a shared one if several campsites are selected.
 *
 * US 02.04.06 and 02.04.07. Save dates and an optional waitlist cap from one editor.
 * Codex prompts: "work on user stories 2.04.07, 2.04.06, 2.05.01, how would the idea be implemented first"
 * and "work on it then, and make the test cases, and then document the code with the necessary prompts"
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsite        The campsite whose lottery is being edited
 * @param liveCampsite    The same campsite from the live listener (newest waitlist), or null
 * @param group           Its shared lottery, or null if it isn't in one
 * @param groupLoading    True while the shared lottery is still loading (editing is disabled)
 * @param canEditGroup    False if another owner coordinates the shared lottery
 * @param campsiteOptions Campsites that can be added to a shared lottery
 * @param offered         True if this campsite is offered to other owners' shared lotteries
 * @param onOffer         Called when the owner turns that offer on or off
 * @param entrantNames    entrantID -> name, for the waitlist
 * @param saving          True while a save is in progress
 * @param onDismiss       Called when the dialog is closed
 * @param onSave          Called with (registration start millis, end millis, waitlist cap or null,
 *                        selected campsite IDs, winner count)
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun LotteryDialog(
    campsite: Campsite,
    liveCampsite: Campsite?,
    group: SharedLottery?,
    groupLoading: Boolean,
    canEditGroup: Boolean,
    campsiteOptions: List<Campsite>,
    offered: Boolean,
    onOffer: (Boolean) -> Unit,
    entrantNames: Map<String, String>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Int?, List<String>, Int) -> Unit,
) {
    val context = LocalContext.current
    val format = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    var start by remember(campsite.campsiteID, group?.id) {
        mutableStateOf((group?.opens ?: (liveCampsite ?: campsite).getStartDate())?.pickerMillis())
    }
    var end by remember(campsite.campsiteID, group?.id) {
        mutableStateOf((group?.closes ?: (liveCampsite ?: campsite).getEndDate())?.pickerMillis())
    }
    val drawn = group?.drawn ?: (liveCampsite?.isLotteryDrawn() == true)
    val entrants = group?.entrants ?: liveCampsite?.getWaitingList().orEmpty()
    val currentCapacity = when {
        group != null -> group.capacity
        liveCampsite != null -> liveCampsite.waitlistCapacity
        else -> campsite.waitlistCapacity
    }
    var capacityText by rememberSaveable(campsite.campsiteID, group?.id) { mutableStateOf(currentCapacity?.toString().orEmpty()) }
    val anchorID = group?.anchorID ?: campsite.campsiteID
    var selected by remember(campsite.campsiteID, group?.id) {
        mutableStateOf(group?.campsiteIDs ?: listOf(anchorID))
    }
    val shared = group != null || selected.size > 1
    var winnersText by rememberSaveable(campsite.campsiteID, group?.id) { mutableStateOf((group?.winnerCount ?: 5).toString()) }
    val winners = winnersText.trim().toIntOrNull()
    val capacity = capacityText.trim().toIntOrNull()
    val capacityValid = capacityText.isBlank() || capacity != null && capacity > 0 && capacity >= entrants.size
    val now by registrationClock()
    val openingLocked = if (group != null) !now.isBefore(group.opens) else entrants.isNotEmpty()
    val editable = canEditGroup && !groupLoading && !drawn &&
            (group?.closes ?: liveCampsite?.getEndDate())?.let { now.isBefore(it) } != false
    val memberSelectionEnabled = editable && !openingLocked && !saving &&
            (group != null || campsiteOptions.any { it.campsiteID == anchorID })
    val selectionChanged = selected.toSet() != group?.campsiteIDs?.toSet()
    val membershipValid = !shared || selected.size >= 2 &&
            (!selectionChanged || start?.pickerDate()?.atStartOfDay()?.let { now.isBefore(it) } == true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lottery: ${campsite.getName()}") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    if (group == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = offered,
                                enabled = !saving,
                                onCheckedChange = onOffer,
                                modifier = Modifier.testTag("offerSharedLottery")
                            )
                            Text("Allow another owner to include this campsite in a shared lottery")
                        }
                    } else if (!canEditGroup) {
                        Text("Managed by the owner who created this shared lottery")
                    }
                    Text("Registration opens: " + (start?.let { format.format(Date(it)) } ?: "Not set"))
                    Text("Registration closes: " + (end?.let { format.format(Date(it)) } ?: "Not set"))
                    if (groupLoading) Text("Loading shared lottery…")
                    if (editable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(enabled = !openingLocked && !saving, onClick = { pickDate(context, null) { start = it } }) {
                                Text("Set opening", fontSize = 12.sp)
                            }
                            OutlinedButton(enabled = !saving, onClick = { pickDate(context, start) { end = it } }) {
                                Text("Set closing", fontSize = 12.sp)
                            }
                        }
                        OutlinedTextField(
                            value = capacityText,
                            onValueChange = { capacityText = it },
                            label = { Text("Waitlist capacity") },
                            supportingText = {
                                Text(if (capacityValid) "Leave blank for unlimited" else "Enter a positive limit of at least ${entrants.size}")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !saving
                        )
                    }
                }
                if (shared || memberSelectionEnabled && campsiteOptions.size > 1) {
                    item { Text("Campsites in this lottery", fontWeight = FontWeight.Bold) }
                    items(campsiteOptions.filter { memberSelectionEnabled || it.campsiteID in selected }, key = { "site-${it.campsiteID}" }) { option ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = option.campsiteID in selected,
                                modifier = Modifier.testTag("lotterySite_${option.campsiteID}"),
                                enabled = memberSelectionEnabled && option.campsiteID != anchorID,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + option.campsiteID else selected - option.campsiteID
                                }
                            )
                            Text(option.getName() + if (option.getOwnerID() != campsite.getOwnerID()) " (another owner)" else "")
                        }
                    }
                }
                if (shared && editable) {
                    item {
                        if (!membershipValid) Text("Select at least two campsites and an opening date in the future to change the campsite selection.")
                        OutlinedTextField(
                            value = winnersText,
                            onValueChange = { winnersText = it },
                            label = { Text("Number of winners") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            enabled = !saving,
                            singleLine = true
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    val count = currentCapacity?.let { "${entrants.size}/$it" } ?: "${entrants.size}"
                    Text("Waiting list ($count entrants)", fontWeight = FontWeight.Bold)
                }
                items(entrants, key = { it }) { entrantID ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entrantNames[entrantID]?.ifBlank { null } ?: entrantID, fontSize = 14.sp)
                        if (drawn) {
                            val locations = liveCampsite?.getLocationsWon(entrantID).orEmpty()
                            Text(
                                if (group != null) {
                                    if (entrantID in group.winners) "Selected" else "Not selected"
                                } else if (locations.isEmpty()) "Not selected"
                                else locations.joinToString { "Location ${it + 1}" },
                                fontSize = 13.sp,
                                color = if (locations.isNotEmpty()) Color(0xFF2E7D32) else Color.Gray
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (editable) {
                val selectedStart = start
                val selectedEnd = end
                TextButton(
                    enabled = !saving && capacityValid && membershipValid &&
                            (!shared || (winners ?: 0) > 0) && selectedStart != null && selectedEnd != null,
                    onClick = {
                        if (selectedStart != null && selectedEnd != null) {
                            onSave(selectedStart, selectedEnd, capacity, selected, winners ?: 5)
                        }
                    }
                ) { Text(if (saving) "Saving…" else "Save lottery") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/**
 * This date-time as epoch milliseconds in the phone's time zone (what the date picker uses).
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
private fun LocalDateTime.pickerMillis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
/**
 * Epoch milliseconds from the date picker, as a date in the phone's time zone.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 */
private fun Long.pickerDate() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

/** The picked stay dates as one range covering both whole days (null until both are picked)
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param startMillis The picked first day, in milliseconds (null if not picked)
 * @param endMillis   The picked last day, in milliseconds (null if not picked)
 * @return From the start of the first day to 23:59:59 on the last day, or null
 */
private fun stayRange(startMillis: Long?, endMillis: Long?): Pair<LocalDateTime, LocalDateTime>? {
    val start = startMillis?.pickerDate() ?: return null
    val end = endMillis?.pickerDate() ?: return null
    return start.atStartOfDay() to end.atTime(23, 59, 59)
}

/** The location line on the owner's cards: the main location's city
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @return The main location's city, or "Location" if it has none
 */
private fun Campsite.ownerLocation(): String =
    getMainCoordinates()?.getCity()?.ifBlank { null } ?: "Location"

/**
 * Draws a 384x384 black-and-white QR code that encodes the campsite's ID.
 *
 * Codex prompt: "just have one version of the UI, the one that has sign up and login and each
 * of entrant, owner and admin, and include the QR bitmap helper again"
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param campsiteID The campsite's ID (what scanning the code gives you)
 * @return The QR code image
 */
internal fun createCampsiteQrBitmap(campsiteID: String): Bitmap {
    val matrix = QRCodeWriter().encode(campsiteID, BarcodeFormat.QR_CODE, 384, 384)
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        if (matrix[index % matrix.width, index / matrix.width]) android.graphics.Color.BLACK
        else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
}

/**
 * Shows a QR code for [data] (made once per value with [createCampsiteQrBitmap]).
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param data     The text to encode (a campsite ID)
 * @param modifier Layout modifier for the image
 */
@Composable
fun QRCodeImage(data: String, modifier: Modifier = Modifier) {
    val image = remember(data) { createCampsiteQrBitmap(data).asImageBitmap() }
    Image(bitmap = image, contentDescription = "Campsite QR code", modifier = modifier)
}

/**
 * Opens Android's date picker, starting on today.
 *
 * I Used Opus 5.5 to document this function
 * Prompt: "Can you document this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @param context       Context used to show the dialog
 * @param minDateMillis Earliest day that can be picked, in milliseconds (null for no limit)
 * @param onSelected    Called with the picked day, in milliseconds
 */
private fun pickDate(context: Context, minDateMillis: Long?, onSelected: (Long) -> Unit) {
    val cal = Calendar.getInstance()
    val dialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            cal.set(year, month, day)
            onSelected(cal.timeInMillis)
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    )
    if (minDateMillis != null) {
        dialog.datePicker.minDate = minDateMillis
    }
    dialog.show()
}


// Following function implemented using claude
// link: https://claude.ai/share/d8be7657-48d6-449a-b318-31bc2c5f345d
/* Prompt:
The notification dialog in campsite owner main screen doesnt work as intended, its supposed to make a new chat message object to every entrant in the waitlist, like whats done in entrant messages screen
how do i fix this
* */

/**
 * Dialog that lets a campsite owner send an alert to everyone on a campsite's waitlist,
 * and review the alerts they have already sent.
 * @param campsite                  The campsite whose waitlist will receive the alert
 * @param onDismiss                 Called when the dialog is cancelled, dismissed, or after
 *                                  an alert is successfully sent
 * @param ownerName                 Display name of the owner, shown as the sender of each message
 * @param appState                  Shared app state; used to read the live campsite, its shared
 *                                  lottery, the entrants, and to store ChatMessages
 *
 * Implementation of US 02.10.01: Lets the owner write an optional title and a message, then
 * sends one ChatMessage to each waitlisted entrant (including shared lottery entrants).
 * Also provides a history of sent notifications grouped by send.
 * Prompt: "US 02.10.01 As a campsite owner, I want to send notifications to entrants who have
 * joined the waitlist for my campsite lottery."
 * Implemented with Claude
 */
@Composable
fun NotificationDialog(
    campsite: Campsite,
    onDismiss: () -> Unit,
    ownerName: String,
    appState: AppState
) {
    /**
     * [alertTitle]            Optional title of the alert
     * [alertBody]             The message text
     * [showSentAlerts]        Boolean for whether the "Notifications sent" history dialog is visible
     * [format]                Date format used to display when an alert was sent
     *
     * [waitlistEntrantIDs]    The list of entrant IDs that have entered the lottery for this campsite
     *                         Reads entrant IDs from appstate since previewcampsite lacks live data
     * [sendToWaitlist]        Creates one ChatMessage object visible to each entrant, the same format the entrant
     *                         Messages screen expects. Returns how many entrants were messaged
     *
     * [entrantNames]          Map of entrant ID to display name (falls back to username)
     * [sent]                  The owner's sent alerts for this campsite, with the per-entrant
     *                         copies regrouped into one row per send, newest first
     */
    val context = LocalContext.current
    var alertTitle by remember { mutableStateOf("") }
    var alertBody by remember { mutableStateOf("") }
    var showSentAlerts by remember { mutableStateOf(false) }
    val format = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    // Everyone on this campsite's waitlist. Read the live Campsite (and its shared lottery,
    // if it belongs to one), so people who joined after the owner screen loaded are included.
    /**
     * Everyone on this campsite's waitlist, plus its shared lottery's entrants if it's in one.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @return The entrant IDs, without duplicates
     */
    fun waitlistEntrantIDs(): List<String> {
        val live = appState.campsites.campsites.firstOrNull { it.campsiteID == campsite.campsiteID } ?: campsite
        val own = live.getWaitingList()
        val shared = live.sharedLotteryID?.let { appState.campsites.sharedLotteries.find(it) }?.entrants.orEmpty()
        return (own + shared).distinct()
    }

    // Records one Alert per entrant. The admin's notification log (AdminMainSearchScreen)
    // reads these, so every alert an owner sends shows up there.
    /**
     * Saves one Alert per entrant, for the admin's notification log.
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param entrantIDs The entrants the alert went to
     * @param owner      The sender's name
     * @param title      The alert's title (may be blank)
     * @param body       The alert's text
     */
    fun CreateAlert(entrantIDs: List<String>, owner: String, title: String, body: String) {
        for (entrantID in entrantIDs) {
            val alertID = UUID.randomUUID()
            val newAlert = Alert(alertID.toString(), title, body, entrantID, owner)
            appState.alerts.addAlert(newAlert)
        }
    }

    // One ChatMessage per entrant, same as the entrant Messages screen expects
    // (that's what entrants see, and what "View sent notifications" lists), plus an Alert for the admin log
    // made by Gabe & Opus 5.5, Nov 28, 2026; Prompt: "Can you fix this merge conflict?
    // conversation: https://claude.ai/share/e5566799-ec14-41ff-8dea-3ac3b47d85b1
    /**
     * Sends the notification to everyone on the waitlist as a chat message, and logs it with
     * [CreateAlert].
     *
     * I Used Opus 5.5 to document this function
     * Prompt: "Can you document this function?"
     * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
     * Date: Nov, 29, 2026
     *
     * @param title Optional title (put on the first line of the message)
     * @param body  The message text
     * @return How many entrants were messaged (0 if the waitlist is empty)
     */
    fun sendToWaitlist(title: String, body: String): Int {
        val entrantIDs = waitlistEntrantIDs()
        if (entrantIDs.isEmpty()) return 0
        val ownerID = appState.userID.orEmpty()
        val now = System.currentTimeMillis()
        val text = if (title.isBlank()) body.trim() else "${title.trim()}\n${body.trim()}"

        entrantIDs.forEach { entrantID ->
            appState.chat.addMessage(
                ChatMessage(
                    messageID = UUID.randomUUID().toString(),
                    campsiteID = campsite.campsiteID,
                    campsiteName = campsite.getName(),
                    sender = ownerName,
                    timestamp = Date(now).toString(),
                    text = text,
                    fromOwner = true,
                    entrantID = entrantID,
                    ownerID = ownerID,
                    automated = false,
                    type = MESSAGE_TEXT,
                    sentAt = now
                )
            )
        }
        CreateAlert(entrantIDs, ownerName, title.trim().ifBlank { campsite.getName() }, body.trim())
        return entrantIDs.size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send alert to entrants of ${campsite.getName()}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = { showSentAlerts = true }) {
                    Text("View sent notifications")
                }
                OutlinedTextField(
                    value = alertTitle,
                    onValueChange = { alertTitle = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alertBody,
                    onValueChange = { alertBody = it },
                    label = { Text("Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = alertBody.isNotBlank(),
                onClick = {
                    val count = sendToWaitlist(alertTitle, alertBody)
                    if (count == 0) {
                        Toast.makeText(context, "No entrants on the waitlist", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Sent to $count entrant(s)", Toast.LENGTH_SHORT).show()
                        alertTitle = ""
                        alertBody = ""
                        onDismiss()
                    }
                }
            ) {
                Text("Send Alert")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showSentAlerts) {
        // Group the per-entrant copies back into one row per send
        val entrantNames = appState.entrants.entrants.associate {
            it.getUserID() to it.name.ifBlank { it.username }
        }
        val sent = appState.chat.messages
            .filter {
                it.campsiteID == campsite.campsiteID &&
                        it.ownerID == appState.userID &&
                        it.fromOwner && !it.automated
            }
            .groupBy { it.sentAt to it.text }
            .map { (key, group) -> Triple(key.first, key.second, group.map { it.entrantID }) }
            .sortedByDescending { it.first }

        AlertDialog(
            onDismissRequest = { showSentAlerts = false },
            title = { Text("Notifications sent") },
            text = {
                if (sent.isEmpty()) {
                    Text("No notifications have been sent.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(sent, key = { "${it.first}-${it.second.hashCode()}" }) { (sentAt, text, recipients) ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(text, fontWeight = FontWeight.Bold)
                                Text(
                                    format.format(Date(sentAt)),
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    "To: " + recipients.joinToString {
                                        entrantNames[it]?.ifBlank { null } ?: it
                                    },
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSentAlerts = false }) { Text("Close") }
            }
        )
    }
}