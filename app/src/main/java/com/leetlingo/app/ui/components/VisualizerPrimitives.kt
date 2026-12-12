package com.leetlingo.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.data.model.ReelVisualSpec
import com.leetlingo.app.data.model.VisualBlockType
import com.leetlingo.app.data.model.VisualStep
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.theme.*
import kotlinx.coroutines.delay

/**
 * 1. Array / Pointer Strip: Animated L / R / mid pointers over cells.
 */
@Composable
fun ArrayPointerStrip(
    values: List<Int>,
    leftIdx: Int,
    rightIdx: Int,
    midIdx: Int? = null,
    accentColor: Color = AscendGreen
) {
    StringArrayPointerStrip(
        values = values.map { it.toString() },
        leftIdx = leftIdx,
        rightIdx = rightIdx,
        midIdx = midIdx,
        accentColor = accentColor
    )
}

@Composable
fun StringArrayPointerStrip(
    values: List<String>,
    leftIdx: Int,
    rightIdx: Int,
    midIdx: Int? = null,
    inspectedIdx: Int? = null,
    compact: Boolean = false,
    accentColor: Color = AscendGreen,
    onCellTap: ((Int) -> Unit)? = null
) {
    val theme = getAppThemeColors()
    val accent = if (theme.isZen) Color.White else accentColor
    val context = LocalContext.current
    val view = LocalView.current
    val cellSize = if (compact) 33.dp else 40.dp
    val spacing = if (compact) 5.dp else 6.dp
    val safeL = if (values.isNotEmpty()) leftIdx.coerceIn(0, values.lastIndex) else 0
    val safeR = if (values.isNotEmpty()) rightIdx.coerceIn(0, values.lastIndex) else 0
    val rangeStart = minOf(safeL, safeR)
    val rangeEnd = maxOf(safeL, safeR)

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        values.forEachIndexed { idx, v ->
            val isL = idx == safeL
            val isR = idx == safeR
            val isMid = idx == midIdx
            val isInspected = idx == inspectedIdx
            val isHighlighted = isL || isR || isMid || isInspected || idx in rangeStart..rangeEnd
            val bg by animateColorAsState(
                when {
                    isInspected && theme.isZen -> Color.White
                    isInspected -> accent.copy(alpha = 0.36f)
                    isHighlighted -> accent.copy(alpha = if (theme.isZen) 0.24f else 0.22f)
                    else -> theme.surfaceHighlight
                },
                tween(180),
                label = "cellBg"
            )
            val txtCol = if (isInspected && theme.isZen) Color.Black else theme.textPrimary
            val cellBorder = if (isL || isR || isMid || isInspected) accent else theme.border

            val cellContent: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(cellSize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(if (isInspected) 2.dp else 1.5.dp, cellBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = v,
                            color = txtCol,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val ptr = listOfNotNull(
                        if (isL) "L" else null,
                        if (isMid) "M" else null,
                        if (isR) "R" else null
                    ).joinToString("/")
                    Text(
                        text = if (ptr.isNotEmpty()) ptr else "$idx",
                        color = if (ptr.isNotEmpty()) accent else theme.textMuted.copy(alpha = 0.7f),
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = if (ptr.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            if (onCellTap != null) {
                DuoTactileSurface(
                    accessibilityLabel = "Array index $idx value $v",
                    onClick = {
                        DuoFeedback.playStepNote(context, idx, view)
                        onCellTap(idx)
                    }
                ) { cellContent() }
            } else {
                cellContent()
            }
        }
    }
}

/**
 * 2. Tree / Graph Node Canvas: Tap-to-traverse or animated BFS/DFS ripples.
 */
@Composable
fun TreeGraphNodeCanvas(
    nodes: List<String>,
    activeIndices: Set<Int>,
    accentColor: Color = AscendGreen,
    compact: Boolean = false,
    onNodeTap: (Int) -> Unit = {}
) {
    val theme = getAppThemeColors()
    val accent = if (theme.isZen) Color.White else accentColor
    val context = LocalContext.current
    val view = LocalView.current
    val nodeSize = if (compact) 36.dp else 44.dp

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        nodes.forEachIndexed { idx, label ->
            val isActive = idx in activeIndices
            val bg by animateColorAsState(if (isActive) accent else theme.surfaceHighlight, tween(180), label = "nodeBg")
            val activeText = if (accent.luminance() > 0.58f) Color.Black else Color.White
            DuoTactileSurface(
                accessibilityLabel = "Node $label",
                onClick = {
                    DuoFeedback.playStepNote(context, idx, view)
                    onNodeTap(idx)
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(nodeSize)
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.5.dp, if (isActive) accent else theme.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isActive) activeText else theme.textPrimary,
                        style = HelveticaSmall,
                        fontSize = if (compact) 11.5.sp else 13.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 3. Stack / Queue / Heap Tray: Real-time push/pop tray.
 */
@Composable
fun StackQueueHeapTray(
    items: List<Int>,
    label: String = "Stack",
    accentColor: Color = ReelBlue
) {
    StringStackQueueHeapTray(
        items = items.map { it.toString() },
        label = label,
        accentColor = accentColor
    )
}

@Composable
fun StringStackQueueHeapTray(
    items: List<String>,
    label: String = "Stack",
    compact: Boolean = false,
    accentColor: Color = ReelBlue
) {
    val theme = getAppThemeColors()
    val accent = if (theme.isZen) Color.White else accentColor
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = theme.textMuted, style = HelveticaSmall, fontSize = if (compact) 11.sp else 12.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .height(if (compact) 30.dp else 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.surfaceHighlight)
                        .border(1.dp, theme.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("empty", color = theme.textMuted, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            } else {
                items.forEach { v ->
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = if (compact) 32.dp else 38.dp)
                            .height(if (compact) 32.dp else 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = if (theme.isZen) 0.16f else 0.2f))
                            .border(1.5.dp, accent, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = v,
                            color = accent,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 4. DP Grid Visualizer: 1D/2D table where cells light up as dependencies are read.
 */
@Composable
fun DpGridVisualizer(
    dpValues: List<Int>,
    activeIndex: Int,
    accentColor: Color = AscendGreen
) {
    StringDpGridVisualizer(
        dpValues = dpValues.map { it.toString() },
        activeIndex = activeIndex,
        accentColor = accentColor
    )
}

@Composable
fun StringDpGridVisualizer(
    dpValues: List<String>,
    activeIndex: Int,
    inspectedIdx: Int? = null,
    compact: Boolean = false,
    accentColor: Color = AscendGreen,
    onCellTap: ((Int) -> Unit)? = null
) {
    val theme = getAppThemeColors()
    val accent = if (theme.isZen) Color.White else accentColor
    val activeText = if (accent.luminance() > 0.58f) Color.Black else Color.White
    val context = LocalContext.current
    val view = LocalView.current
    val boxSize = if (compact) 34.dp else 40.dp

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
    ) {
        dpValues.forEachIndexed { idx, v ->
            val isActive = idx == activeIndex || idx == inspectedIdx
            val bg by animateColorAsState(if (isActive) accent else theme.surfaceHighlight, tween(180), label = "dpBg")
            val cellView: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(boxSize)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(1.5.dp, if (isActive) accent else theme.border, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = v,
                            color = if (isActive) activeText else theme.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "dp[$idx]",
                        color = if (isActive) accent else theme.textMuted.copy(alpha = 0.7f),
                        fontSize = 9.5.sp
                    )
                }
            }
            if (onCellTap != null) {
                DuoTactileSurface(
                    accessibilityLabel = "DP cell $idx value $v",
                    onClick = {
                        DuoFeedback.playStepNote(context, idx, view)
                        onCellTap(idx)
                    }
                ) { cellView() }
            } else {
                cellView()
            }
        }
    }
}

/**
 * Interactive stage that composes our 4 building blocks dynamically from agent-generated ReelVisualSpec.
 * Works cleanly in compact mode inside Reel cards (bounded height, zero overflow)
 * and full interactive walkthrough mode in the Answer Visualization Screen.
 */
@Composable
fun InteractiveVisualBlockStage(
    spec: ReelVisualSpec,
    accentColor: Color,
    compact: Boolean = false,
    onStepChanged: ((stepIndex: Int, step: VisualStep) -> Unit)? = null,
    onDemoCompleted: (() -> Unit)? = null
) {
    if (spec.steps.isEmpty()) return

    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    val accent = if (theme.isZen) Color.White else accentColor

    var currentStepIdx by remember(spec) { mutableIntStateOf(0) }
    var isPlaying by remember(spec) { mutableStateOf(!compact && spec.steps.size > 1) }
    var hasFinishedDemo by remember(spec) { mutableStateOf(spec.steps.size <= 1) }
    var tappedIdx by remember(spec, currentStepIdx) { mutableStateOf<Int?>(null) }
    var interactiveHint by remember(spec) { mutableStateOf(spec.interactivePrompt) }

    LaunchedEffect(spec, currentStepIdx) {
        onStepChanged?.invoke(currentStepIdx, spec.steps[currentStepIdx])
        if (currentStepIdx >= spec.steps.lastIndex && !hasFinishedDemo) {
            hasFinishedDemo = true
            DuoFeedback.playStreakSparkle(context, view)
            onDemoCompleted?.invoke()
        }
    }

    LaunchedEffect(spec) {
        if (spec.steps.size <= 1) {
            onDemoCompleted?.invoke()
        }
    }

    LaunchedEffect(isPlaying, currentStepIdx, spec) {
        if (isPlaying && spec.steps.size > 1) {
            delay(1450)
            if (currentStepIdx < spec.steps.lastIndex) {
                currentStepIdx++
            } else {
                isPlaying = false
                if (!hasFinishedDemo) {
                    hasFinishedDemo = true
                    DuoFeedback.playStreakSparkle(context, view)
                    onDemoCompleted?.invoke()
                }
            }
        }
    }

    val step = spec.steps[currentStepIdx.coerceIn(0, spec.steps.lastIndex)]
    val stepBgColor = if (theme.isZen) Color.Black else theme.cardBackground

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 16.dp else 20.dp))
            .background(stepBgColor)
            .border(if (compact) 1.5.dp else 2.dp, accent.copy(alpha = if (theme.isZen) 1f else 0.55f), RoundedCornerShape(if (compact) 16.dp else 20.dp))
            .padding(if (compact) 10.dp else 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
            // Header row: Visual Title + Badge + Step count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spec.title,
                    color = theme.textPrimary,
                    style = HelveticaSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    step.badge?.let { badgeText ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (theme.isZen) Color.White else accent.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = if (theme.isZen) Color.Black else accent,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    if (spec.steps.size > 1) {
                        Text(
                            text = "${currentStepIdx + 1}/${spec.steps.size}",
                            color = theme.textMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Interactive Primitive Stage (one of our 4 core building blocks)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surfaceHighlight)
                    .border(1.dp, theme.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = if (compact) 8.dp else 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStepIdx,
                    transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                    label = "visualStepCanvas"
                ) { _ ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (spec.blockType) {
                            VisualBlockType.ARRAY_POINTERS -> {
                                StringArrayPointerStrip(
                                    values = step.array,
                                    leftIdx = step.leftIdx,
                                    rightIdx = step.rightIdx,
                                    midIdx = step.midIdx,
                                    inspectedIdx = tappedIdx,
                                    compact = compact,
                                    accentColor = accent,
                                    onCellTap = { idx ->
                                        tappedIdx = idx
                                        isPlaying = false
                                        val matchingStep = spec.steps.indexOfFirst {
                                            it.midIdx == idx || it.leftIdx == idx || it.rightIdx == idx
                                        }
                                        if (!compact && matchingStep >= 0 && matchingStep != currentStepIdx) {
                                            currentStepIdx = matchingStep
                                        } else {
                                            val cellVal = step.array.getOrNull(idx) ?: ""
                                            interactiveHint = "Cell [$idx] = $cellVal"
                                        }
                                    }
                                )
                                if (!compact && step.stackItems.isNotEmpty()) {
                                    StringStackQueueHeapTray(
                                        items = step.stackItems,
                                        label = step.stackLabel,
                                        compact = compact,
                                        accentColor = accent
                                    )
                                }
                            }

                            VisualBlockType.STACK_QUEUE -> {
                                if (!compact && step.array.isNotEmpty()) {
                                    StringArrayPointerStrip(
                                        values = step.array,
                                        leftIdx = step.leftIdx,
                                        rightIdx = step.leftIdx,
                                        inspectedIdx = tappedIdx,
                                        compact = compact,
                                        accentColor = accent,
                                        onCellTap = { idx ->
                                            tappedIdx = idx
                                            isPlaying = false
                                            val matchingStep = spec.steps.indexOfFirst { it.leftIdx == idx }
                                            if (matchingStep >= 0) currentStepIdx = matchingStep
                                        }
                                    )
                                }
                                StringStackQueueHeapTray(
                                    items = step.stackItems,
                                    label = step.stackLabel,
                                    compact = compact,
                                    accentColor = accent
                                )
                            }

                            VisualBlockType.DP_GRID -> {
                                StringDpGridVisualizer(
                                    dpValues = step.dpValues,
                                    activeIndex = step.activeIndex,
                                    inspectedIdx = tappedIdx,
                                    compact = compact,
                                    accentColor = accent,
                                    onCellTap = { idx ->
                                        tappedIdx = idx
                                        isPlaying = false
                                        val matchingStep = spec.steps.indexOfFirst { it.activeIndex == idx }
                                        if (matchingStep >= 0 && matchingStep != currentStepIdx) {
                                            currentStepIdx = matchingStep
                                        } else {
                                            val v = step.dpValues.getOrNull(idx) ?: ""
                                            interactiveHint = "dp[$idx] = $v"
                                        }
                                    }
                                )
                            }

                            VisualBlockType.TREE_GRAPH -> {
                                val mergedActive = if (tappedIdx != null) {
                                    step.activeIndices + setOf(tappedIdx!!)
                                } else {
                                    step.activeIndices
                                }
                                TreeGraphNodeCanvas(
                                    nodes = step.nodes,
                                    activeIndices = mergedActive,
                                    accentColor = accent,
                                    compact = compact,
                                    onNodeTap = { idx ->
                                        tappedIdx = idx
                                        isPlaying = false
                                        val matchingStep = spec.steps.indexOfFirst { idx in it.activeIndices }
                                        if (!compact && matchingStep >= 0 && matchingStep != currentStepIdx) {
                                            currentStepIdx = matchingStep
                                        } else {
                                            val lbl = step.nodes.getOrNull(idx) ?: ""
                                            interactiveHint = "Node $lbl selected"
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Caption + Interactive Controls
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.caption,
                        color = theme.textSecondary,
                        style = HelveticaSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (spec.steps.size > 1) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactStepIconButton(
                                icon = Icons.Filled.ChevronLeft,
                                enabled = currentStepIdx > 0,
                                contentDescription = "Previous step",
                                accent = accent
                            ) {
                                currentStepIdx = (currentStepIdx - 1).coerceAtLeast(0)
                            }
                            CompactStepIconButton(
                                icon = Icons.Filled.ChevronRight,
                                enabled = currentStepIdx < spec.steps.lastIndex,
                                contentDescription = "Next step",
                                accent = accent
                            ) {
                                currentStepIdx = (currentStepIdx + 1).coerceAtMost(spec.steps.lastIndex)
                            }
                        }
                    }
                }
            } else {
                // Full Answer Visualization controls + interactive touch prompt
                if (interactiveHint.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TouchApp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = interactiveHint,
                            color = theme.textMuted,
                            style = HelveticaSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Step progress dots + playback toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Interactive step pills
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        spec.steps.indices.forEach { idx ->
                            val isCurrent = idx == currentStepIdx
                            val isVisited = idx <= currentStepIdx
                            DuoTactileSurface(
                                accessibilityLabel = "Jump to step ${idx + 1}",
                                onClick = {
                                    isPlaying = false
                                    DuoFeedback.playStepNote(context, idx, view)
                                    currentStepIdx = idx
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(if (isCurrent) 24.dp else 12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when {
                                                isCurrent -> accent
                                                isVisited -> accent.copy(alpha = 0.45f)
                                                else -> theme.border
                                            }
                                        )
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CompactStepIconButton(
                            icon = Icons.Filled.ChevronLeft,
                            enabled = currentStepIdx > 0,
                            contentDescription = "Previous step",
                            accent = accent
                        ) {
                            isPlaying = false
                            currentStepIdx = (currentStepIdx - 1).coerceAtLeast(0)
                        }

                        val isAtEnd = currentStepIdx >= spec.steps.lastIndex
                        CompactStepIconButton(
                            icon = when {
                                isPlaying -> Icons.Filled.Pause
                                isAtEnd -> Icons.Filled.Replay
                                else -> Icons.Filled.PlayArrow
                            },
                            enabled = spec.steps.size > 1,
                            contentDescription = if (isPlaying) "Pause" else if (isAtEnd) "Replay" else "Play",
                            accent = accent,
                            highlighted = true
                        ) {
                            if (isPlaying) {
                                isPlaying = false
                            } else if (isAtEnd) {
                                currentStepIdx = 0
                                isPlaying = true
                            } else {
                                isPlaying = true
                            }
                        }

                        CompactStepIconButton(
                            icon = Icons.Filled.ChevronRight,
                            enabled = currentStepIdx < spec.steps.lastIndex,
                            contentDescription = "Next step",
                            accent = accent
                        ) {
                            isPlaying = false
                            currentStepIdx = (currentStepIdx + 1).coerceAtMost(spec.steps.lastIndex)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStepIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    contentDescription: String,
    accent: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    val bg = when {
        !enabled -> theme.disabledBg
        highlighted -> accent
        else -> theme.surfaceHighlight
    }
    val tint = when {
        !enabled -> theme.disabledText
        highlighted && accent.luminance() > 0.58f -> Color.Black
        highlighted -> Color.White
        else -> theme.textPrimary
    }
    DuoTactileSurface(
        enabled = enabled,
        accessibilityLabel = contentDescription,
        onClick = {
            DuoFeedback.playTap(context, view)
            onClick()
        }
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(1.dp, if (enabled) accent.copy(alpha = 0.5f) else theme.disabledShadow, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * 5. 5-Second Interactive Micro-Reel ("Spot the Bug" / "Time Complexity") with Zen monochrome & tactile SFX.
 */
@Composable
fun MicroReelCard(
    title: String,
    codeLines: List<String>,
    bugLineIndex: Int,
    explanation: String,
    onResolved: () -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    var tappedLine by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (theme.isZen) Color.White else theme.vaultAccent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "5-Sec Micro-Reel • Spot the Bug",
                    color = if (theme.isZen) Color.Black else theme.vaultAccent,
                    style = HelveticaSmall
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(title, color = theme.textPrimary, style = HelveticaTitle)
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, theme.border, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    codeLines.forEachIndexed { idx, line ->
                        val isTapped = tappedLine == idx
                        val isBug = idx == bugLineIndex
                        val targetBg = when {
                            theme.isZen && isTapped -> Color.White
                            isTapped && isBug -> theme.ascendAccent.copy(alpha = 0.22f)
                            isTapped && !isBug -> theme.reflectAccent.copy(alpha = 0.22f)
                            else -> Color.Transparent
                        }
                        val bg by animateColorAsState(targetBg, tween(160), label = "microLineBg")
                        val lineTextColor = if (theme.isZen && isTapped) Color.Black else theme.textPrimary
                        val borderMod = if (theme.isZen && isTapped) {
                            Modifier.border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                        } else Modifier

                        DuoTactileSurface(
                            accessibilityLabel = "Code line ${idx + 1}: $line",
                            onClick = {
                                tappedLine = idx
                                if (isBug) DuoFeedback.playCorrect(context, view)
                                else DuoFeedback.playWrong(context, view)
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .then(borderMod)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}  $line",
                                    color = lineTextColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            tappedLine?.let { idx ->
                val scale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "microFeedbackScale"
                )
                Spacer(modifier = Modifier.height(12.dp))
                val isBug = idx == bugLineIndex
                Text(
                    text = if (isBug) "Bug Spotted! $explanation" else "Not quite — look closer at the loop or condition.",
                    color = if (theme.isZen) Color.White else if (isBug) theme.ascendAccent else theme.reflectAccent,
                    style = HelveticaBody,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }

        Duo3DButton(
            text = "Continue",
            buttonColor = theme.reelAccent,
            shadowColor = theme.reelAccentDark,
            textColor = theme.onAccentText,
            enabled = tappedLine == bugLineIndex,
            onClick = onResolved
        )
    }
}
