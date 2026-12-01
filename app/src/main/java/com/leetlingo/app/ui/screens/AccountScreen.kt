package com.leetlingo.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false }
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

            DuoNinjaMascot(
                mood = "FOCUS",
                dialogText = "Shadow Warrior. Protect your daily streak to dominate algorithmic interviews."
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Profile Card (Aesthetic Pitch Black)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AccountCardBlack)
                    .border(1.dp, AccountBorderGray, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Karthik", color = AccountTextWhite, style = HelveticaTitle)
                    Text("karthik@domain.dev", color = AccountTextMuted, style = HelveticaBody)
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
