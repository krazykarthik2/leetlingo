package com.leetlingo.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leetlingo.app.data.model.MemoryState
import com.leetlingo.app.data.model.VaultItem
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.components.DuoTactileSurface
import com.leetlingo.app.ui.theme.*

@Composable
fun VaultScreen(
    vaultItems: List<VaultItem>,
    onOpenOnLaptop: (VaultItem) -> Unit = {},
    onReattemptL2: (VaultItem) -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredItems = when (selectedFilter) {
        "FADING" -> vaultItems.filter { it.memoryState == MemoryState.FADING }
        "COLD" -> vaultItems.filter { it.memoryState == MemoryState.COLD }
        "CONQUERED" -> vaultItems.filter { it.memoryState == MemoryState.CONQUERED }
        else -> vaultItems
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Vault", color = theme.vaultAccent, style = HelveticaTitle)
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Conquered",
                        tint = theme.vaultAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${vaultItems.size}", color = theme.vaultAccent, style = HelveticaSubtitle)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Done on LeetCode",
                        tint = theme.ascendAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "${vaultItems.count { it.memoryState == MemoryState.CONQUERED }}",
                        color = theme.ascendAccent,
                        style = HelveticaSubtitle
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5-Minute Warmup CTA
        var showWarmupHint by remember { mutableStateOf(false) }
        Duo3DButton(
            text = "5-Minute Warmup (Coldest 3)",
            buttonColor = theme.reelAccent,
            shadowColor = theme.reelAccentDark,
            textColor = theme.onAccentText,
            onClick = {
                val coldest = vaultItems.firstOrNull { it.memoryState == MemoryState.COLD } ?: vaultItems.firstOrNull()
                if (coldest != null) {
                    onReattemptL2(coldest)
                } else {
                    showWarmupHint = true
                }
            }
        )
        if (showWarmupHint) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Solve at least 1 problem in Reels to unlock 5-Minute Warmup.",
                color = theme.textMuted,
                style = HelveticaSmall
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Fading", "Cold", "Conquered").forEach { filter ->
                val isSelected = selectedFilter.equals(filter, ignoreCase = true)
                val bgCol by animateColorAsState(
                    if (isSelected) theme.vaultAccent else theme.cardBackground,
                    tween(160),
                    label = "vaultChipBg"
                )
                val borderCol by animateColorAsState(
                    if (isSelected) theme.vaultAccentDark else theme.border,
                    tween(160),
                    label = "vaultChipBorder"
                )
                val chipTextColor = if (isSelected) {
                    if (bgCol.luminance() > 0.58f) Color.Black else Color.White
                } else {
                    theme.textSecondary
                }
                DuoTactileSurface(
                    accessibilityLabel = "Filter $filter",
                    onClick = {
                        DuoFeedback.playTap(context, view)
                        selectedFilter = filter.uppercase()
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgCol)
                            .border(2.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = filter,
                            color = chipTextColor,
                            style = HelveticaSmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = selectedFilter to filteredItems.size,
            transitionSpec = {
                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(130, easing = FastOutSlowInEasing))
            },
            label = "vaultFilterTransition"
        ) { (activeFilter, _) ->
            val itemsForFilter = when (activeFilter) {
                "FADING" -> vaultItems.filter { it.memoryState == MemoryState.FADING }
                "COLD" -> vaultItems.filter { it.memoryState == MemoryState.COLD }
                "CONQUERED" -> vaultItems.filter { it.memoryState == MemoryState.CONQUERED }
                else -> vaultItems
            }
            if (itemsForFilter.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Your vault is currently empty.\nMaster Katas in Reel mode to save them!",
                        color = theme.textMuted,
                        style = HelveticaSubtitle,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(itemsForFilter) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(theme.cardBackground)
                                .border(2.dp, theme.border, RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.problem.title,
                                        color = theme.textPrimary,
                                        style = HelveticaSubtitle,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val (statusText, statusCol) = when (item.memoryState) {
                                        MemoryState.FRESH -> "Fresh" to theme.ascendAccent
                                        MemoryState.FADING -> "Fading" to theme.vaultAccentDark
                                        MemoryState.COLD -> "Cold" to theme.reflectAccent
                                        MemoryState.CONQUERED -> "Conquered" to theme.reelAccent
                                    }
                                    Text(statusText, color = statusCol, style = HelveticaSmall)
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Your verified pseudo:", color = theme.textMuted, style = HelveticaSmall)
                                Text(item.userPseudoCode, color = theme.textSecondary, style = HelveticaBody, maxLines = 2)

                                Spacer(modifier = Modifier.height(14.dp))

                                // Secondary Action ON TOP: Share Problem with Share Icon
                                DuoTactileSurface(
                                    accessibilityLabel = "Share ${item.problem.title}",
                                    onClick = {
                                        DuoFeedback.playTap(context, view)
                                        val shareText = "LeetLingo Vault — ${item.problem.title}\n" +
                                            "https://leetcode.com/problems/${item.problem.leetCodeSlug}/"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Problem"))
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(theme.surfaceHighlight)
                                            .border(1.5.dp, theme.border, RoundedCornerShape(14.dp)),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = "Share Problem",
                                            tint = theme.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Share Problem",
                                            color = theme.textPrimary,
                                            style = HelveticaSmall
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Primary Action ON BOTTOM: Open in Laptop with Laptop Icon
                                var openedOnLaptop by remember(item.problem.id) { mutableStateOf(false) }
                                Duo3DButton(
                                    text = if (openedOnLaptop) "Opened in Laptop" else "Open in Laptop",
                                    buttonColor = if (openedOnLaptop) theme.ascendAccent else theme.vaultAccent,
                                    shadowColor = if (openedOnLaptop) theme.ascendAccentDark else theme.vaultAccentDark,
                                    textColor = if (openedOnLaptop) theme.onAccentText else theme.onVaultAccentText,
                                    playTapFeedback = false,
                                    leadingContent = {
                                        Icon(
                                            imageVector = if (openedOnLaptop) Icons.Filled.CheckCircle else Icons.Filled.LaptopMac,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    onClick = {
                                        if (!openedOnLaptop) {
                                            DuoFeedback.playToggle(context, true, view)
                                            onOpenOnLaptop(item)
                                            openedOnLaptop = true
                                        } else {
                                            DuoFeedback.playTap(context, view)
                                            onOpenOnLaptop(item)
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
