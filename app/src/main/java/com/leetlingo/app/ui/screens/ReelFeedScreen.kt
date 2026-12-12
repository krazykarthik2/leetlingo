package com.leetlingo.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.leetlingo.app.data.model.ReelProblem
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoCelebrationStage
import com.leetlingo.app.ui.components.DuoNinjaMascot
import com.leetlingo.app.ui.components.DuoOptionCard
import com.leetlingo.app.ui.components.DuoTactileSurface
import com.leetlingo.app.ui.components.InteractiveVisualBlockStage
import com.leetlingo.app.ui.components.MicroReelCard
import com.leetlingo.app.ui.components.duoPushTransition
import com.leetlingo.app.ui.theme.*
import java.util.Locale

enum class SolveLevel {
    REEL_CARD,
    L1_APPROACH,
    L2_PSEUDO,
    L2_VISUAL_EXPLAIN,
    L2_WIN_PYTHON
}

// Model to represent items in the endless vertical feed (Problem Reel, Micro-Reel, or Interstitial Ad)
sealed class FeedItem {
    data class Problem(val problem: ReelProblem) : FeedItem()
    data class MicroReel(
        val id: String,
        val title: String,
        val codeLines: List<String>,
        val bugLineIndex: Int,
        val explanation: String
    ) : FeedItem()
    data class InterstitialAd(val id: String, val sponsorTitle: String, val tagline: String) : FeedItem()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelFeedScreen(
    problems: List<ReelProblem>,
    streakCount: Int = 7,
    streakActiveToday: Boolean = false,
    refreshTrigger: Int = 0,
    onRefreshReels: () -> Unit = {},
    onSaveToVault: (ReelProblem, String) -> Unit,
    onTooHardBail: (ReelProblem) -> Unit
) {
    val theme = getAppThemeColors()

    if (problems.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(theme.background),
            contentAlignment = Alignment.Center
        ) {
            Text("Ingesting Katas...", color = theme.textMuted, style = HelveticaSubtitle)
        }
        return
    }

