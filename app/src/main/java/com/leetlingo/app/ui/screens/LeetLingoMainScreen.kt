package com.leetlingo.app.ui.screens

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.data.model.MemoryState
import com.leetlingo.app.data.model.VaultItem
import com.leetlingo.app.data.repository.ContentRepository
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.theme.*

enum class AppTab(val title: String, val icon: ImageVector, val activeColor: Color) {
    REEL("Reel", Icons.Filled.PlayCircle, ReelBlue),
    REFLECT("Reflect", Icons.Filled.Radar, ReflectRed),
    ASCEND("Ascend", Icons.Filled.TrendingUp, AscendGreen),
    VAULT("Vault", Icons.Filled.FolderSpecial, VaultYellow),
    ACCOUNT("Account", Icons.Filled.Person, AccountColor)
}

@Composable
fun LeetLingoMainScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val repository = remember { ContentRepository(context) }
    val theme = getAppThemeColors()

    LaunchedEffect(Unit) {
        DuoFeedback.ensureLoaded(context)
        ThemePreferences.ensureLoaded(context)
    }

    val reels = remember { repository.loadReels() }
    val concepts = remember { repository.loadConcepts() }
    val weaknessProfile = remember { repository.loadWeaknessProfile() }

    var currentTab by remember { mutableStateOf(AppTab.REEL) }
    BackHandler(enabled = currentTab != AppTab.REEL) {
        currentTab = AppTab.REEL
    }
    var reelRefreshTrigger by remember { mutableIntStateOf(0) }
    var superHardMode by remember { mutableStateOf(false) }
    val vaultItems = remember { mutableStateListOf<VaultItem>() }

    val prefs = remember { context.getSharedPreferences("leetlingo_prefs", android.content.Context.MODE_PRIVATE) }
    val todayEpoch = remember { java.time.LocalDate.now().toEpochDay() }
    val lastActiveEpoch = remember { prefs.getLong("last_active_epoch_day", -1L) }
    val solvedReelIds = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("solved_reel_ids", emptySet()) ?: emptySet())
        }
    }
    val syncedLeetCodeSlugs = remember { mutableStateListOf<String>() }

    // Silent background sync with LeetCode account (never asks user which questions they did)
    LaunchedEffect(Unit) {
        val lcUrl = prefs.getString("leetcode_url", "") ?: ""
        val username = lcUrl.trimEnd('/').substringAfterLast('/').trim()
        if (username.isNotBlank()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val conn = java.net.URL("https://leetcode.com/graphql").openConnection() as java.net.HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.doOutput = true
                    val query = """{"query":"query { recentAcSubmissionList(username: \"$username\", limit: 50) { titleSlug } }"}"""
                    conn.outputStream.use { it.write(query.toByteArray()) }
                    val body = conn.inputStream.bufferedReader().readText()
                    val regex = """"titleSlug":"([^"]+)"""".toRegex()
                    val slugs = regex.findAll(body).map { it.groupValues[1] }.toList()
                    if (slugs.isNotEmpty()) {
                        syncedLeetCodeSlugs.addAll(slugs)
                    }
                } catch (_: Exception) { }
            }
        }
    }

    val unsolvedReels = remember(reels, solvedReelIds.size, syncedLeetCodeSlugs.size, superHardMode) {
        reels.filter { problem ->
            problem.id !in solvedReelIds &&
                problem.leetCodeSlug !in syncedLeetCodeSlugs &&
                (!superHardMode || problem.difficulty.equals("Hard", ignoreCase = true) || problem.difficulty.equals("Medium", ignoreCase = true))
        }
    }

    var streakCount by remember {
        val saved = prefs.getInt("streak_count", 0)
        val validStreak = if (lastActiveEpoch == todayEpoch || lastActiveEpoch == todayEpoch - 1) saved else 0
        mutableIntStateOf(validStreak)
    }
    var streakActiveToday by remember { mutableStateOf(lastActiveEpoch == todayEpoch) }

    val completeDailyAction = {
        val prevCount = prefs.getInt("activity_$todayEpoch", 0)
        prefs.edit().putInt("activity_$todayEpoch", prevCount + 1).apply()
        if (!streakActiveToday) {
            streakActiveToday = true
            streakCount += 1
            DuoFeedback.playStreakSparkle(context, view)
            prefs.edit()
                .putInt("streak_count", streakCount)
                .putLong("last_active_epoch_day", todayEpoch)
                .putBoolean("streak_active_today", true)
                .apply()
        }
    }

    Scaffold(
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(theme.bottomBarBackground)
                    .border(1.dp, theme.border.copy(alpha = 0.5f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.values().forEach { tab ->
                    val isSelected = currentTab == tab
                    val activeTabColor = when {
                        theme.isZen -> Color.White
                        tab == AppTab.REEL -> theme.reelAccent
                        tab == AppTab.REFLECT -> theme.reflectAccent
                        tab == AppTab.ASCEND -> theme.ascendAccent
                        tab == AppTab.VAULT -> theme.vaultAccent
                        else -> theme.accountAccent
                    }
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                        label = "tabScale_${tab.name}"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(tab) {
                                detectTapGestures(
                                    onTap = {
                                        DuoFeedback.playTabSwitch(context, view)
                                        currentTab = tab
                                    },
                                    onDoubleTap = {
                                        if (tab == AppTab.REEL) {
                                            DuoFeedback.playStreakSparkle(context, view)
                                            currentTab = AppTab.REEL
                                            reelRefreshTrigger++
                                        }
                                    }
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = if (isSelected) activeTabColor else if (theme.isZen) Color.White.copy(alpha = 0.68f) else theme.textMuted,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.title,
                            color = if (isSelected) activeTabColor else if (theme.isZen) Color.White.copy(alpha = 0.68f) else theme.textMuted,
                            style = HelveticaSmall
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            // Keep tab switches light & direct (no directional slide across top-level tabs)
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(tween(110, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(90, easing = FastOutSlowInEasing))
                },
                label = "mainTabTransition"
            ) { activeTab ->
            when (activeTab) {
                AppTab.REEL -> ReelFeedScreen(
                    problems = unsolvedReels,
                    streakCount = streakCount,
                    streakActiveToday = streakActiveToday,
                    refreshTrigger = reelRefreshTrigger,
                    onRefreshReels = { reelRefreshTrigger++ },
                    onSaveToVault = { problem, pseudo ->
                        if (problem.id !in solvedReelIds) {
                            solvedReelIds.add(problem.id)
                            prefs.edit().putStringSet("solved_reel_ids", solvedReelIds.toSet()).apply()
                        }
                        completeDailyAction()
                        vaultItems.add(
                            VaultItem(
                                problem = problem,
                                userPseudoCode = pseudo,
                                wonTimestampMillis = System.currentTimeMillis(),
                                memoryState = MemoryState.FRESH
                            )
                        )
                        val syncUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
                            ?: prefs.getString("user_email", null)
                            ?: prefs.getString("profile_name", "karthik")
                            ?: "karthik"
                        CoroutineScope(Dispatchers.IO).launch {
                            com.leetlingo.app.network.BackendSyncClient.submitVaultSolve(
                                userId = syncUser,
                                problemSlug = problem.leetCodeSlug,
                                problemTitle = problem.title,
                                difficulty = problem.difficulty,
                                pattern = problem.topic
                            )
                        }
                    },
                    onTooHardBail = { problem ->
                        val syncUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
                            ?: prefs.getString("user_email", null)
                            ?: prefs.getString("profile_name", "karthik")
                            ?: "karthik"
                        CoroutineScope(Dispatchers.IO).launch {
                            com.leetlingo.app.network.BackendSyncClient.recordBail(
                                userId = syncUser,
                                problemSlug = problem.leetCodeSlug,
                                problemTitle = problem.title,
                                topic = problem.topic
                            )
                        }
                    }
                )

                AppTab.REFLECT -> ReflectScreen(
                    profile = weaknessProfile,
                    onAttackBleed = { completeDailyAction() }
                )

                AppTab.ASCEND -> AscendScreen(
                    concepts = concepts,
                    superHardMode = superHardMode,
                    onToggleSuperHard = { superHardMode = !superHardMode },
                    onAbsorbConcept = {
                        completeDailyAction()
                        currentTab = AppTab.REEL
                    }
                )

                AppTab.VAULT -> VaultScreen(
                    vaultItems = vaultItems,
                    onOpenOnLaptop = { item ->
                        val syncUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
                            ?: prefs.getString("user_email", null)
                            ?: prefs.getString("profile_name", "karthik")
                            ?: "karthik"
                        CoroutineScope(Dispatchers.IO).launch {
                            com.leetlingo.app.network.BackendSyncClient.openOnLaptop(
                                userId = syncUser,
                                leetCodeSlug = item.problem.leetCodeSlug,
                                problemTitle = item.problem.title
                            )
                        }
                    },
                    onReattemptL2 = { currentTab = AppTab.REEL }
                )

                AppTab.ACCOUNT -> AccountScreen(
                    streakCount = streakCount,
                    streakActiveToday = streakActiveToday,
                    conqueredCount = vaultItems.size,
                    onOpenSettings = {}
                )
            }
            }
        }
    }
}
