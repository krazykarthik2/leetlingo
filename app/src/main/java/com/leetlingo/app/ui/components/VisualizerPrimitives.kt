package com.leetlingo.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.ui.theme.*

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
    val theme = getAppThemeColors()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEachIndexed { idx, v ->
            val isL = idx == leftIdx
            val isR = idx == rightIdx
            val isMid = idx == midIdx
            val isHighlighted = isL || isR || isMid || idx in leftIdx..rightIdx
            val bg by animateColorAsState(
                if (isHighlighted) accentColor.copy(alpha = 0.22f) else theme.surfaceHighlight,
                label = "cellBg"
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .border(1.5.dp, if (isL || isR || isMid) accentColor else theme.border, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$v", color = theme.textPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(2.dp))
                val ptr = listOfNotNull(
                    if (isL) "L" else null,
                    if (isMid) "M" else null,
                    if (isR) "R" else null
                ).joinToString("/")
                Text(ptr, color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    onNodeTap: (Int) -> Unit = {}
) {
    val theme = getAppThemeColors()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        nodes.forEachIndexed { idx, label ->
            val isActive = idx in activeIndices
            val bg by animateColorAsState(if (isActive) accentColor else theme.surfaceHighlight, label = "nodeBg")
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.5.dp, if (isActive) accentColor else theme.border, CircleShape)
                    .clickable { onNodeTap(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (isActive) Color.White else theme.textPrimary, style = HelveticaSmall)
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = getAppThemeColors().textMuted, style = HelveticaSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { v ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(1.5.dp, accentColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$v", color = accentColor, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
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
    val theme = getAppThemeColors()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        dpValues.forEachIndexed { idx, v ->
            val isActive = idx == activeIndex
            val bg by animateColorAsState(if (isActive) accentColor else theme.surfaceHighlight, label = "dpBg")
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .border(1.5.dp, if (isActive) accentColor else theme.border, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("$v", color = if (isActive) Color.White else theme.textPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 5. 5-Second Interactive Micro-Reel ("Spot the Bug" / "Time Complexity").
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
    var tappedLine by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(VaultYellow.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("5-Sec Micro-Reel • Spot the Bug", color = VaultYellowDark, style = HelveticaSmall)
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
                        val bg = when {
                            isTapped && isBug -> AscendGreen.copy(alpha = 0.2f)
                            isTapped && !isBug -> ReflectRed.copy(alpha = 0.2f)
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable { tappedLine = idx }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${idx + 1}  $line",
                                color = theme.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            tappedLine?.let { idx ->
                Spacer(modifier = Modifier.height(12.dp))
                val isBug = idx == bugLineIndex
                Text(
                    text = if (isBug) "Bug Spotted! $explanation" else "Not quite — look closer at the loop or condition.",
                    color = if (isBug) AscendGreen else ReflectRed,
                    style = HelveticaBody
                )
            }
        }

        Duo3DButton(
            text = "Continue",
            buttonColor = ReelBlue,
            shadowColor = ReelBlueDark,
            enabled = tappedLine == bugLineIndex,
            onClick = onResolved
        )
    }
}