    // Interleave ads and 5-second micro-reels between problems
    var isSubscribedNoAds by remember { mutableStateOf(false) }
    var showPaywallDialog by remember { mutableStateOf(false) }
    var commuteModeEnabled by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val view = LocalView.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
            }
        }
        tts = engine
        onDispose { engine.shutdown() }
    }

    val feedItems = remember(problems, isSubscribedNoAds) {
        val list = mutableListOf<FeedItem>()
        problems.forEachIndexed { index, problem ->
            list.add(FeedItem.Problem(problem))
            if ((index + 1) % 2 == 0) {
                list.add(
                    FeedItem.MicroReel(
                        id = "micro_${index + 1}",
                        title = "Binary Search Mid Overflow",
                        codeLines = listOf(
                            "while left <= right:",
                            "    mid = (left + right) / 2",
                            "    if nums[mid] == target: return mid",
                            "    elif nums[mid] < target: left = mid + 1",
                            "    else: right = mid - 1"
                        ),
                        bugLineIndex = 1,
                        explanation = "In typed languages, (left + right) can overflow; use left + (right - left) / 2."
                    )
                )
            }
            if (!isSubscribedNoAds && (index + 1) % 3 == 0) {
                list.add(
                    FeedItem.InterstitialAd(
                        id = "ad_${index + 1}",
                        sponsorTitle = "Level Up System Design",
                        tagline = "Crack distributed systems with interactive flashcards & diagrams."
                    )
                )
            }
        }
        list
    }

    val pagerState = rememberPagerState(pageCount = { feedItems.size })
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            isRefreshing = true
            pagerState.scrollToPage(0)
            delay(350)
            isRefreshing = false
        }
    }
    val prefs = remember { context.getSharedPreferences("leetlingo_prefs", android.content.Context.MODE_PRIVATE) }
    var hasLearnedToScroll by remember { mutableStateOf(prefs.getBoolean("has_learned_scroll", false)) }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage > 0 && !hasLearnedToScroll) {
            hasLearnedToScroll = true
            prefs.edit().putBoolean("has_learned_scroll", true).apply()
        }
    }

    LaunchedEffect(commuteModeEnabled, pagerState.currentPage) {
        if (commuteModeEnabled) {
            val currentItem = feedItems.getOrNull(pagerState.currentPage)
            if (currentItem is FeedItem.Problem) {
                val p = currentItem.problem
                val optionsText = p.options.mapIndexed { i, o -> "Option ${i + 1}: ${o.title}" }.joinToString(". ")
                tts?.speak("${p.title}. ${p.statement}. $optionsText", TextToSpeech.QUEUE_FLUSH, null, p.id)
            }
        } else {
            tts?.stop()
        }
    }
    var activeSolveProblem by remember { mutableStateOf<ReelProblem?>(null) }
    var currentLevel by remember { mutableStateOf(SolveLevel.REEL_CARD) }

    BackHandler(enabled = activeSolveProblem != null) {
        when (currentLevel) {
            SolveLevel.L2_WIN_PYTHON -> {
                val hasVis = activeSolveProblem?.solutionVisual?.steps?.isNotEmpty() == true
                currentLevel = if (hasVis) SolveLevel.L2_VISUAL_EXPLAIN else SolveLevel.L2_PSEUDO
            }
            SolveLevel.L2_VISUAL_EXPLAIN -> currentLevel = SolveLevel.L2_PSEUDO
            SolveLevel.L2_PSEUDO -> currentLevel = SolveLevel.L1_APPROACH
            else -> activeSolveProblem = null
        }
    }
    var userPseudoInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
    ) {
        // =================================================================
        // PINNED INSTAGRAM-STYLE TOP BAR (NEVER MOVES DURING VERTICAL SCROLL)
        // Strictly zero diamonds; only streak fire and Capital Case badge
        // =================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.topBarBackground)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val streakColor = if (streakActiveToday) theme.vaultAccent else theme.reflectAccent
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak",
                    tint = streakColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (streakActiveToday) "$streakCount" else "$streakCount • In Danger",
                    color = streakColor,
                    style = HelveticaSubtitle
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // Audio-Only Commute Mode Toggle
                DuoTactileSurface(
                    accessibilityLabel = if (commuteModeEnabled) "Disable audio commute mode" else "Enable audio commute mode",
                    onClick = {
                        commuteModeEnabled = !commuteModeEnabled
                        DuoFeedback.playToggle(context, commuteModeEnabled, view)
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (commuteModeEnabled) theme.reelAccent.copy(alpha = 0.2f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (commuteModeEnabled) theme.reelAccent else theme.border.copy(alpha = if (theme.isZen) 1f else 0.4f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Headphones,
                                contentDescription = null,
                                tint = if (commuteModeEnabled) theme.reelAccent else theme.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (commuteModeEnabled) "Audio On" else "Audio",
                                color = if (commuteModeEnabled) theme.reelAccent else theme.textMuted,
                                style = HelveticaSmall
                            )
                        }
                    }
                }

                // Pro Ad-Free Pill / Status Indicator
                DuoTactileSurface(
                    accessibilityLabel = if (isSubscribedNoAds) "Pro Shinobi" else "No Ads",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        showPaywallDialog = true
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSubscribedNoAds) theme.ascendAccent.copy(alpha = 0.15f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSubscribedNoAds) theme.ascendAccent else theme.border.copy(alpha = if (theme.isZen) 1f else 0.4f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isSubscribedNoAds) "Pro Shinobi" else "No Ads",
                            color = if (isSubscribedNoAds) theme.ascendAccent else theme.textMuted,
                            style = HelveticaSmall
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = theme.border, thickness = 1.dp)

        // =================================================================
        // FLUID VERTICAL PAGER (INSTAGRAM / TIKTOK REEL MECHANICS)
        // Directional right-to-left push into L1 -> L2 -> Win flow
        // =================================================================
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeSolveProblem,
                contentKey = { it != null },
                transitionSpec = {
                    duoPushTransition(forward = targetState != null)
                },
                label = "reelToSolveTransition"
            ) { solvingProblem ->
                if (solvingProblem == null) {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { onRefreshReels() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        VerticalPager(
                            state = pagerState,
                            beyondViewportPageCount = 2, // Preload next 2 reels
                            modifier = Modifier.fillMaxSize().clipToBounds()
                        ) { page ->
                            when (val item = feedItems[page]) {
                                is FeedItem.Problem -> {
                                    ReelItemFluid(
                                        problem = item.problem,
                                        isCurrentPage = pagerState.currentPage == page,
                                        showScrollNudge = page == 0 && !hasLearnedToScroll,
                                        onSwipeRightTooHard = {
                                            DuoFeedback.playWrong(context, view)
                                            onTooHardBail(item.problem)
                                            // Smoothly scroll to the next reel
                                            if (pagerState.currentPage < feedItems.size - 1) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                                }
                                            }
                                        },
                                        onCrackIt = {
                                            activeSolveProblem = item.problem
                                            currentLevel = SolveLevel.L1_APPROACH
                                        }
                                    )
                                }

                                is FeedItem.MicroReel -> {
                                    MicroReelCard(
                                        title = item.title,
                                        codeLines = item.codeLines,
                                        bugLineIndex = item.bugLineIndex,
                                        explanation = item.explanation,
                                        onResolved = {
                                            if (pagerState.currentPage < feedItems.size - 1) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                                }
                                            }
                                        }
                                    )
                                }

                                is FeedItem.InterstitialAd -> {
                                    InterstitialAdView(
                                        ad = item,
                                        onRequestCloseAd = {
                                            showPaywallDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Interactive Modal Sheet for L1, L2 and Victory
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(theme.background)
                            .padding(16.dp)
                    ) {
                        AnimatedContent(
                            targetState = currentLevel,
                            transitionSpec = {
                                duoPushTransition(forward = targetState.ordinal >= initialState.ordinal)
                            },
                            label = "solveLevelTransition"
                        ) { level ->
                            when (level) {
                                SolveLevel.REEL_CARD -> Unit

                                SolveLevel.L1_APPROACH -> {
                                    L1ApproachViewDuo(
                                        problem = solvingProblem,
                                        onCorrectApproach = {
                                            currentLevel = SolveLevel.L2_PSEUDO
                                        },
                                        onClose = { activeSolveProblem = null }
                                    )
                                }

                                SolveLevel.L2_PSEUDO -> {
                                    L2PseudoViewDuo(
                                        problem = solvingProblem,
                                        pseudoText = userPseudoInput,
                                        feedback = feedbackMessage,
                                        onPseudoChange = { userPseudoInput = it },
                                        onVerify = {
                                            val lower = userPseudoInput.lowercase()
                                            val matches = solvingProblem.pseudoKeywords.count { lower.contains(it) }
                                            if (matches >= 2) {
                                                DuoFeedback.playCorrect(context, view)
                                                val hasVisual = solvingProblem.solutionVisual?.steps?.isNotEmpty() == true
                                                feedbackMessage = if (hasVisual) {
                                                    "Correct logic! Watch how the algorithm runs."
                                                } else {
                                                    "Correct logic! You unlocked the clean code."
                                                }
                                                currentLevel = if (hasVisual) SolveLevel.L2_VISUAL_EXPLAIN else SolveLevel.L2_WIN_PYTHON
                                            } else {
                                                DuoFeedback.playWrong(context, view)
                                                feedbackMessage = "Needs work. Hint: ${solvingProblem.pseudoHint}"
                                            }
                                        },
                                        onClose = { activeSolveProblem = null }
                                    )
                                }

                                SolveLevel.L2_VISUAL_EXPLAIN -> {
                                    val solVis = solvingProblem.solutionVisual
                                    if (solVis == null || solVis.steps.isEmpty()) {
                                        LaunchedEffect(solvingProblem.id) {
                                            currentLevel = SolveLevel.L2_WIN_PYTHON
                                        }
                                    } else {
                                        L2VisualExplainViewDuo(
                                            problem = solvingProblem,
                                            visualSpec = solVis,
                                            onProceedToCode = {
                                                currentLevel = SolveLevel.L2_WIN_PYTHON
                                            },
                                            onClose = { activeSolveProblem = null }
                                        )
                                    }
                                }

                                SolveLevel.L2_WIN_PYTHON -> {
                                    L2WinPythonViewDuo(
                                        problem = solvingProblem,
                                        userPseudoCode = userPseudoInput,
                                        streakCount = if (streakActiveToday) streakCount else streakCount + 1,
                                        onSaveVaultAndContinue = {
                                            onSaveToVault(solvingProblem, userPseudoInput)
                                            userPseudoInput = ""
                                            feedbackMessage = null
                                            activeSolveProblem = null
                                            currentLevel = SolveLevel.REEL_CARD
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

    // =====================================================================
    // PAYWALL MODAL: Rs. 100 / month — No Ads, No Fluff
    // =====================================================================
    if (showPaywallDialog) {
        Dialog(onDismissRequest = { showPaywallDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, theme.border, RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.ascendAccent.copy(alpha = 0.15f))
                                .border(1.dp, theme.ascendAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Pure Focus", color = theme.ascendAccent, style = HelveticaSmall)
                        }
                        DuoTactileSurface(
                            accessibilityLabel = "Close dialog",
                            onClick = {
                                DuoFeedback.playTap(context, view)
                                showPaywallDialog = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = theme.textMuted,
                                modifier = Modifier.size(26.dp).padding(2.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = "Premium Shinobi",
                        tint = theme.vaultAccent,
                        modifier = Modifier.size(54.dp)
                    )

                    Text(
                        text = "Remove All Ads",
                        color = theme.textPrimary,
                        style = HelveticaTitle,
                        fontWeight = FontWeight.Black
                    )

                    Text(
                        text = "Zero fluff. Just pure algorithmic scroll with no interruptions.",
                        color = theme.textSecondary,
                        style = HelveticaBody
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.surfaceHighlight)
                            .border(1.5.dp, theme.border, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Monthly Shinobi", color = theme.textPrimary, style = HelveticaSubtitle)
                                Text("Billed monthly, cancel anytime", color = theme.textMuted, style = HelveticaSmall)
                            }
                            Text(
                                "₹100 / mo",
                                color = theme.ascendAccent,
                                style = HelveticaTitle,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Duo3DButton(
                        text = "Upgrade for ₹100 / mo",
                        buttonColor = theme.ascendAccent,
                        shadowColor = theme.ascendAccentDark,
                        textColor = theme.onAccentText,
                        onClick = {
                            isSubscribedNoAds = true
                            showPaywallDialog = false
                        }
                    )

                    DuoTactileSurface(
                        accessibilityLabel = "Close Ads Forever",
                        onClick = {
                            DuoFeedback.playTap(context, view)
                            isSubscribedNoAds = true
                            showPaywallDialog = false
                        }
                    ) {
                        Text(
                            text = "Close Ads Forever",
                            color = theme.textMuted,
                            style = HelveticaSmall,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interstitial Ad View inside the Reel feed.
 * Clicking close opens the ₹100 / month paywall modal.
 */
@Composable
fun InterstitialAdView(
    ad: FeedItem.InterstitialAd,
    onRequestCloseAd: () -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(theme.cardBackground)
                .border(2.dp, theme.border, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.vaultAccent.copy(alpha = 0.15f))
                            .border(1.dp, theme.vaultAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Sponsored", color = if (theme.isZen) Color.White else VaultYellowDark, style = HelveticaSmall)
                    }

                    // Tapping close on the ad prompts the paywall
                    DuoTactileSurface(
                        accessibilityLabel = "Close Ad",
                        onClick = {
                            DuoFeedback.playTap(context, view)
                            onRequestCloseAd()
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(theme.surfaceHighlight)
                                .border(1.dp, theme.border, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = theme.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close Ad", color = theme.textMuted, style = HelveticaSmall)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.surfaceHighlight)
                        .border(1.dp, theme.border, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = "Sponsor",
                            tint = theme.reelAccent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(ad.sponsorTitle, color = theme.textPrimary, style = HelveticaTitle)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(ad.tagline, color = theme.textSecondary, style = HelveticaBody)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Remove all ads",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        onRequestCloseAd()
                    }
                ) {
                    Text(
                        "Remove all ads for ₹100 / month",
                        color = theme.ascendAccent,
                        style = HelveticaSmall,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Duo3DButton(
                    text = "Learn More",
                    buttonColor = theme.reelAccent,
                    shadowColor = theme.reelAccentDark,
                    textColor = theme.onAccentText,
                    onClick = { /* External sponsor link */ }
                )
            }
        }
    }
}

/**
 * Individual Full-Screen Reel View item inside VerticalPager.
 * When swiping right:
 * - The card itself DOES NOT MOVE (no horizontal translation).
 * - A red overlay covering the problem card fades in from 0 opacity up to full redness
 *   with the text "I DON'T KNOW YET" as the drag progresses towards completion.
 * - On release past the threshold, the bail action triggers.
 */
@Composable
fun ReelItemFluid(
    problem: ReelProblem,
    isCurrentPage: Boolean = true,
    showScrollNudge: Boolean = false,
    onSwipeRightTooHard: () -> Unit,
    onCrackIt: () -> Unit
) {
    val theme = getAppThemeColors()
    var dragAccumulated by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isLiked by remember(problem.id) { mutableStateOf(false) }

    // Threshold in pixels to complete the "I don't know yet" bail
    val swipeThreshold = 300f

    // Timed progressive reveal stages (ONLY starts when this reel is visible on screen)
    var revealStage by remember(problem.id) { mutableIntStateOf(0) }
    var isLingering by remember(problem.id) { mutableStateOf(false) }

    LaunchedEffect(problem.id, isCurrentPage) {
        if (!isCurrentPage) return@LaunchedEffect
        if (revealStage == 0) {
            revealStage = 1 // Kid mascot
            delay(70)
            revealStage = 2 // Statement text
            delay(90)
            revealStage = 3 // Problem title & Input/Output
            delay(90)
            revealStage = 4 // Constraints/hint & "I know" CTA
        }
        if (showScrollNudge) {
            delay(4500)
            isLingering = true // Gentle up/down nudge only before user learns to scroll
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ReelAnimations")
    val waveAngle by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "WavingHand"
    )
    val waveTranslateX by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "WavingHandX"
    )
    val lingerOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isLingering) -14f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LingerBob"
    )

    // Calculate normalized progress (0.0f to 1.0f)
    val targetProgress = (dragAccumulated / swipeThreshold).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 250),
        label = "SwipeRednessProgress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(problem.id) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                    },
                    onDragEnd = {
                        isDragging = false
                        if (dragAccumulated >= swipeThreshold * 0.75f) {
                            onSwipeRightTooHard()
                        }
                        dragAccumulated = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        dragAccumulated = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        // Only swipe RIGHT (positive drag) accumulates
                        val newTotal = dragAccumulated + dragAmount
                        dragAccumulated = newTotal.coerceAtLeast(0f)
                    }
                )
            }
    ) {
        val hasProblemVisual = problem.problemVisual != null && problem.problemVisual.steps.isNotEmpty()
        val shareContext = LocalContext.current
        val shareView = LocalView.current
        // Single-screen phone layout: zero scrolling, zero overflow, crisp concise blocks
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = if (isLingering) lingerOffsetY else 0f }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (hasProblemVisual) 8.dp else 12.dp)
            ) {
                // Stage 1 & 2: Compact Kid Mascot + Punchy 1-Sentence Statement
                AnimatedVisibility(
                    visible = revealStage >= 1,
                    enter = fadeIn(tween(160)) + slideInVertically(tween(170)) { 14 }
                ) {
                    DuoNinjaMascot(
                        mood = "CURIOUS",
                        dialogText = if (revealStage >= 2) problem.statement else "...",
                        compact = true
                    )
                }

                // Stage 3: Concise Problem Card (Title + Share + Compact I/O) & Optional Building-Block Visual
                AnimatedVisibility(
                    visible = revealStage >= 3,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { 18 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(theme.cardBackground)
                                .border(2.dp, theme.border, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = problem.title,
                                        color = theme.textPrimary,
                                        style = HelveticaTitle,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    DuoTactileSurface(
                                        accessibilityLabel = "Share Reel",
                                        onClick = {
                                            DuoFeedback.playTap(shareContext, shareView)
                                            val shareText = "Check out this LeetLingo Reel (${problem.id}): ${problem.title}\n" +
                                                "https://leetcode.com/problems/${problem.leetCodeSlug}/"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            shareContext.startActivity(Intent.createChooser(intent, "Share Reel"))
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Share Reel",
                                            tint = theme.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.surfaceHighlight)
                                        .border(1.dp, theme.border, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("IN  ", color = theme.textMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = problem.inputSample,
                                                color = theme.textPrimary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("OUT ", color = theme.textMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = problem.outputSample,
                                                color = theme.reelAccent,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        problem.problemVisual?.takeIf { it.steps.isNotEmpty() }?.let { visSpec ->
                            InteractiveVisualBlockStage(
                                spec = visSpec,
                                accentColor = theme.reelAccent,
                                compact = true
                            )
                        }
                    }
                }
            }

            // Stage 4: Pinned Minimal Footer + Animated Waving Hand "I know" 3D Button
            AnimatedVisibility(
                visible = revealStage >= 4,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { 18 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Swipe up next  •  Swipe right if too hard",
                        color = theme.textMuted,
                        style = HelveticaSmall,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Duo3DButton(
                        text = "I know",
                        buttonColor = theme.reelAccent,
                        shadowColor = theme.reelAccentDark,
                        textColor = theme.onAccentText,
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.WavingHand,
                                contentDescription = null,
                                tint = theme.onAccentText,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        rotationZ = waveAngle
                                        translationX = waveTranslateX
                                        translationY = -kotlin.math.abs(waveTranslateX) * 0.5f
                                    }
                            )
                        },
                        onClick = onCrackIt
                    )
                }
            }
        }

        // BAIL OVERLAY: Covers problem card when swiping right ("I don't know yet")
        if (animatedProgress > 0.01f) {
            val bailBg = if (theme.isZen) Color.White else theme.reflectAccent
            val bailFg = if (theme.isZen) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bailBg.copy(alpha = animatedProgress * 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "I Don't Know Yet",
                        tint = bailFg.copy(alpha = animatedProgress),
                        modifier = Modifier.size(56.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "I Don't Know Yet",
                        color = bailFg.copy(alpha = animatedProgress),
                        style = HelveticaTitle,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Saving to Reflection Diagnostic Gap...",
                        color = bailFg.copy(alpha = animatedProgress * 0.85f),
                        style = HelveticaSubtitle
                    )
                }
            }
        }
    }
}

@Composable
fun L1ApproachViewDuo(
    problem: ReelProblem,
    onCorrectApproach: () -> Unit,
    onClose: () -> Unit
) {
    val theme = getAppThemeColors()
    val l1Context = LocalContext.current
    val l1View = LocalView.current
    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    var selectedOption by remember { mutableStateOf<com.leetlingo.app.data.model.Option?>(null) }
    var showResultSheet by remember { mutableStateOf(false) }

    val l1Mood = when {
        showResultSheet && selectedOption?.isCorrect == true -> "CELEBRATE"
        showResultSheet && selectedOption?.isCorrect == false -> "WORRY"
        else -> "THINKING"
    }
    val animProgress by animateFloatAsState(
        targetValue = if (showResultSheet && selectedOption?.isCorrect == true) 0.65f else 0.5f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "l1Progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(WindowInsets.navigationBars)
            .imePadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Close",
                    onClick = {
                        DuoFeedback.playTap(l1Context, l1View)
                        onClose()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = theme.textMuted,
                        modifier = Modifier.size(28.dp).padding(2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                LinearProgressIndicator(
                    progress = { animProgress },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = theme.reelAccent,
                    trackColor = theme.border
                )
            }

            DuoNinjaMascot(
                mood = l1Mood,
                dialogText = when {
                    showResultSheet && selectedOption?.isCorrect == true -> "Spot on! Lock in your pseudo-code next."
                    showResultSheet -> "Close! Rethink the core bottleneck."
                    else -> "Which algorithmic pattern solves ${problem.title}?"
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            problem.options.forEachIndexed { idx, option ->
                val isSelected = selectedOptionId == option.id
                DuoOptionCard(
                    indexNumber = idx + 1,
                    title = option.title,
                    description = option.description,
                    isSelected = isSelected,
                    statusColor = if (showResultSheet && isSelected) {
                        if (option.isCorrect) theme.reelAccent else theme.reflectAccent
                    } else null,
                    onClick = {
                        if (!showResultSheet) {
                            selectedOptionId = option.id
                            selectedOption = option
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Column {
            if (showResultSheet && selectedOption != null) {
                val isCorrect = selectedOption!!.isCorrect
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isCorrect) theme.reelAccent.copy(alpha = 0.15f)
                            else theme.reflectAccent.copy(alpha = 0.15f)
                        )
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            if (isCorrect) "Cracked Pattern" else "Missed Pattern",
                            color = if (isCorrect) theme.reelAccent else theme.reflectAccent,
                            style = HelveticaSubtitle
                        )
                        Text(
                            selectedOption!!.explanation,
                            color = theme.textPrimary,
                            style = HelveticaBody
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!showResultSheet) {
                Duo3DButton(
                    text = "Check",
                    buttonColor = theme.reelAccent,
                    shadowColor = theme.reelAccentDark,
                    textColor = theme.onAccentText,
                    enabled = selectedOptionId != null,
                    playTapFeedback = false,
                    onClick = {
                        showResultSheet = true
                        if (selectedOption?.isCorrect == true) {
                            DuoFeedback.playCorrect(l1Context, l1View)
                        } else {
                            DuoFeedback.playWrong(l1Context, l1View)
                        }
                    }
                )
            } else {
                Duo3DButton(
                    text = if (selectedOption?.isCorrect == true) "Continue" else "Try Again",
                    buttonColor = if (selectedOption?.isCorrect == true) theme.reelAccent else theme.reflectAccent,
                    shadowColor = if (selectedOption?.isCorrect == true) theme.reelAccentDark else theme.reflectAccentDark,
                    textColor = theme.onAccentText,
                    onClick = {
                        if (selectedOption?.isCorrect == true) {
                            onCorrectApproach()
                        } else {
                            showResultSheet = false
                            selectedOptionId = null
                            selectedOption = null
                        }
                    }
                )
            }
        }
    }
}

private val ALGO_TOKENS = listOf(
    "hashmap", "map", "hash", "visited", "seen", "left", "right", "mid",
    "dp", "stack", "queue", "for", "while", "if", "else", "xor", "o(n)", "o(1)"
)

class ConceptHighlightTransformation(private val highlightColor: Color) : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): TransformedText {
        val raw = text.text
        val lower = raw.lowercase()
        val annotated = buildAnnotatedString {
            append(raw)
            ALGO_TOKENS.forEach { token ->
                var start = lower.indexOf(token)
                while (start >= 0) {
                    addStyle(
                        SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold),
                        start,
                        start + token.length
                    )
                    start = lower.indexOf(token, start + token.length)
                }
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

@Composable
fun L2PseudoViewDuo(
    problem: ReelProblem,
    pseudoText: String,
    feedback: String?,
    onPseudoChange: (String) -> Unit,
    onVerify: () -> Unit,
    onClose: () -> Unit
) {
    val theme = getAppThemeColors()
    val l2Context = LocalContext.current
    val l2View = LocalView.current
    val isImeVisible = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val accessoryKeys = listOf("[]", "{}", "->", "==", "!=", "O(n)", "for ", "if ")
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = pseudoText, selection = TextRange(pseudoText.length)))
    }
    val l2Progress by animateFloatAsState(
        targetValue = if (pseudoText.isNotBlank()) 0.88f else 0.78f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "l2Progress"
    )

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val updated = if (textFieldValue.text.isBlank()) spoken else "${textFieldValue.text} $spoken"
                textFieldValue = TextFieldValue(text = updated, selection = TextRange(updated.length))
                onPseudoChange(updated)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(PaddingValues(bottom = 80.dp))
            .imePadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Close",
                    onClick = {
                        DuoFeedback.playTap(l2Context, l2View)
                        onClose()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = theme.textMuted,
                        modifier = Modifier.size(28.dp).padding(2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                LinearProgressIndicator(
                    progress = { l2Progress },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = theme.reelAccent,
                    trackColor = theme.border
                )
            }

            if (!isImeVisible) {
                DuoNinjaMascot(
                    mood = "TYPING",
                    dialogText = "Draft your pseudo-code or speak it out!"
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, theme.border, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                TextField(
                    value = textFieldValue,
                    onValueChange = { newVal ->
                        textFieldValue = newVal
                        onPseudoChange(newVal.text)
                    },
                    modifier = Modifier.fillMaxSize(),
                    visualTransformation = remember(theme.reelAccent) { ConceptHighlightTransformation(theme.reelAccent) },
                    placeholder = { Text("e.g. initialize map seen, iterate nums, check complement in map...") },
                    colors = duoCodeTextFieldColors(theme.reelAccent)
                )
            }

            feedback?.let {
                Spacer(modifier = Modifier.height(10.dp))
                val isGood = it.contains("Correct")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGood) theme.reelAccent.copy(alpha = 0.15f) else theme.vaultAccent.copy(alpha = 0.15f))
                        .padding(12.dp)
                ) {
                    Text(
                        it,
                        color = if (isGood) theme.reelAccent else if (theme.isZen) Color.White else VaultYellowDark,
                        style = HelveticaSmall
                    )
                }
            }
        }

        Column {
            // Slim Accessory Bar riding cleanly above keyboard (with big Mic + quick tokens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Speak Pseudo-Code",
                    onClick = {
                        DuoFeedback.playTap(l2Context, l2View)
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your pseudo-code...")
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: Exception) { }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.reelAccent)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                tint = theme.onAccentText,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Speak", color = theme.onAccentText, style = HelveticaSmall)
                        }
                    }
                }

                accessoryKeys.forEach { key ->
                    DuoTactileSurface(
                        accessibilityLabel = "Insert ${key.trim()}",
                        onClick = {
                            DuoFeedback.playTap(l2Context, l2View)
                            val curText = textFieldValue.text
                            val cursor = textFieldValue.selection.end.coerceIn(0, curText.length)
                            val newText = curText.substring(0, cursor) + key + curText.substring(cursor)
                            val newCursor = cursor + key.length
                            textFieldValue = TextFieldValue(text = newText, selection = TextRange(newCursor))
                            onPseudoChange(newText)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.surfaceHighlight)
                                .border(1.dp, theme.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key.trim(), color = theme.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Duo3DButton(
                text = "Verify Logic",
                buttonColor = theme.reelAccent,
                shadowColor = theme.reelAccentDark,
                textColor = theme.onAccentText,
                enabled = pseudoText.isNotBlank(),
                playTapFeedback = false,
                onClick = onVerify
            )
        }
    }
}

@Composable
fun L2VisualExplainViewDuo(
    problem: ReelProblem,
    visualSpec: com.leetlingo.app.data.model.ReelVisualSpec,
    onProceedToCode: () -> Unit,
    onClose: () -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    var demoComplete by remember(problem.id) { mutableStateOf(visualSpec.steps.size <= 1) }
    var currentCaption by remember(problem.id) {
        mutableStateOf(visualSpec.steps.firstOrNull()?.caption ?: problem.statement)
    }

    val progress by animateFloatAsState(
        targetValue = if (demoComplete) 0.96f else 0.91f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "visualExplainProgress"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Close",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        onClose()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = theme.textMuted,
                        modifier = Modifier.size(28.dp).padding(2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = if (demoComplete) theme.ascendAccent else theme.reelAccent,
                    trackColor = theme.border
                )
            }

            DuoNinjaMascot(
                mood = if (demoComplete) "CELEBRATE" else "CODEFLOW",
                dialogText = currentCaption,
                compact = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                InteractiveVisualBlockStage(
                    spec = visualSpec,
                    accentColor = if (demoComplete) theme.ascendAccent else theme.reelAccent,
                    compact = false,
                    onStepChanged = { _, step ->
                        currentCaption = step.caption
                    },
                    onDemoCompleted = {
                        demoComplete = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Skip (with forward icon) until demo finishes -> replaced cleanly by See Code (with </> icon)
        AnimatedContent(
            targetState = demoComplete,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.7f))) togetherWith
                    fadeOut(tween(150))
            },
            label = "skipToSeeCodeButton"
        ) { finished ->
            if (!finished) {
                Duo3DButton(
                    text = "Skip",
                    buttonColor = theme.reelAccent,
                    shadowColor = theme.reelAccentDark,
                    textColor = theme.onAccentText,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.FastForward,
                            contentDescription = "Skip visualization",
                            tint = theme.onAccentText,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = onProceedToCode
                )
            } else {
                Duo3DButton(
                    text = "See Code",
                    buttonColor = theme.ascendAccent,
                    shadowColor = theme.ascendAccentDark,
                    textColor = theme.onAccentText,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = "See Code",
                            tint = theme.onAccentText,
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    onClick = onProceedToCode
                )
            }
        }
    }
}

@Composable
fun L2WinPythonViewDuo(
    problem: ReelProblem,
    userPseudoCode: String = "",
    streakCount: Int = 1,
    onSaveVaultAndContinue: () -> Unit
) {
    val theme = getAppThemeColors()

    DuoCelebrationStage(
        mood = "VICTORY",
        eyebrow = problem.topic.uppercase(),
        headline = "Kata Mastered!",
        subheadline = "Your pseudo-code unlocked clean Python 3.",
        accentColor = theme.reelAccent,
        xpGain = 25,
        secondaryStatLabel = "DAILY STREAK",
        secondaryStatValue = "${streakCount}d Fire",
        secondaryStatColor = if (theme.isZen) Color.White else VaultYellowDark,
        primaryCtaText = "Save to Vault & Next",
        buttonColor = theme.reelAccent,
        shadowColor = theme.reelAccentDark,
        onPrimaryClick = onSaveVaultAndContinue,
        proofCardContent = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (userPseudoCode.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.surfaceHighlight)
                            .border(1.5.dp, theme.border, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Text("Your Verified Pseudo", color = theme.textMuted, style = HelveticaSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(userPseudoCode, color = theme.textPrimary, style = HelveticaBody, maxLines = 2)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(theme.cardBackground)
                        .border(2.dp, theme.reelAccent, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Python 3", color = theme.reelAccent, style = HelveticaSmall)
                            Text("Optimal Solution", color = theme.ascendAccent, style = HelveticaSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = problem.pythonSolution,
                            color = theme.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    )
}
