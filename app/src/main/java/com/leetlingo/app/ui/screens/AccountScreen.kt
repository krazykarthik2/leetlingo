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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoTactileSurface
import com.leetlingo.app.ui.components.duoPushTransition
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
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    var showSettings by remember { mutableStateOf(false) }
    var showInviteScreen by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings || showInviteScreen) {
        DuoFeedback.playTap(context, view)
        showSettings = false
        showInviteScreen = false
    }

    val subscreen = when {
        showSettings -> 1
        showInviteScreen -> 2
        else -> 0
    }

    AnimatedContent(
        targetState = subscreen,
        transitionSpec = {
            duoPushTransition(forward = targetState > initialState)
        },
        label = "accountSubscreenTransition"
    ) { screen ->
        when (screen) {
            1 -> SettingsScreen(onBack = { showSettings = false })
            2 -> InviteFriendsScreen(onBack = { showInviteScreen = false })
            else -> Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccountBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        val cardBg = if (theme.isZen) AccountBlack else AccountCardBlack
        val cardBorder = if (theme.isZen) AccountTextWhite else AccountBorderGray
        val mutedTextCol = if (theme.isZen) AccountTextWhite else AccountTextMuted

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
                        .background(if (theme.isZen) AccountBlack else Color(0xFF1E1E1E))
                        .border(1.5.dp, cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Shinobi ID", color = mutedTextCol, style = HelveticaSmall)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Editable Profile Card (Aesthetic Pitch Black, No Mascot)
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
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(20.dp))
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
                            DuoTactileSurface(
                                accessibilityLabel = "Change profile photo",
                                onClick = {
                                    DuoFeedback.playTap(context, view)
                                    pickImageLauncher.launch("image/*")
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(if (theme.isZen) AccountBlack else theme.reelAccent.copy(alpha = 0.2f))
                                        .border(2.dp, theme.reelAccent, CircleShape),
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
                                        Text(initials, color = theme.reelAccent, style = HelveticaTitle)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(profileName, color = AccountTextWhite, style = HelveticaTitle)
                                Text(profileHandle, color = mutedTextCol, style = HelveticaBody)
                                if (leetCodeUrl.isNotBlank()) {
                                    Text(leetCodeUrl, color = theme.reelAccent, style = HelveticaSmall)
                                }
                            }
                        }
                        DuoTactileSurface(
                            accessibilityLabel = "Edit Profile",
                            onClick = {
                                DuoFeedback.playTap(context, view)
                                showEditProfile = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Profile",
                                tint = mutedTextCol,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val streakColor = if (theme.isZen) AccountTextWhite else if (streakActiveToday) VaultYellow else ReflectRed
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
                                tint = theme.ascendAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$conqueredCount Conquered", color = theme.ascendAccent, style = HelveticaSubtitle)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // GitHub-Style Contribution Calendar
            Text("Activity Calendar", color = mutedTextCol, style = HelveticaSmall)
            Spacer(modifier = Modifier.height(8.dp))
            GitHubContributionCalendar()

            Spacer(modifier = Modifier.height(14.dp))

            // Friends Strip (sorted by most questions solved, leftmost = highest)
            Text("Friends", color = mutedTextCol, style = HelveticaSmall)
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
                            .background(cardBg)
                            .border(1.5.dp, cardBorder, RoundedCornerShape(20.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Edit Profile", color = AccountTextWhite, style = HelveticaTitle)
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = { Text("Name", style = HelveticaSmall) },
                                singleLine = true,
                                colors = duoOutlinedTextFieldColors(theme.ascendAccent, isOledSurface = true),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftHandle,
                                onValueChange = { draftHandle = it },
                                label = { Text("Email / Handle", style = HelveticaSmall) },
                                singleLine = true,
                                colors = duoOutlinedTextFieldColors(theme.ascendAccent, isOledSurface = true),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftLc,
                                onValueChange = { draftLc = it },
                                label = { Text("LeetCode URL", style = HelveticaSmall) },
                                singleLine = true,
                                colors = duoOutlinedTextFieldColors(theme.ascendAccent, isOledSurface = true),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Duo3DButton(
                                text = "Save Profile",
                                buttonColor = theme.ascendAccent,
                                shadowColor = theme.ascendAccentDark,
                                textColor = theme.onAccentText,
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
    }
}

@Composable
fun GitHubContributionCalendar() {
    val theme = getAppThemeColors()
    val context = LocalContext.current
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

    val palette = if (theme.isZen) {
        listOf(
            Color(0xFF000000),
            Color(0xFFFFFFFF).copy(alpha = 0.25f),
            Color(0xFFFFFFFF).copy(alpha = 0.50f),
            Color(0xFFFFFFFF).copy(alpha = 0.78f),
            Color(0xFFFFFFFF)
        )
    } else {
        listOf(
            Color(0xFF161B22),
            Color(0xFF0E4429),
            Color(0xFF006D32),
            Color(0xFF26A641),
            AscendGreen
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (theme.isZen) AccountBlack else AccountCardBlack)
            .border(1.5.dp, if (theme.isZen) AccountTextWhite else AccountBorderGray, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column {
            HeatMapCalendar(
                state = state,
                dayContent = { day, _ ->
                    val count = prefs.getInt("activity_${day.date.toEpochDay()}", 0)
                    val level = count.coerceIn(0, 4)
                    val color = if (day.date.isAfter(endDate)) Color.Transparent else palette[level]
                    val zenBorder = if (theme.isZen && !day.date.isAfter(endDate)) {
                        Modifier.border(0.75.dp, Color.White, RoundedCornerShape(3.dp))
                    } else Modifier
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .padding(1.5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                            .then(zenBorder)
                    )
                },
                monthHeader = { month ->
                    Text(
                        text = month.yearMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        color = if (theme.isZen) AccountTextWhite else AccountTextMuted,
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
                Text("Less", color = if (theme.isZen) AccountTextWhite else AccountTextMuted, style = HelveticaSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    palette.forEach { color ->
                        val zenBorder = if (theme.isZen) {
                            Modifier.border(0.75.dp, Color.White, RoundedCornerShape(2.dp))
                        } else Modifier
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(color)
                                .then(zenBorder)
                        )
                    }
                }
                Text("More", color = if (theme.isZen) AccountTextWhite else AccountTextMuted, style = HelveticaSmall)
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
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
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
                val ringCol = if (theme.isZen) AccountTextWhite else friend.avatarColor
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { DuoFeedback.playTap(context, view) },
                            onLongClick = {
                                DuoFeedback.playOptionSelect(context, view)
                                selectedFriend = friend
                            }
                        )
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (theme.isZen) AccountBlack else ringCol.copy(alpha = 0.22f))
                            .border(2.dp, ringCol, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(friend.initials, color = ringCol, style = HelveticaSubtitle)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(friend.name, color = AccountTextWhite, style = HelveticaSmall)
                    Text("${friend.solvedLastWeek}/wk", color = theme.ascendAccent, style = HelveticaSmall)
                }
            }

            // Rightmost "+ Invite" button
            item {
                DuoTactileSurface(
                    accessibilityLabel = "Invite Friends",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        onInviteClick()
                    }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (theme.isZen) AccountBlack else AccountCardBlack)
                                .border(1.5.dp, if (theme.isZen) AccountTextWhite else AccountBorderGray, CircleShape),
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
                        Text("Invite", color = if (theme.isZen) AccountTextWhite else AccountTextMuted, style = HelveticaSmall)
                    }
                }
            }
        }

        actionToast?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(msg, color = theme.ascendAccent, style = HelveticaSmall)
        }
    }

    selectedFriend?.let { friend ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { selectedFriend = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (theme.isZen) AccountBlack else AccountCardBlack)
                    .border(1.5.dp, if (theme.isZen) AccountTextWhite else AccountBorderGray, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(friend.name, color = AccountTextWhite, style = HelveticaTitle)
                    Duo3DButton(
                        text = "Nudge",
                        buttonColor = theme.vaultAccent,
                        shadowColor = theme.vaultAccentDark,
                        textColor = if (theme.isZen) AccountBlack else AccountBlack,
                        onClick = {
                            actionToast = "Nudged ${friend.name} via notification!"
                            selectedFriend = null
                        }
                    )
                    Duo3DButton(
                        text = "Great",
                        buttonColor = theme.ascendAccent,
                        shadowColor = theme.ascendAccentDark,
                        textColor = theme.onAccentText,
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
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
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

    val cardBg = if (theme.isZen) AccountBlack else AccountCardBlack
    val cardBorder = if (theme.isZen) AccountTextWhite else AccountBorderGray
    val mutedCol = if (theme.isZen) AccountTextWhite else AccountTextMuted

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
                DuoTactileSurface(
                    accessibilityLabel = "Back",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        onBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AccountTextWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("Invite Friends", color = AccountTextWhite, style = HelveticaTitle)
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!hasPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cardBg)
                        .border(1.5.dp, cardBorder, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Contacts Access Needed", color = AccountTextWhite, style = HelveticaSubtitle)
                        Text(
                            "Allow LeetLingo to read your contacts so you can invite friends or send friend requests.",
                            color = mutedCol,
                            style = HelveticaBody
                        )
                        Duo3DButton(
                            text = "Allow Contacts",
                            buttonColor = theme.ascendAccent,
                            shadowColor = theme.ascendAccentDark,
                            textColor = theme.onAccentText,
                            onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                        )
                    }
                }
            } else {
                // High-Contrast Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search contacts...", color = mutedCol, style = HelveticaSmall) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    colors = duoOutlinedTextFieldColors(theme.ascendAccent, isOledSurface = true)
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
                                .background(cardBg)
                                .border(1.5.dp, cardBorder, RoundedCornerShape(16.dp))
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
                                            color = theme.ascendAccent,
                                            style = HelveticaSmall
                                        )
                                    } else {
                                        Text(
                                            contact.phoneNumber.ifBlank { "Not on LeetLingo yet" },
                                            color = mutedCol,
                                            style = HelveticaSmall
                                        )
                                    }
                                }

                                DuoTactileSurface(
                                    accessibilityLabel = "Invite ${contact.contactName}",
                                    onClick = {
                                        DuoFeedback.playToggle(context, !isDone, view)
                                        sentActions = sentActions + contact.contactName
                                    }
                                ) {
                                    val pillBg = when {
                                        isDone && theme.isZen -> theme.disabledBg
                                        isDone -> Color(0xFF23252C)
                                        hasAccount -> theme.ascendAccent
                                        else -> theme.reelAccent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(pillBg)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                isDone && hasAccount -> "Requested"
                                                isDone -> "Invited"
                                                hasAccount -> "Friend Request"
                                                else -> "Invite"
                                            },
                                            color = if (isDone) theme.disabledText else AccountBlack,
                                            style = HelveticaSmall
                                        )
                                    }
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
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(Unit) {
        DuoFeedback.ensureLoaded(context)
        ThemePreferences.ensureLoaded(context)
    }

    val themeMode = ThemePreferences.currentMode
    var dailyReminder by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(DuoFeedback.hapticsEnabled) }
    var soundEnabled by remember { mutableStateOf(DuoFeedback.soundEnabled) }

    val cardBg = if (theme.isZen) AccountBlack else AccountCardBlack
    val cardBorder = if (theme.isZen) AccountTextWhite else AccountBorderGray
    val mutedCol = if (theme.isZen) AccountTextWhite else AccountTextMuted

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
                DuoTactileSurface(
                    accessibilityLabel = "Back",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        onBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AccountTextWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("System Preferences", color = AccountTextWhite, style = HelveticaTitle)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Theme Mode: Normal vs Zen (Pure Monochrome Black & White)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Theme", color = AccountTextWhite, style = HelveticaSubtitle)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        if (themeMode == AppThemeMode.ZEN) {
                            "Pure monochrome black & white (gray for disabled only)"
                        } else {
                            "Vibrant mode accents on pitch-dark OLED canvas"
                        },
                        color = mutedCol,
                        style = HelveticaSmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            AppThemeMode.NORMAL to "Normal",
                            AppThemeMode.ZEN to "Zen"
                        ).forEach { (mode, label) ->
                            val isSelected = themeMode == mode
                            val targetBg = when {
                                isSelected && theme.isZen -> AccountTextWhite
                                isSelected -> AscendGreen
                                theme.isZen -> AccountBlack
                                else -> Color(0xFF1E1E1E)
                            }
                            val bgCol by animateColorAsState(targetBg, tween(160), label = "themeModeBg")
                            val pillBorder = if (theme.isZen) AccountTextWhite else if (isSelected) AscendGreen else AccountBorderGray
                            val pillText = if (isSelected) AccountBlack else if (theme.isZen) AccountTextWhite else AccountTextMuted
                            DuoTactileSurface(
                                accessibilityLabel = "$label theme",
                                onClick = {
                                    ThemePreferences.setThemeMode(context, mode)
                                    DuoFeedback.playToggle(context, mode == AppThemeMode.ZEN, view)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgCol)
                                        .border(1.5.dp, pillBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = pillText,
                                        style = HelveticaSubtitle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Toggles Card
            val switchColors = SwitchDefaults.colors(
                checkedThumbColor = AccountBlack,
                checkedTrackColor = if (theme.isZen) AccountTextWhite else AscendGreen,
                uncheckedThumbColor = if (theme.isZen) AccountTextWhite else Color(0xFFCBD5E1),
                uncheckedTrackColor = if (theme.isZen) AccountBlack else Color(0xFF1E2534),
                uncheckedBorderColor = if (theme.isZen) AccountTextWhite else Color(0xFF475569)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(18.dp))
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
                            Text("Nudge before midnight", color = mutedCol, style = HelveticaSmall)
                        }
                        Switch(
                            checked = dailyReminder,
                            onCheckedChange = {
                                dailyReminder = it
                                DuoFeedback.playToggle(context, it, view)
                            },
                            colors = switchColors
                        )
                    }

                    HorizontalDivider(color = cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Joyful Sound SFX", color = AccountTextWhite, style = HelveticaBody)
                            Text("Marimba chimes & win fanfares", color = mutedCol, style = HelveticaSmall)
                        }
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = {
                                soundEnabled = it
                                DuoFeedback.setSoundEnabled(context, it)
                                DuoFeedback.playToggle(context, it, view)
                            },
                            colors = switchColors
                        )
                    }

                    HorizontalDivider(color = cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tactile Haptics", color = AccountTextWhite, style = HelveticaBody)
                            Text("Crisp waveforms & celebration bursts", color = mutedCol, style = HelveticaSmall)
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = {
                                hapticsEnabled = it
                                DuoFeedback.setHapticsEnabled(context, it)
                                DuoFeedback.playToggle(context, it, view)
                            },
                            colors = switchColors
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
                    .background(cardBg)
                    .border(1.5.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ad-Free Plan", color = AccountTextWhite, style = HelveticaBody)
                        Text("Remove interstitials", color = mutedCol, style = HelveticaSmall)
                    }
                    Text("₹100 / mo", color = theme.ascendAccent, style = HelveticaSubtitle)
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
