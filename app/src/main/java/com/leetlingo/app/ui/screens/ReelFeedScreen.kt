package com.leetlingo.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.leetlingo.app.data.model.ReelProblem
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoNinjaMascot
import com.leetlingo.app.ui.components.DuoOptionCard
import com.leetlingo.app.ui.components.MicroReelCard
import com.leetlingo.app.ui.theme.*
import java.util.Locale

enum class SolveLevel {
    REEL_CARD,
    L1_APPROACH,
    L2_PSEUDO,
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
                val streakColor = if (streakActiveToday) VaultYellow else ReflectRed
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (commuteModeEnabled) ReelBlue.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { commuteModeEnabled = !commuteModeEnabled }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = "Commute Mode",
                            tint = if (commuteModeEnabled) ReelBlue else theme.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (commuteModeEnabled) "Audio On" else "Audio",
                            color = if (commuteModeEnabled) ReelBlue else theme.textMuted,
                            style = HelveticaSmall
                        )
                    }
                }

                // Pro Ad-Free Pill / Status Indicator
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSubscribedNoAds) AscendGreen.copy(alpha = 0.15f) else Color.Transparent)
                        .clickable { showPaywallDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isSubscribedNoAds) "Pro Shinobi" else "No Ads",
                        color = if (isSubscribedNoAds) AscendGreen else theme.textMuted,
                        style = HelveticaSmall
                    )
                }
            }
        }

        HorizontalDivider(color = theme.border, thickness = 1.dp)

        // =================================================================
        // FLUID VERTICAL PAGER (INSTAGRAM / TIKTOK REEL MECHANICS)
        // Scrolls fluidly; preloads adjacent items; stays locked to page
        // =================================================================
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeSolveProblem == null) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { onRefreshReels() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 2, // Preload next 2 reels
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        when (val item = feedItems[page]) {
                            is FeedItem.Problem -> {
                                ReelItemFluid(
                                    problem = item.problem,
                                    isCurrentPage = pagerState.currentPage == page,
                                    showScrollNudge = page == 0 && !hasLearnedToScroll,
                                    onSwipeRightTooHard = {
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
                val activeProblem = activeSolveProblem!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(theme.background)
                        .padding(16.dp)
                ) {
                    when (currentLevel) {
                        SolveLevel.REEL_CARD -> activeSolveProblem = null

                        SolveLevel.L1_APPROACH -> {
                            L1ApproachViewDuo(
                                problem = activeProblem,
                                onCorrectApproach = {
                                    currentLevel = SolveLevel.L2_PSEUDO
                                },
                                onClose = { activeSolveProblem = null }
                            )
                        }

                        SolveLevel.L2_PSEUDO -> {
                            L2PseudoViewDuo(
                                problem = activeProblem,
                                pseudoText = userPseudoInput,
                                feedback = feedbackMessage,
                                onPseudoChange = { userPseudoInput = it },
                                onVerify = {
                                    val lower = userPseudoInput.lowercase()
                                    val matches = activeProblem.pseudoKeywords.count { lower.contains(it) }
                                    if (matches >= 2) {
                                        feedbackMessage = "Correct logic! You unlocked the clean code."
                                        currentLevel = SolveLevel.L2_WIN_PYTHON
                                    } else {
                                        feedbackMessage = "Needs work. Hint: ${activeProblem.pseudoHint}"
                                    }
                                },
                                onClose = { activeSolveProblem = null }
                            )
                        }

                        SolveLevel.L2_WIN_PYTHON -> {
                            L2WinPythonViewDuo(
                                problem = activeProblem,
                                onSaveVaultAndContinue = {
                                    onSaveToVault(activeProblem, userPseudoInput)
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
                                .background(AscendGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Pure Focus", color = AscendGreen, style = HelveticaSmall)
                        }
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = theme.textMuted,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { showPaywallDialog = false }
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = "Premium Shinobi",
                        tint = VaultYellow,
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
                                color = AscendGreen,
                                style = HelveticaTitle,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Duo3DButton(
                        text = "Upgrade for ₹100 / mo",
                        buttonColor = AscendGreen,
                        shadowColor = AscendGreenDark,
                        onClick = {
                            isSubscribedNoAds = true
                            showPaywallDialog = false
                        }
                    )

                    Text(
                        text = "Close Ads Forever",
                        color = theme.textMuted,
                        style = HelveticaSmall,
                        modifier = Modifier.clickable {
                            isSubscribedNoAds = true
                            showPaywallDialog = false
                        }
                    )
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
                            .background(VaultYellow.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Sponsored", color = VaultYellowDark, style = HelveticaSmall)
                    }

                    // Tapping close on the ad prompts the paywall
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.surfaceHighlight)
                            .clickable { onRequestCloseAd() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Ad",
                                tint = theme.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Close Ad", color = theme.textMuted, style = HelveticaSmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.surfaceHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = "Sponsor",
                            tint = ReelBlue,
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
                Text(
                    "Remove all ads for ₹100 / month",
                    color = AscendGreen,
                    style = HelveticaSmall,
                    modifier = Modifier
                        .clickable { onRequestCloseAd() }
                        .padding(bottom = 12.dp)
                )

                Duo3DButton(
                    text = "Learn More",
                    buttonColor = ReelBlue,
                    shadowColor = ReelBlueDark,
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
            revealStage = 1 // Ninja mascot
            delay(350)
            revealStage = 2 // Statement text
            delay(450)
            revealStage = 3 // Problem title & Input/Output
            delay(450)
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
        // Base Content (Card stays stationary horizontally, gently bobs if lingering)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = if (isLingering) lingerOffsetY else 0f }
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Stage 1 & 2: Ninja Mascot + Statement Reveal
                AnimatedVisibility(
                    visible = revealStage >= 1,
                    enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { 18 }
                ) {
                    DuoNinjaMascot(
                        mood = "FOCUS",
                        dialogText = if (revealStage >= 2) problem.statement else "..."
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stage 3: Problem Title & Input/Output Box
                AnimatedVisibility(
                    visible = revealStage >= 3,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { 24 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(theme.cardBackground)
                            .border(2.dp, theme.border, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column {
                            Text(problem.title, color = theme.textPrimary, style = HelveticaTitle)
                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.surfaceHighlight)
                                    .border(1.dp, theme.border, RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text("Input", color = theme.textMuted, style = HelveticaSmall)
                                    Text(problem.inputSample, color = theme.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Target Output", color = theme.textMuted, style = HelveticaSmall)
                                    Text(problem.outputSample, color = ReelBlue, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }

            // Stage 4: Constraints/Hint & Animated Waving Hand "I know" 3D Button
            AnimatedVisibility(
                visible = revealStage >= 4,
                enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { 24 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Instagram-style Like & Share vertical/right-aligned action bar
                    val shareContext = LocalContext.current
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { isLiked = !isLiked }
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Like Reel",
                                tint = if (isLiked) ReflectRed else theme.textMuted,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    val shareText = "Check out this LeetLingo Reel (${problem.id}): ${problem.title}\n" +
                                        "https://leetcode.com/problems/${problem.leetCodeSlug}/"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        type = "text/plain"
                                    }
                                    shareContext.startActivity(Intent.createChooser(intent, "Share Reel"))
                                }
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Share Reel",
                                tint = theme.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Text(
                        "Scroll up for next reel  •  Swipe right if too hard",
                        color = theme.textSecondary,
                        style = HelveticaSmall,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Chunky 3D "I know" CTA with animated waving hand icon
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clickable { onCrackIt() }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .offset(y = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ReelBlueDark)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ReelBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WavingHand,
                                    contentDescription = "I know",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            rotationZ = waveAngle
                                            translationX = waveTranslateX
                                            translationY = -kotlin.math.abs(waveTranslateX) * 0.5f
                                        }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("I know", color = Color.White, style = HelveticaButton)
                            }
                        }
                    }
                }
            }
        }

        // RED OVERLAY: Covers problem card with redness that increases in opacity as swipe completes
        if (animatedProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ReflectRed.copy(alpha = animatedProgress * 0.92f)),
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
                        tint = Color.White.copy(alpha = animatedProgress),
                        modifier = Modifier.size(56.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "I Don't Know Yet",
                        color = Color.White.copy(alpha = animatedProgress),
                        style = HelveticaTitle,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Saving to Reflection Diagnostic Gap...",
                        color = Color.White.copy(alpha = animatedProgress * 0.85f),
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
    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    var selectedOption by remember { mutableStateOf<com.leetlingo.app.data.model.Option?>(null) }
    var showResultSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = theme.textMuted,
                    modifier = Modifier.size(24.dp).clickable { onClose() }
                )
                LinearProgressIndicator(
                    progress = { 0.5f },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = ReelBlue,
                    trackColor = theme.border
                )
            }

            DuoNinjaMascot(
                mood = "FOCUS",
                dialogText = "Which algorithmic pattern solves ${problem.title}?"
            )

            Spacer(modifier = Modifier.height(18.dp))

            problem.options.forEachIndexed { idx, option ->
                val isSelected = selectedOptionId == option.id
                DuoOptionCard(
                    indexNumber = idx + 1,
                    title = option.title,
                    description = option.description,
                    isSelected = isSelected,
                    statusColor = if (showResultSheet && isSelected) {
                        if (option.isCorrect) ReelBlue else ReflectRed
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
                        .background(if (isCorrect) ReelBlue.copy(alpha = 0.15f) else ReflectRed.copy(alpha = 0.15f))
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            if (isCorrect) "Cracked Pattern" else "Missed Pattern",
                            color = if (isCorrect) ReelBlue else ReflectRed,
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
                    buttonColor = ReelBlue,
                    shadowColor = ReelBlueDark,
                    enabled = selectedOptionId != null,
                    onClick = { showResultSheet = true }
                )
            } else {
                Duo3DButton(
                    text = if (selectedOption?.isCorrect == true) "Continue" else "Try Again",
                    buttonColor = if (selectedOption?.isCorrect == true) ReelBlue else ReflectRed,
                    shadowColor = if (selectedOption?.isCorrect == true) ReelBlueDark else ReflectRedDark,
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
    val accessoryKeys = listOf("[]", "{}", "->", "==", "!=", "O(n)", "for ", "if ")
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = pseudoText, selection = TextRange(pseudoText.length)))
    }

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
            .imePadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = theme.textMuted,
                    modifier = Modifier.size(24.dp).clickable { onClose() }
                )
                LinearProgressIndicator(
                    progress = { 0.85f },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = ReelBlue,
                    trackColor = theme.border
                )
            }

            DuoNinjaMascot(
                mood = "HAPPY",
                dialogText = "Draft your pseudo-code or speak it out!"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, theme.border, RoundedCornerShape(18.dp))
                    .padding(12.dp)
            ) {
                TextField(
                    value = textFieldValue,
                    onValueChange = { newVal ->
                        textFieldValue = newVal
                        onPseudoChange(newVal.text)
                    },
                    modifier = Modifier.fillMaxSize(),
                    visualTransformation = remember { ConceptHighlightTransformation(ReelBlue) },
                    placeholder = { Text("e.g. initialize map seen, iterate nums, check complement in map...", color = theme.textMuted) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = theme.cardBackground,
                        unfocusedContainerColor = theme.cardBackground,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
            }

            feedback?.let {
                Spacer(modifier = Modifier.height(10.dp))
                val isGood = it.contains("Correct")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGood) ReelBlue.copy(alpha = 0.15f) else VaultYellow.copy(alpha = 0.15f))
                        .padding(12.dp)
                ) {
                    Text(
                        it,
                        color = if (isGood) ReelBlue else VaultYellowDark,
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
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ReelBlue)
                        .clickable {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your pseudo-code...")
                            }
                            try {
                                speechLauncher.launch(intent)
                            } catch (_: Exception) { }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Speak Pseudo-Code",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Speak", color = Color.White, style = HelveticaSmall)
                    }
                }

                accessoryKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.surfaceHighlight)
                            .border(1.dp, theme.border, RoundedCornerShape(10.dp))
                            .clickable {
                                val curText = textFieldValue.text
                                val cursor = textFieldValue.selection.end.coerceIn(0, curText.length)
                                val newText = curText.substring(0, cursor) + key + curText.substring(cursor)
                                val newCursor = cursor + key.length
                                textFieldValue = TextFieldValue(text = newText, selection = TextRange(newCursor))
                                onPseudoChange(newText)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(key.trim(), color = theme.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Duo3DButton(
                text = "Verify Logic",
                buttonColor = ReelBlue,
                shadowColor = ReelBlueDark,
                enabled = pseudoText.isNotBlank(),
                onClick = onVerify
            )
        }
    }
}

@Composable
fun L2WinPythonViewDuo(
    problem: ReelProblem,
    userPseudoCode: String = "",
    onSaveVaultAndContinue: () -> Unit
) {
    val theme = getAppThemeColors()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            DuoNinjaMascot(
                mood = "HAPPY",
                dialogText = "Kata mastered! See how your pseudo-code turns into clean Python 3."
            )

            Spacer(modifier = Modifier.height(14.dp))

            // The "Aha!" Diff: User's Pseudo-Code
            if (userPseudoCode.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.surfaceHighlight)
                        .border(1.dp, theme.border, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Text("Your Pseudo-Code", color = theme.textMuted, style = HelveticaSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(userPseudoCode, color = theme.textPrimary, style = HelveticaBody, maxLines = 3)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, ReelBlue, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Python 3", color = ReelBlue, style = HelveticaSmall)
                        Text("Optimal Runtime", color = theme.textMuted, style = HelveticaSmall)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = problem.pythonSolution,
                        color = theme.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Duo3DButton(
            text = "Save to Vault & Next",
            buttonColor = ReelBlue,
            shadowColor = ReelBlueDark,
            onClick = onSaveVaultAndContinue
        )
    }
}
