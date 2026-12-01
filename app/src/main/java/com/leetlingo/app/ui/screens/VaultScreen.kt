package com.leetlingo.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.data.model.MemoryState
import com.leetlingo.app.data.model.VaultItem
import com.leetlingo.app.ui.components.Duo3DButton
import com.leetlingo.app.ui.theme.*

@Composable
fun VaultScreen(
    vaultItems: List<VaultItem>,
    onLaunchLeetCode: (VaultItem) -> Unit,
    onReattemptL2: (VaultItem) -> Unit
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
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
            Text("Vault", color = VaultYellowDark, style = HelveticaTitle)
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Conquered",
                        tint = VaultYellowDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${vaultItems.size}", color = VaultYellowDark, style = HelveticaSubtitle)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Done on LeetCode",
                        tint = AscendGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "${vaultItems.count { it.memoryState == MemoryState.CONQUERED }}",
                        color = AscendGreen,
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
            buttonColor = ReelBlue,
            shadowColor = ReelBlueDark,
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) VaultYellow else theme.cardBackground)
                        .border(2.dp, if (isSelected) VaultYellowDark else theme.border, RoundedCornerShape(14.dp))
                        .clickable { selectedFilter = filter.uppercase() }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter,
                        color = if (isSelected) Color.White else theme.textSecondary,
                        style = HelveticaSmall
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Your vault is currently empty.\nMaster Katas in Reel mode to save them!",
                    color = theme.textMuted,
                    style = HelveticaSubtitle
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredItems) { item ->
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
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.problem.title, color = theme.textPrimary, style = HelveticaSubtitle)
                                val (statusText, statusCol) = when (item.memoryState) {
                                    MemoryState.FRESH -> "Fresh" to AscendGreen
                                    MemoryState.FADING -> "Fading" to VaultYellowDark
                                    MemoryState.COLD -> "Cold" to ReflectRed
                                    MemoryState.CONQUERED -> "Conquered" to ReelBlue
                                }
                                Text(statusText, color = statusCol, style = HelveticaSmall)
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Your verified pseudo:", color = theme.textMuted, style = HelveticaSmall)
                            Text(item.userPseudoCode, color = theme.textSecondary, style = HelveticaBody, maxLines = 2)

                            Spacer(modifier = Modifier.height(12.dp))

                            Duo3DButton(
                                text = "Code on LeetCode",
                                buttonColor = VaultYellow,
                                shadowColor = VaultYellowDark,
                                textColor = Color.White,
                                onClick = { onLaunchLeetCode(item) }
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            var queuedForLaptop by remember(item.problem.id) { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (queuedForLaptop) AscendGreen.copy(alpha = 0.15f) else theme.surfaceHighlight)
                                    .clickable { queuedForLaptop = true }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (queuedForLaptop) "Queued for Laptop" else "Send to Laptop",
                                    color = if (queuedForLaptop) AscendGreen else theme.textSecondary,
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
