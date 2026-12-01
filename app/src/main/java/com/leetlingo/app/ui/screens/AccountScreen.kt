package com.leetlingo.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoNinjaMascot
import com.kizitonwose.calendar.compose.HeatMapCalendar
import com.kizitonwose.calendar.compose.heatmapcalendar.rememberHeatMapCalendarState
import com.kizitonwose.calendar.core.firstDayOfWeekFromLocale
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import com.leetlingo.app.ui.theme.*

@Composable
fun AccountScreen(
    streakCount: Int = 0,
    streakActiveToday: Boolean = false,
    conqueredCount: Int = 0,
    onOpenSettings: () -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    var showInviteScreen by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings || showInviteScreen) {
        showSettings = false
        showInviteScreen = false
    }

    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false }
        )
        return
    }

    if (showInviteScreen) {
        InviteFriendsScreen(
            onBack = { showInviteScreen = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccountBlack) // OLED Pitch Black + Aesthetic Noise
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Account", color = AccountTextWhite, style = HelveticaTitle)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E1E1E))
                        .border(1.dp, AccountBorderGray, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Shinobi ID", color = AccountTextMuted, style = HelveticaSmall)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Editable Profile Card (Aesthetic Pitch Black, No Mascot)
            val context = androidx.compose.ui.platform.LocalContext.current
            val prefs = remember { context.getSharedPreferences("leetlingo_prefs", android.content.Context.MODE_PRIVATE) }
            var profileName by remember { mutableStateOf(prefs.getString("profile_name", "Karthik") ?: "Karthik") }
            var profileHandle by remember { mutableStateOf(prefs.getString("profile_handle", "karthik@domain.dev") ?: "karthik@domain.dev") }
            var leetCodeUrl by remember { mutableStateOf(prefs.getString("leetcode_url", "") ?: "") }
            var profilePicUri by remember { mutableStateOf(prefs.getString("profile_pic_uri", null)) }
            var showEditProfile by remember { mutableStateOf(false) }

            val pickImageLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                if (uri != null) {
                    try {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) { }
                    profilePicUri = uri.toString()
                    prefs.edit().putString("profile_pic_uri", uri.toString()).apply()
                }
            }

            val profileBitmap = remember(profilePicUri) {
                profilePicUri?.let { uriStr ->
                    try {
                        context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AccountCardBlack)
                    .border(1.dp, AccountBorderGray, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(ReelBlue.copy(alpha = 0.2f))
                                    .border(2.dp, ReelBlue, CircleShape)
                                    .clickable { pickImageLauncher.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                if (profileBitmap != null) {
                                    Image(
                                        bitmap = profileBitmap,
                                        contentDescription = "Profile Picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    val initials = profileName.trim().take(2).uppercase().ifBlank { "LL" }
                                    Text(initials, color = ReelBlue, style = HelveticaTitle)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(profileName, color = AccountTextWhite, style = HelveticaTitle)
                                Text(profileHandle, color = AccountTextMuted, style = HelveticaBody)
                                if (leetCodeUrl.isNotBlank()) {
                                    Text(leetCodeUrl, color = ReelBlue, style = HelveticaSmall)
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit Profile",
                            tint = AccountTextMuted,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { showEditProfile = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val streakColor = if (streakActiveToday) VaultYellow else ReflectRed
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = streakColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (streakActiveToday) "${streakCount}d Streak" else "${streakCount}d • In Danger",
                                color = streakColor,
                                style = HelveticaSubtitle
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Vault",
                                tint = AscendGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$conqueredCount Conquered", color = AscendGreen, style = HelveticaSubtitle)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // GitHub-Style Green Contribution Calendar
            Text("Activity Calendar", color = AccountTextMuted, style = HelveticaSmall)
            Spacer(modifier = Modifier.height(8.dp))
            GitHubContributionCalendar()

            Spacer(modifier = Modifier.height(14.dp))

            // Friends Strip (sorted by most questions solved, leftmost = highest)
            Text("Friends", color = AccountTextMuted, style = HelveticaSmall)
            Spacer(modifier = Modifier.height(8.dp))
            FriendsHorizontalStrip(onInviteClick = { showInviteScreen = true })

            if (showEditProfile) {
                var draftName by remember { mutableStateOf(profileName) }
                var draftHandle by remember { mutableStateOf(profileHandle) }
                var draftLc by remember { mutableStateOf(leetCodeUrl) }

                androidx.compose.ui.window.Dialog(onDismissRequest = { showEditProfile = false }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(AccountCardBlack)
                            .border(1.5.dp, AccountBorderGray, RoundedCornerShape(20.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Edit Profile", color = AccountTextWhite, style = HelveticaTitle)
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = { Text("Name", style = HelveticaSmall) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftHandle,
                                onValueChange = { draftHandle = it },
                                label = { Text("Email / Handle", style = HelveticaSmall) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftLc,
                                onValueChange = { draftLc = it },
                                label = { Text("LeetCode URL", style = HelveticaSmall) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Duo3DButton(
                                text = "Save Profile",
                                buttonColor = AscendGreen,
                                shadowColor = AscendGreenDark,
                                onClick = {
                                    profileName = draftName.trim().ifBlank { "Karthik" }
                                    profileHandle = draftHandle.trim().ifBlank { "karthik@domain.dev" }
                                    leetCodeUrl = draftLc.trim()
                                    prefs.edit()
                                        .putString("profile_name", profileName)
                                        .putString("profile_handle", profileHandle)
                                        .putString("leetcode_url", leetCodeUrl)
                                        .apply()
                                    showEditProfile = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Duo3DButton(
            text = "System Preferences",
            buttonColor = AccountTextWhite,
            shadowColor = Color(0xFFCCCCCC),
            textColor = AccountBlack,
            onClick = {
                showSettings = true
                onOpenSettings()
            }
        )
    }
}

@Composable
fun GitHubContributionCalendar() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("leetlingo_prefs", android.content.Context.MODE_PRIVATE) }
    val endDate = remember { LocalDate.now() }
    val startDate = remember { endDate.minusMonths(4) }
    val startMonth = remember { YearMonth.from(startDate) }
    val endMonth = remember { YearMonth.from(endDate) }
    val firstDayOfWeek = remember { firstDayOfWeekFromLocale() }

    val state = rememberHeatMapCalendarState(
        startMonth = startMonth,
        endMonth = endMonth,
        firstVisibleMonth = endMonth,
        firstDayOfWeek = firstDayOfWeek
    )

    val greenPalette = listOf(
        Color(0xFF161B22), // 0: empty
        Color(0xFF0E4429), // 1: low
        Color(0xFF006D32), // 2: medium
        Color(0xFF26A641), // 3: high
        AscendGreen        // 4: peak (#58CC02)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AccountCardBlack)
            .border(1.dp, AccountBorderGray, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column {
            HeatMapCalendar(
                state = state,
                dayContent = { day, _ ->
                    val count = prefs.getInt("activity_${day.date.toEpochDay()}", 0)
                    val level = count.coerceIn(0, 4)
                    val color = if (day.date.isAfter(endDate)) Color.Transparent else greenPalette[level]
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .padding(1.5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                },
                monthHeader = { month ->
                    Text(
                        text = month.yearMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        color = AccountTextMuted,
                        style = HelveticaSmall,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Less", color = AccountTextMuted, style = HelveticaSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    greenPalette.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(color)
                        )
                    }
                }
                Text("More", color = AccountTextMuted, style = HelveticaSmall)
            }
        }
    }
}

data class FriendProfile(
    val name: String,
    val initials: String,
    val solvedCount: Int,
    val solvedLastWeek: Int,
    val avatarColor: Color
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FriendsHorizontalStrip(onInviteClick: () -> Unit) {
    val friends = remember {
        listOf(
            FriendProfile("Aarav", "AA", 142, 24, AscendGreen),
            FriendProfile("Riya", "RI", 98, 19, ReelBlue),
            FriendProfile("Kabir", "KA", 64, 12, VaultYellowDark),
            FriendProfile("Meera", "ME", 31, 7, ReflectRed)
        ).sortedByDescending { it.solvedCount }
    }
    var selectedFriend by remember { mutableStateOf<FriendProfile?>(null) }
    var actionToast by remember { mutableStateOf<String?>(null) }

    Column {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(friends) { friend ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { selectedFriend = friend }
                        )
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(friend.avatarColor.copy(alpha = 0.22f))
                            .border(2.dp, friend.avatarColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(friend.initials, color = friend.avatarColor, style = HelveticaSubtitle)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(friend.name, color = AccountTextWhite, style = HelveticaSmall)
                    Text("${friend.solvedLastWeek}/wk", color = AscendGreen, style = HelveticaSmall)
                }
            }

            // Rightmost "+ Invite" button
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onInviteClick() }
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(AccountCardBlack)
                            .border(1.5.dp, AccountBorderGray, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Invite",
                            tint = AccountTextWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Invite", color = AccountTextMuted, style = HelveticaSmall)
                }
            }
        }

        actionToast?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(msg, color = AscendGreen, style = HelveticaSmall)
        }
    }

    selectedFriend?.let { friend ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { selectedFriend = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AccountCardBlack)
                    .border(1.5.dp, AccountBorderGray, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(friend.name, color = AccountTextWhite, style = HelveticaTitle)
                    Duo3DButton(
                        text = "Nudge",
                        buttonColor = VaultYellow,
                        shadowColor = VaultYellowDark,
                        textColor = AccountBlack,
                        onClick = {
                            actionToast = "Nudged ${friend.name} via notification!"
                            selectedFriend = null
                        }
                    )
                    Duo3DButton(
                        text = "Great",
                        buttonColor = AscendGreen,
                        shadowColor = AscendGreenDark,
                        onClick = {
                            actionToast = "Sent 'Great!' notification to ${friend.name}!"
                            selectedFriend = null
                        }
                    )
                }
            }
        }
    }
}

data class ContactInviteItem(
    val contactName: String,
    val phoneNumber: String,
    val username: String? = null,
    val solvedLastWeek: Int = 0
)

@Composable
fun InviteFriendsScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var contacts by remember { mutableStateOf<List<ContactInviteItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var sentActions by remember { mutableStateOf<Set<String>>(emptySet()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val loaded = mutableListOf<ContactInviteItem>()
                val seenNames = mutableSetOf<String>()
                try {
                    val cursor = context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
                    )
                    cursor?.use {
                        val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        while (it.moveToNext()) {
                            val name = it.getString(nameIdx)?.trim() ?: continue
                            val num = it.getString(numIdx)?.trim() ?: ""
                            if (name.isNotBlank() && seenNames.add(name)) {
                                loaded.add(ContactInviteItem(contactName = name, phoneNumber = num))
                            }
                        }
                    }
                } catch (_: Exception) { }
                contacts = loaded
            }
        }
    }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.contactName.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccountBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AccountTextWhite,
                    modifier = Modifier.size(26.dp).clickable { onBack() }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Invite Friends", color = AccountTextWhite, style = HelveticaTitle)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!hasPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AccountCardBlack)
                        .border(1.dp, AccountBorderGray, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Contacts Access Needed", color = AccountTextWhite, style = HelveticaSubtitle)
                        Text(
                            "Allow LeetLingo to read your contacts so you can invite friends or send friend requests.",
                            color = AccountTextMuted,
                            style = HelveticaBody
                        )
                        Duo3DButton(
                            text = "Allow Contacts",
                            buttonColor = AscendGreen,
                            shadowColor = AscendGreenDark,
                            onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                        )
                    }
                }
            } else {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search contacts...", color = AccountTextMuted, style = HelveticaSmall) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = AccountTextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AccountTextWhite,
                        unfocusedTextColor = AccountTextWhite,
                        focusedBorderColor = AscendGreen,
                        unfocusedBorderColor = AccountBorderGray,
                        focusedContainerColor = AccountCardBlack,
                        unfocusedContainerColor = AccountCardBlack
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredContacts, key = { it.contactName + it.phoneNumber }) { contact ->
                        val isDone = contact.contactName in sentActions
                        val hasAccount = contact.username != null
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AccountCardBlack)
                                .border(1.dp, AccountBorderGray, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.contactName, color = AccountTextWhite, style = HelveticaSubtitle)
                                    if (hasAccount) {
                                        Text(
                                            "${contact.username}  •  ${contact.solvedLastWeek} solved last week",
                                            color = AscendGreen,
                                            style = HelveticaSmall
                                        )
                                    } else {
                                        Text(
                                            contact.phoneNumber.ifBlank { "Not on LeetLingo yet" },
                                            color = AccountTextMuted,
                                            style = HelveticaSmall
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isDone -> Color(0xFF1E1E1E)
                                                hasAccount -> AscendGreen
                                                else -> ReelBlue
                                            }
                                        )
                                        .clickable {
                                            sentActions = sentActions + contact.contactName
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isDone && hasAccount -> "Requested"
                                            isDone -> "Invited"
                                            hasAccount -> "Friend Request"
                                            else -> "Invite"
                                        },
                                        color = if (isDone) AccountTextMuted else AccountBlack,
                                        style = HelveticaSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Duo3DButton(
            text = "Done",
            buttonColor = AccountTextWhite,
            shadowColor = Color(0xFFCCCCCC),
            textColor = AccountBlack,
            onClick = onBack
        )
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    var themeMode by remember { mutableStateOf("System") }
    var dailyReminder by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccountBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AccountTextWhite,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onBack() }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("System Preferences", color = AccountTextWhite, style = HelveticaTitle)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Theme Preference
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AccountCardBlack)
                    .border(1.dp, AccountBorderGray, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Appearance", color = AccountTextWhite, style = HelveticaSubtitle)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("System", "Dark", "Light").forEach { mode ->
                            val isSelected = themeMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) AscendGreen else Color(0xFF1E1E1E))
                                    .clickable { themeMode = mode }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = mode,
                                    color = if (isSelected) AccountBlack else AccountTextMuted,
                                    style = HelveticaSmall
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Toggles Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AccountCardBlack)
                    .border(1.dp, AccountBorderGray, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Daily Streak Reminder", color = AccountTextWhite, style = HelveticaBody)
                            Text("Nudge before midnight", color = AccountTextMuted, style = HelveticaSmall)
                        }
                        Switch(
                            checked = dailyReminder,
                            onCheckedChange = { dailyReminder = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AccountBlack,
                                checkedTrackColor = AscendGreen
                            )
                        )
                    }

                    HorizontalDivider(color = AccountBorderGray)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tactile Haptics", color = AccountTextWhite, style = HelveticaBody)
                            Text("3D button & swipe feedback", color = AccountTextMuted, style = HelveticaSmall)
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = { hapticsEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AccountBlack,
                                checkedTrackColor = AscendGreen
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subscription Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AccountCardBlack)
                    .border(1.dp, AccountBorderGray, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ad-Free Plan", color = AccountTextWhite, style = HelveticaBody)
                        Text("Remove interstitials", color = AccountTextMuted, style = HelveticaSmall)
                    }
                    Text("₹100 / mo", color = AscendGreen, style = HelveticaSubtitle)
                }
            }
        }

        Duo3DButton(
            text = "Done",
            buttonColor = AccountTextWhite,
            shadowColor = Color(0xFFCCCCCC),
            textColor = AccountBlack,
            onClick = onBack
        )
    }
}
