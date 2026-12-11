package com.leetlingo.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.data.model.WeaknessProfile
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoCelebrationStage
import com.leetlingo.app.ui.components.DuoNinjaMascot
import com.leetlingo.app.ui.components.DuoOptionCard
import com.leetlingo.app.ui.components.DuoTactileSurface
import com.leetlingo.app.ui.components.duoPushTransition
import com.leetlingo.app.ui.theme.*

enum class GapAttackPhase {
    OVERVIEW,
    PHASE_1_MENTAL_MODEL,
    PHASE_2_INVARIANT,
    PHASE_3_TRAP,
    PHASE_4_DRILL,
    PHASE_5_PATCH_CODE,
    PHASE_COMPLETE
}

data class TopicDrillContent(
    val mentalModel: String,
    val keyTrick: String,
    val commonTrap: String,
    val drillQuestion: String,
    val options: List<Triple<String, String, Boolean>>,
    val drillExplanation: String,
    val patchPrompt: String,
    val patchHint: String,
    val patchKeywords: List<String>,
    val pythonSnippet: String
)

fun getDrillContentForTopic(topicName: String): TopicDrillContent {
    return when {
        topicName.contains("Bit", ignoreCase = true) -> TopicDrillContent(
            mentalModel = "Treat integers as 32-bit arrays. Operations happen in O(1) across all bits simultaneously.",
            keyTrick = "x ^ x = 0 (cancels duplicates) and x & (x - 1) clears the lowest set bit.",
            commonTrap = "Forgetting operator precedence: == binds tighter than & in Python/Java/C++.",
            drillQuestion = "You have an array where every element appears twice except one. How do you find it in O(1) space?",
            options = listOf(
                Triple("Hash Set", "Store seen numbers and remove on second visit", false),
                Triple("XOR Accumulator", "XOR all elements together; pairs cancel to 0", true),
                Triple("Sort & Scan", "Sort array and check adjacent pairs", false),
                Triple("Prefix Sums", "Compare total sum with unique sum", false)
            ),
            drillExplanation = "XOR is associative and commutative: a ^ a = 0 and a ^ 0 = a, leaving only the single number.",
            patchPrompt = "Write pseudo-code to count the number of 1-bits (Hamming Weight) using Brian Kernighan's trick.",
            patchHint = "while n > 0: n = n & (n - 1), increment count",
            patchKeywords = listOf("while", "n - 1", "count"),
            pythonSnippet = "def hammingWeight(n: int) -> int:\n    count = 0\n    while n:\n        n &= (n - 1)\n        count += 1\n    return count"
        )
        topicName.contains("Dynamic", ignoreCase = true) -> TopicDrillContent(
            mentalModel = "Break a problem into overlapping subproblems and cache each state's optimal answer.",
            keyTrick = "Define state dp[i] clearly in plain English before writing any transition.",
            commonTrap = "Confusing top-down memoization base cases with bottom-up loop order.",
            drillQuestion = "In House Robber, you cannot rob two adjacent houses. What is the state transition for dp[i]?",
            options = listOf(
                Triple("dp[i-1] + nums[i]", "Always rob current and previous", false),
                Triple("max(dp[i-1], dp[i-2] + nums[i])", "Skip current or rob current + best from i-2", true),
                Triple("dp[i-2] + nums[i]", "Always rob every second house", false),
                Triple("sum(nums[0..i])", "Take all houses up to i", false)
            ),
            drillExplanation = "At house i, you either skip it (keep dp[i-1]) or rob it (add nums[i] to dp[i-2]).",
            patchPrompt = "Write pseudo-code for 1D DP space optimization using two rolling variables (prev1, prev2).",
            patchHint = "for num in nums: temp = max(prev1, prev2 + num); prev2 = prev1; prev1 = temp",
            patchKeywords = listOf("max", "prev", "for"),
            pythonSnippet = "def rob(nums: list[int]) -> int:\n    prev2, prev1 = 0, 0\n    for num in nums:\n        prev2, prev1 = prev1, max(prev1, prev2 + num)\n    return prev1"
        )
        else -> TopicDrillContent(
            mentalModel = "Identify the core invariant that shrinks the search space on every step.",
            keyTrick = "Track visited states or boundaries so each element is processed at most once.",
            commonTrap = "Mutating the state before checking termination or boundary conditions.",
            drillQuestion = "Which approach guarantees O(V + E) traversal without revisiting nodes in $topicName?",
            options = listOf(
                Triple("Brute Force Backtracking", "Explore all paths without visited set", false),
                Triple("Visited Set + Queue/Stack", "Mark nodes visited upon discovery", true),
                Triple("Nested Loops", "Check all pairs on every iteration", false),
                Triple("Random Walk", "Sample neighbors until target found", false)
            ),
            drillExplanation = "Marking nodes as visited when enqueuing/pushing prevents infinite loops and redundant work.",
            patchPrompt = "Write pseudo-code for a clean BFS loop using a queue and visited set.",
            patchHint = "while queue: pop node, for neighbor in graph[node]: if not visited, add and enqueue",
            patchKeywords = listOf("while", "visited", "queue"),
            pythonSnippet = "from collections import deque\ndef bfs(start, graph):\n    q, seen = deque([start]), {start}\n    while q:\n        node = q.popleft()\n        for nxt in graph[node]:\n            if nxt not in seen:\n                seen.add(nxt)\n                q.append(nxt)"
        )
    }
}

@Composable
fun ReflectScreen(
    profile: WeaknessProfile,
    onAttackBleed: (topicName: String) -> Unit
) {
    val theme = getAppThemeColors()
    val initialBleed = profile.topics.firstOrNull { it.isBiggestBleed } ?: profile.topics.firstOrNull()
    var selectedTopicName by remember { mutableStateOf(initialBleed?.name ?: "") }
    val activeTopic = profile.topics.firstOrNull { it.name == selectedTopicName } ?: initialBleed

    val reflectContext = LocalContext.current
    val reflectView = LocalView.current
    var currentPhase by remember { mutableStateOf(GapAttackPhase.OVERVIEW) }
    var lastActivePhase by remember { mutableStateOf(GapAttackPhase.PHASE_1_MENTAL_MODEL) }
    LaunchedEffect(currentPhase) {
        if (currentPhase != GapAttackPhase.OVERVIEW) {
            lastActivePhase = currentPhase
        }
    }
    var patchedBoosts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    BackHandler(enabled = currentPhase != GapAttackPhase.OVERVIEW) {
        currentPhase = when (currentPhase) {
            GapAttackPhase.PHASE_COMPLETE -> GapAttackPhase.PHASE_5_PATCH_CODE
            GapAttackPhase.PHASE_5_PATCH_CODE -> GapAttackPhase.PHASE_4_DRILL
            GapAttackPhase.PHASE_4_DRILL -> GapAttackPhase.PHASE_3_TRAP
            GapAttackPhase.PHASE_3_TRAP -> GapAttackPhase.PHASE_2_INVARIANT
            GapAttackPhase.PHASE_2_INVARIANT -> GapAttackPhase.PHASE_1_MENTAL_MODEL
            else -> GapAttackPhase.OVERVIEW
        }
    }

    AnimatedContent(
        targetState = currentPhase != GapAttackPhase.OVERVIEW && activeTopic != null,
        transitionSpec = {
            duoPushTransition(forward = targetState)
        },
        label = "reflectOverviewToAttack"
    ) { inAttack ->
        if (inAttack && activeTopic != null) {
            GapAttackPhaseFlow(
                topicName = activeTopic.name,
                currentPhase = if (currentPhase != GapAttackPhase.OVERVIEW) currentPhase else lastActivePhase,
                onPhaseChange = { currentPhase = it },
                onCompletePatch = {
                    val prev = patchedBoosts[activeTopic.name] ?: 0
                    patchedBoosts = patchedBoosts + (activeTopic.name to (prev + 12))
                    currentPhase = GapAttackPhase.OVERVIEW
                    onAttackBleed(activeTopic.name)
                },
                onClose = { currentPhase = GapAttackPhase.OVERVIEW }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.background)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reflect", color = theme.reflectAccent, style = HelveticaTitle)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    DuoNinjaMascot(
                        mood = if (activeTopic?.isBiggestBleed == true && (patchedBoosts[activeTopic.name] ?: 0) == 0) "WORRY" else "THINKING",
                        dialogText = "Weakness diagnostic complete. Tap any gap to inspect your failure patterns."
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Topic Mastery List (Leak Meter / Heat-Strip: top 3 urgent leaks + collapsed All Topics drawer)
                    var showAllTopics by remember { mutableStateOf(false) }
                    val sortedTopics = remember(profile.topics, patchedBoosts) {
                        profile.topics.sortedBy { it.masteryScore + (patchedBoosts[it.name] ?: 0) }
                    }
                    val visibleTopics = if (showAllTopics) sortedTopics else sortedTopics.take(3)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(theme.cardBackground)
                            .border(2.dp, theme.border, RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            visibleTopics.forEach { topic ->
                                val boost = patchedBoosts[topic.name] ?: 0
                                val effectiveScore = (topic.masteryScore + boost).coerceAtMost(100)
                                val isPlugged = boost > 0
                                val isSelected = topic.name == selectedTopicName
                                val animatedScoreProgress by animateFloatAsState(
                                    targetValue = effectiveScore / 100f,
                                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                                    label = "topicMastery_${topic.name}"
                                )
                                DuoTactileSurface(
                                    accessibilityLabel = "Inspect ${topic.name}",
                                    onClick = {
                                        DuoFeedback.playTap(reflectContext, reflectView)
                                        selectedTopicName = topic.name
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (isPlugged) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Plugged",
                                                        tint = theme.ascendAccent,
                                                        modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                                    )
                                                } else if (topic.isBiggestBleed) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Warning,
                                                        contentDescription = "Bleed",
                                                        tint = theme.reflectAccent,
                                                        modifier = Modifier.size(16.dp).padding(end = 4.dp)
                                                    )
                                                }
                                                Text(
                                                    text = topic.name,
                                                    color = if (isSelected) theme.reflectAccent else theme.textPrimary,
                                                    style = HelveticaSubtitle
                                                )
                                            }
                                            Text(
                                                text = "$effectiveScore%",
                                                color = if (isPlugged) theme.ascendAccent else if (effectiveScore < 50) theme.reflectAccent else theme.textPrimary,
                                                style = HelveticaSmall
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { animatedScoreProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp)),
                                            color = when {
                                                theme.isZen -> Color.White
                                                isPlugged -> AscendGreen
                                                topic.isBiggestBleed -> ReflectRed
                                                effectiveScore > 70 -> AscendGreen
                                                else -> VaultYellowDark
                                            },
                                            trackColor = if (theme.isZen) Color.Black else theme.surfaceHighlight
                                        )
                                    }
                                }
                            }

                            if (sortedTopics.size > 3) {
                                DuoTactileSurface(
                                    accessibilityLabel = if (showAllTopics) "Show Top 3 Leaks" else "All Topics",
                                    onClick = {
                                        DuoFeedback.playTap(reflectContext, reflectView)
                                        showAllTopics = !showAllTopics
                                    }
                                ) {
                                    Text(
                                        text = if (showAllTopics) "Show Top 3 Leaks" else "All Topics (${sortedTopics.size})",
                                        color = theme.textMuted,
                                        style = HelveticaSmall,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dynamic Gap Diagnostic Card
                    activeTopic?.let { topic ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (topic.isBiggestBleed && !theme.isZen) theme.reflectAccent.copy(alpha = 0.12f)
                                    else theme.surfaceHighlight
                                )
                                .border(
                                    1.5.dp,
                                    if (topic.isBiggestBleed) theme.reflectAccent else theme.border,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (topic.isBiggestBleed) "Critical Gap: ${topic.name}" else "Diagnostic: ${topic.name}",
                                    color = if (topic.isBiggestBleed) theme.reflectAccent else theme.textPrimary,
                                    style = HelveticaSmall
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (topic.isBiggestBleed) {
                                        profile.summary
                                    } else {
                                        "Mastery score is currently at ${topic.masteryScore}%. Solve 3 targeted reels to patch this concept."
                                    },
                                    color = theme.textPrimary,
                                    style = HelveticaBody
                                )
                            }
                        }
                    }
                }

                Duo3DButton(
                    text = "Attack Gap: ${activeTopic?.name ?: "Drill"}",
                    buttonColor = theme.reflectAccent,
                    shadowColor = theme.reflectAccentDark,
                    textColor = theme.onAccentText,
                    onClick = {
                        if (activeTopic != null) {
                            currentPhase = GapAttackPhase.PHASE_1_MENTAL_MODEL
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun GapAttackPhaseFlow(
    topicName: String,
    currentPhase: GapAttackPhase,
    onPhaseChange: (GapAttackPhase) -> Unit,
    onCompletePatch: () -> Unit,
    onClose: () -> Unit
) {
    val theme = getAppThemeColors()
    val drill = remember(topicName) { getDrillContentForTopic(topicName) }

    val targetProgress = when (currentPhase) {
        GapAttackPhase.PHASE_1_MENTAL_MODEL -> 0.17f
        GapAttackPhase.PHASE_2_INVARIANT -> 0.34f
        GapAttackPhase.PHASE_3_TRAP -> 0.50f
        GapAttackPhase.PHASE_4_DRILL -> 0.70f
        GapAttackPhase.PHASE_5_PATCH_CODE -> 0.88f
        GapAttackPhase.PHASE_COMPLETE -> 1.0f
        else -> 0f
    }
    val progressFraction by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "reflectProgress"
    )

    val phaseLabel = when (currentPhase) {
        GapAttackPhase.PHASE_1_MENTAL_MODEL -> "Step 1 of 5: Mental Model"
        GapAttackPhase.PHASE_2_INVARIANT -> "Step 2 of 5: Invariant"
        GapAttackPhase.PHASE_3_TRAP -> "Step 3 of 5: Common Trap"
        GapAttackPhase.PHASE_4_DRILL -> "Step 4 of 5: Pattern Check"
        GapAttackPhase.PHASE_5_PATCH_CODE -> "Step 5 of 5: Patch Code"
        GapAttackPhase.PHASE_COMPLETE -> "Gap Patched"
        else -> ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        val flowContext = LocalContext.current
        val flowView = LocalView.current
        // Top Progress Header
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuoTactileSurface(
                    accessibilityLabel = "Close gap attack",
                    onClick = {
                        DuoFeedback.playTap(flowContext, flowView)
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
                Spacer(modifier = Modifier.width(12.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                    color = if (currentPhase == GapAttackPhase.PHASE_COMPLETE) theme.ascendAccent else theme.reflectAccent,
                    trackColor = theme.border
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(topicName, color = theme.textPrimary, style = HelveticaSubtitle)
                Text(
                    phaseLabel,
                    color = if (currentPhase == GapAttackPhase.PHASE_COMPLETE) theme.ascendAccent else theme.reflectAccent,
                    style = HelveticaSmall
                )
            }
        }

        // Phase Content with directional push transitions
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = currentPhase,
                transitionSpec = {
                    duoPushTransition(forward = targetState.ordinal >= initialState.ordinal)
                },
                label = "reflectPhaseTransition"
            ) { phase ->
            when (phase) {
                GapAttackPhase.PHASE_1_MENTAL_MODEL -> {
                    SingleConceptPhaseScreen(
                        mood = "IDEA",
                        mascotDialog = "Lock in the Core Mental Model for $topicName.",
                        label = "Core Mental Model",
                        labelColor = theme.reflectAccent,
                        body = drill.mentalModel,
                        ctaText = "Next: Signature Invariant",
                        onNext = { onPhaseChange(GapAttackPhase.PHASE_2_INVARIANT) }
                    )
                }

                GapAttackPhase.PHASE_2_INVARIANT -> {
                    SingleConceptPhaseScreen(
                        mood = "CODEFLOW",
                        mascotDialog = "Memorize this Signature Invariant.",
                        label = "Signature Invariant",
                        labelColor = theme.ascendAccent,
                        body = drill.keyTrick,
                        ctaText = "Next: Common Trap",
                        onNext = { onPhaseChange(GapAttackPhase.PHASE_3_TRAP) }
                    )
                }

                GapAttackPhase.PHASE_3_TRAP -> {
                    SingleConceptPhaseScreen(
                        mood = "BUGFOUND",
                        mascotDialog = "Watch out for this Common Interview Trap.",
                        label = "Common Interview Trap",
                        labelColor = if (theme.isZen) Color.White else VaultYellowDark,
                        body = drill.commonTrap,
                        ctaText = "Start Pattern Check",
                        onNext = { onPhaseChange(GapAttackPhase.PHASE_4_DRILL) }
                    )
                }

                GapAttackPhase.PHASE_4_DRILL -> {
                    var selectedIdx by remember { mutableStateOf<Int?>(null) }
                    var checked by remember { mutableStateOf(false) }
                    val drillMood = when {
                        checked && selectedIdx != null && drill.options[selectedIdx!!].third -> "CELEBRATE"
                        checked && selectedIdx != null -> "WORRY"
                        else -> "THINKING"
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            DuoNinjaMascot(
                                mood = drillMood,
                                dialogText = drill.drillQuestion
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            drill.options.forEachIndexed { idx, opt ->
                                val isSelected = selectedIdx == idx
                                val statusColor = if (checked && isSelected) {
                                    if (opt.third) theme.ascendAccent else theme.reflectAccent
                                } else null

                                DuoOptionCard(
                                    indexNumber = idx + 1,
                                    title = opt.first,
                                    description = opt.second,
                                    isSelected = isSelected,
                                    statusColor = statusColor,
                                    onClick = { if (!checked) selectedIdx = idx }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        Column {
                            if (checked && selectedIdx != null) {
                                val isCorrect = drill.options[selectedIdx!!].third
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isCorrect) theme.ascendAccent.copy(alpha = 0.15f)
                                            else theme.reflectAccent.copy(alpha = 0.15f)
                                        )
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text(
                                            if (isCorrect) "Cracked Pattern" else "Missed Pattern",
                                            color = if (isCorrect) theme.ascendAccent else theme.reflectAccent,
                                            style = HelveticaSubtitle
                                        )
                                        Text(drill.drillExplanation, color = theme.textPrimary, style = HelveticaBody)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            val p4Context = LocalContext.current
                            val p4View = LocalView.current
                            if (!checked) {
                                Duo3DButton(
                                    text = "Check Pattern",
                                    buttonColor = theme.reflectAccent,
                                    shadowColor = theme.reflectAccentDark,
                                    textColor = theme.onAccentText,
                                    enabled = selectedIdx != null,
                                    playTapFeedback = false,
                                    onClick = {
                                        checked = true
                                        val isRight = selectedIdx != null && drill.options[selectedIdx!!].third
                                        if (isRight) {
                                            DuoFeedback.playCorrect(p4Context, p4View)
                                        } else {
                                            DuoFeedback.playWrong(p4Context, p4View)
                                        }
                                    }
                                )
                            } else {
                                val isCorrect = drill.options[selectedIdx!!].third
                                Duo3DButton(
                                    text = if (isCorrect) "Continue to Patch Code" else "Try Again",
                                    buttonColor = if (isCorrect) theme.ascendAccent else theme.reflectAccent,
                                    shadowColor = if (isCorrect) theme.ascendAccentDark else theme.reflectAccentDark,
                                    textColor = theme.onAccentText,
                                    onClick = {
                                        if (isCorrect) {
                                            onPhaseChange(GapAttackPhase.PHASE_5_PATCH_CODE)
                                        } else {
                                            checked = false
                                            selectedIdx = null
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                GapAttackPhase.PHASE_5_PATCH_CODE -> {
                    var textFieldValue by remember { mutableStateOf(TextFieldValue("")) }
                    var feedback by remember { mutableStateOf<String?>(null) }
                    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                    val accessoryKeys = listOf("[]", "{}", "->", "==", "!=", "O(n)", "for ", "if ")

                    val speechLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        if (result.resultCode == Activity.RESULT_OK) {
                            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                            if (!spoken.isNullOrBlank()) {
                                val updated = if (textFieldValue.text.isBlank()) spoken else "${textFieldValue.text} $spoken"
                                textFieldValue = TextFieldValue(text = updated, selection = TextRange(updated.length))
                            }
                        }
                    }

                    val p5Context = LocalContext.current
                    val p5View = LocalView.current

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(PaddingValues(bottom = 80.dp))
                            .imePadding(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!isImeVisible) {
                                DuoNinjaMascot(
                                    mood = "TYPING",
                                    dialogText = drill.patchPrompt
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
                                    onValueChange = { textFieldValue = it },
                                    modifier = Modifier.fillMaxSize(),
                                    visualTransformation = remember(theme.reflectAccent) { ConceptHighlightTransformation(theme.reflectAccent) },
                                    placeholder = { Text("Draft your logic here...") },
                                    colors = duoCodeTextFieldColors(theme.reflectAccent)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Quick-fill hint chip
                            DuoTactileSurface(
                                accessibilityLabel = "Autofill hint",
                                onClick = {
                                    DuoFeedback.playTap(p5Context, p5View)
                                    textFieldValue = TextFieldValue(
                                        text = drill.patchHint,
                                        selection = TextRange(drill.patchHint.length)
                                    )
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(theme.surfaceHighlight)
                                        .border(1.dp, theme.border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Tap to autofill hint", color = theme.textSecondary, style = HelveticaSmall)
                                }
                            }

                            feedback?.let {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(it, color = if (theme.isZen) Color.White else VaultYellowDark, style = HelveticaSmall)
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 8.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DuoTactileSurface(
                                    accessibilityLabel = "Speak your logic",
                                    onClick = {
                                        DuoFeedback.playTap(p5Context, p5View)
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your logic...")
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
                                            .background(theme.reflectAccent)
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
                                            DuoFeedback.playTap(p5Context, p5View)
                                            val curText = textFieldValue.text
                                            val cursor = textFieldValue.selection.end.coerceIn(0, curText.length)
                                            val newText = curText.substring(0, cursor) + key + curText.substring(cursor)
                                            textFieldValue = TextFieldValue(text = newText, selection = TextRange(cursor + key.length))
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
                                text = "Patch Leak",
                                buttonColor = theme.reflectAccent,
                                shadowColor = theme.reflectAccentDark,
                                textColor = theme.onAccentText,
                                enabled = textFieldValue.text.isNotBlank(),
                                playTapFeedback = false,
                                onClick = {
                                    val lower = textFieldValue.text.lowercase()
                                    val hits = drill.patchKeywords.count { lower.contains(it) }
                                    if (hits >= 2 || textFieldValue.text.length > 15) {
                                        DuoFeedback.playCorrect(p5Context, p5View)
                                        onPhaseChange(GapAttackPhase.PHASE_COMPLETE)
                                    } else {
                                        DuoFeedback.playWrong(p5Context, p5View)
                                        feedback = "Hint: ${drill.patchHint}"
                                    }
                                }
                            )
                        }
                    }
                }

                GapAttackPhase.PHASE_COMPLETE -> {
                    DuoCelebrationStage(
                        mood = "CELEBRATE",
                        eyebrow = topicName.uppercase(),
                        headline = "Gap Patched!",
                        subheadline = "You turned a failure leak into clean Python 3.",
                        accentColor = theme.ascendAccent,
                        xpGain = 20,
                        secondaryStatLabel = "MASTERY",
                        secondaryStatValue = "+12%",
                        secondaryStatIcon = Icons.Filled.EmojiEvents,
                        secondaryStatColor = theme.ascendAccent,
                        primaryCtaText = "Finish & Return",
                        buttonColor = theme.ascendAccent,
                        shadowColor = theme.ascendAccentDark,
                        onPrimaryClick = onCompletePatch,
                        proofCardContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(theme.cardBackground)
                                    .border(2.dp, theme.ascendAccent, RoundedCornerShape(20.dp))
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Python 3", color = theme.ascendAccent, style = HelveticaSmall)
                                        Text("Verified Logic", color = theme.textMuted, style = HelveticaSmall)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = drill.pythonSnippet,
                                        color = theme.textPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    )
                }

                else -> {}
            }
            }
        }
    }
}

@Composable
fun SingleConceptPhaseScreen(
    mood: String = "FOCUS",
    mascotDialog: String,
    label: String,
    labelColor: Color,
    body: String,
    ctaText: String,
    onNext: () -> Unit
) {
    val theme = getAppThemeColors()
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            DuoNinjaMascot(
                mood = mood,
                dialogText = mascotDialog
            )
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, labelColor, RoundedCornerShape(20.dp))
                    .padding(22.dp)
            ) {
                Column {
                    Text(label, color = labelColor, style = HelveticaSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(body, color = theme.textPrimary, style = HelveticaSubtitle)
                }
            }
        }

        Duo3DButton(
            text = ctaText,
            buttonColor = theme.reflectAccent,
            shadowColor = theme.reflectAccentDark,
            textColor = theme.onAccentText,
            onClick = onNext
        )
    }
}
