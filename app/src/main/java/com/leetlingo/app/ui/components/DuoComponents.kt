package com.leetlingo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leetlingo.app.ui.audio.DuoFeedback
import com.leetlingo.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Maps high-level screen moods onto the 54-state LeetLingo Kid RML EmotionMachine indices
 * defined in assets/mascot/scene.rml.
 */
fun moodToRmlEmotionId(mood: String): Int = when (mood.uppercase()) {
    "HAPPY" -> 1
    "THINKING" -> 2
    "SURPRISED" -> 3
    "SAD" -> 4
    "CRYING" -> 5
    "CELEBRATE" -> 7
    "TYPING" -> 8
    "YAWNING" -> 9
    "SLEEPY" -> 10
    "EXCITED" -> 11
    "CONFUSED" -> 12
    "LOVE" -> 13
    "NERVOUS" -> 14
    "PROUD" -> 15
    "SMIRK" -> 16
    "SHOCKED" -> 17
    "VIBING" -> 18
    "IDEA" -> 19
    "BORED" -> 20
    "CURIOUS" -> 21
    "GRATEFUL" -> 22
    "STRESSED" -> 23
    "CHEERING" -> 24
    "DAYDREAMING" -> 29
    "FOCUS", "FOCUSED" -> 30
    "SKEPTICAL" -> 31
    "AMAZED" -> 32
    "DIZZY" -> 33
    "SHY" -> 34
    "SINGING" -> 35
    "WORRY" -> 36
    "LEVELUP" -> 37
    "PONDERING" -> 38
    "VICTORY" -> 40
    "EXHAUSTED" -> 41
    "WINK" -> 46
    "CODEFLOW" -> 47
    "MINDBLOWN" -> 48
    "HEARTEYES" -> 49
    "FACEPALM" -> 50
    "SLEEPYNOD" -> 51
    "STREAKFIRE" -> 52
    "BUG", "BUGFOUND" -> 53
    else -> 0
}

/**
 * Buttery directional page push transition (right-to-left on forward, left-to-right on back).
 */
fun duoPushTransition(forward: Boolean = true): ContentTransform {
    val enterEasing = FastOutSlowInEasing
    return if (forward) {
        (slideInHorizontally(tween(240, easing = enterEasing)) { fullWidth -> fullWidth } +
            fadeIn(tween(180, easing = enterEasing))) togetherWith
            (slideOutHorizontally(tween(220, easing = enterEasing)) { fullWidth -> -fullWidth / 3 } +
                fadeOut(tween(160, easing = enterEasing)))
    } else {
        (slideInHorizontally(tween(240, easing = enterEasing)) { fullWidth -> -fullWidth / 2 } +
            fadeIn(tween(180, easing = enterEasing))) togetherWith
            (slideOutHorizontally(tween(220, easing = enterEasing)) { fullWidth -> fullWidth } +
                fadeOut(tween(160, easing = enterEasing)))
    }
}

/**
 * Tactile spring-scale wrapper for secondary buttons, filter pills, and icon actions.
 */
@Composable
fun DuoTactileSurface(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accessibilityLabel: String? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tactileScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (accessibilityLabel != null) {
                    Modifier.semantics {
                        role = Role.Button
                        contentDescription = accessibilityLabel
                    }
                } else Modifier
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        waitForUpOrCancellation()
                        pressed = false
                    }
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}

/**
 * Authentic Duolingo 3D Button with spring press physics, Zen disabled-gray handling, & WCAG contrast.
 */
@Composable
fun Duo3DButton(
    text: String,
    buttonColor: Color,
    shadowColor: Color,
    textColor: Color = Color.White,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    bottomDepth: Dp = 4.dp,
    enabled: Boolean = true,
    playTapFeedback: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val theme = getAppThemeColors()
    var isPressed by remember { mutableStateOf(false) }
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) bottomDepth else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "pressOffset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    val context = LocalContext.current
    val view = LocalView.current

    val activeFill = if (theme.isZen && buttonColor.luminance() < 0.15f) Color.White else buttonColor
    val activeShadow = if (theme.isZen && shadowColor.luminance() < 0.15f) Color(0xFFD0D0D0) else shadowColor
    val resolvedFill = if (enabled) activeFill else theme.disabledBg
    val resolvedShadow = if (enabled) activeShadow else theme.disabledShadow
    val resolvedTextColor = when {
        !enabled -> theme.disabledText
        resolvedFill.luminance() > 0.58f -> Color.Black
        else -> textColor
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp + bottomDepth)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics {
                role = Role.Button
                contentDescription = text
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        waitForUpOrCancellation()
                        isPressed = false
                    }
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (playTapFeedback) {
                    DuoFeedback.playTap(context, view)
                }
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .offset(y = bottomDepth)
                .clip(RoundedCornerShape(cornerRadius))
                .background(resolvedShadow)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .offset(y = pressOffset)
                .clip(RoundedCornerShape(cornerRadius))
                .background(resolvedFill),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (leadingContent != null) {
                    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides resolvedTextColor) {
                        leadingContent()
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = resolvedTextColor,
                    style = HelveticaButton,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Option card adapting to Dark/Light theme dynamically with tactile press feedback.
 */
@Composable
fun DuoOptionCard(
    indexNumber: Int,
    title: String,
    description: String,
    isSelected: Boolean,
    statusColor: Color? = null,
    onClick: () -> Unit
) {
    val theme = getAppThemeColors()
    val resolvedStatus = if (theme.isZen && statusColor != null) Color.White else statusColor
    val activeSelectionColor = if (theme.isZen) Color.White else theme.reelAccent
    val activeSelectionShadow = if (theme.isZen) Color(0xFFD0D0D0) else theme.reelAccentDark

    val targetBorder = resolvedStatus ?: if (isSelected) activeSelectionColor else theme.border
    val targetShadow = if (isSelected) (resolvedStatus ?: activeSelectionShadow) else theme.borderHighlight
    val targetBg = when {
        theme.isZen && isSelected -> Color(0xFF1A1A1A)
        isSelected && resolvedStatus == null -> activeSelectionColor.copy(alpha = 0.14f)
        resolvedStatus != null && isSelected -> resolvedStatus.copy(alpha = 0.14f)
        else -> theme.cardBackground
    }

    val borderColor by animateColorAsState(targetBorder, tween(160), label = "optBorder")
    val shadowColor by animateColorAsState(targetShadow, tween(160), label = "optShadow")
    val bgColor by animateColorAsState(targetBg, tween(160), label = "optBg")

    var isPressed by remember { mutableStateOf(false) }
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
        label = "optionPress"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.988f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "optionScale"
    )
    val cardHeight = if (description.isBlank()) 64.dp else 76.dp
    val context = LocalContext.current
    val view = LocalView.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight + 4.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics {
                role = Role.RadioButton
                contentDescription = "Option $indexNumber: $title. $description"
            }
            .pointerInput(Unit) {
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressed = true
                        waitForUpOrCancellation()
                        isPressed = false
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                DuoFeedback.playOptionSelect(context, view)
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .offset(y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(shadowColor)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .offset(y = pressOffset)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(2.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeBg = if (isSelected) borderColor else theme.surfaceHighlight
                val badgeTextCol = when {
                    isSelected && badgeBg.luminance() > 0.58f -> Color.Black
                    isSelected -> Color.White
                    else -> theme.textSecondary
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, borderColor, RoundedCornerShape(10.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$indexNumber",
                        color = badgeTextCol,
                        style = HelveticaSmall
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = title,
                        color = theme.textPrimary,
                        style = HelveticaSubtitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = description,
                            color = theme.textSecondary,
                            style = HelveticaSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Core Artisanal Hand-Inked LeetLingo Kid Canvas synchronized with the 54-state EmotionMachine.
 * Reusable at both compact dialog size (80.dp) and Celebration Hero size (118.dp).
 */
@Composable
fun LeetLingoKidAvatar(
    mood: String,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 2.dp
) {
    val theme = getAppThemeColors()
    val emotionId = remember(mood) { moodToRmlEmotionId(mood) }
    val popScale = remember { Animatable(0.92f) }
    LaunchedEffect(mood) {
        popScale.snapTo(0.86f)
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium)
        )
    }

    // Subtle natural eye blink every ~3.4s for liveliness
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(emotionId) {
        while (true) {
            delay(3300)
            isBlinking = true
            delay(115)
            isBlinking = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "kidAnim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "kidPhase"
    )

    val isJoyJump = emotionId in listOf(7, 24, 37, 40, 52, 11)
    val bobY = if (isJoyJump) {
        -abs(sin(phase.toDouble())).toFloat() * 3.5f
    } else {
        sin(phase.toDouble()).toFloat() * 1.5f
    }
    val kidPaper = if (theme.isZen) Color.White else Color(0xFFEDEDEC)
    val kidInk = if (theme.isZen) Color.Black else Color(0xFF141111)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(kidPaper)
            .border(borderWidth, kidInk, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = bobY.dp)
        ) {
            val w = this.size.width
            val h = this.size.height
            val ink = kidInk
            val inkSoft = if (theme.isZen) Color.Black else Color(0xFF413F40)
            val paper = kidPaper

            // Soft ground shadow
            drawOval(
                color = ink.copy(alpha = 0.10f),
                topLeft = Offset(w * 0.25f, h * 0.85f),
                size = Size(w * 0.5f, h * 0.055f)
            )

            // Ears
            drawCircle(paper, radius = w * 0.08f, center = Offset(w * 0.17f, h * 0.54f))
            drawCircle(ink, radius = w * 0.08f, center = Offset(w * 0.17f, h * 0.54f), style = Stroke(w * 0.032f))
            drawCircle(paper, radius = w * 0.08f, center = Offset(w * 0.83f, h * 0.54f))
            drawCircle(ink, radius = w * 0.08f, center = Offset(w * 0.83f, h * 0.54f), style = Stroke(w * 0.032f))

            // Headphones for Vibing (state 18)
            if (emotionId == 18) {
                val band = Path().apply {
                    moveTo(w * 0.15f, h * 0.54f)
                    cubicTo(w * 0.14f, h * 0.06f, w * 0.86f, h * 0.06f, w * 0.85f, h * 0.54f)
                }
                drawPath(band, color = ink, style = Stroke(width = w * 0.05f, cap = StrokeCap.Round))
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.08f, h * 0.45f),
                    size = Size(w * 0.10f, h * 0.19f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.82f, h * 0.45f),
                    size = Size(w * 0.10f, h * 0.19f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }

            // Face outline
            drawOval(
                color = paper,
                topLeft = Offset(w * 0.19f, h * 0.28f),
                size = Size(w * 0.62f, h * 0.50f)
            )
            drawOval(
                color = ink,
                topLeft = Offset(w * 0.19f, h * 0.28f),
                size = Size(w * 0.62f, h * 0.50f),
                style = Stroke(width = w * 0.042f)
            )

            // Cheek blush for happy / victory / love states
            if (emotionId in listOf(1, 7, 11, 13, 15, 18, 22, 24, 35, 40, 46, 49, 52)) {
                val blushColor = inkSoft.copy(alpha = 0.45f)
                for (i in 0..2) {
                    val ox = i * w * 0.022f
                    drawLine(blushColor, Offset(w * 0.25f + ox, h * 0.64f), Offset(w * 0.265f + ox, h * 0.675f), w * 0.015f, StrokeCap.Round)
                    drawLine(blushColor, Offset(w * 0.69f + ox, h * 0.64f), Offset(w * 0.705f + ox, h * 0.675f), w * 0.015f, StrokeCap.Round)
                }
            }

            // Spiky tousled hair
            val hair = Path().apply {
                moveTo(w * 0.17f, h * 0.45f)
                lineTo(w * 0.14f, h * 0.29f)
                lineTo(w * 0.25f, h * 0.26f)
                lineTo(w * 0.34f, h * 0.15f)
                lineTo(w * 0.46f, h * 0.19f)
                lineTo(w * 0.58f, h * 0.12f)
                lineTo(w * 0.69f, h * 0.21f)
                lineTo(w * 0.83f, h * 0.25f)
                lineTo(w * 0.80f, h * 0.44f)
                lineTo(w * 0.72f, h * 0.36f)
                lineTo(w * 0.59f, h * 0.39f)
                lineTo(w * 0.47f, h * 0.34f)
                lineTo(w * 0.33f, h * 0.38f)
                lineTo(w * 0.23f, h * 0.35f)
                close()
            }
            drawPath(hair, color = ink)

            // Glasses frames & bridge
            val lensStroke = Stroke(width = w * 0.048f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color = paper,
                topLeft = Offset(w * 0.22f, h * 0.46f),
                size = Size(w * 0.25f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.22f, h * 0.46f),
                size = Size(w * 0.25f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                style = lensStroke
            )
            drawRoundRect(
                color = paper,
                topLeft = Offset(w * 0.53f, h * 0.46f),
                size = Size(w * 0.25f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(w * 0.53f, h * 0.46f),
                size = Size(w * 0.25f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                style = lensStroke
            )
            drawLine(
                color = ink,
                start = Offset(w * 0.47f, h * 0.53f),
                end = Offset(w * 0.53f, h * 0.53f),
                strokeWidth = w * 0.045f,
                cap = StrokeCap.Round
            )

            // Subtle lens shine ONLY on Happy / Proud / Victory-like states
            val showJoyGleam = emotionId in listOf(1, 7, 15, 24, 37, 40, 52)
            if (showJoyGleam) {
                val gleamColor = Color.White.copy(alpha = 0.55f)
                drawLine(gleamColor, Offset(w * 0.27f, h * 0.61f), Offset(w * 0.36f, h * 0.49f), w * 0.03f, StrokeCap.Round)
                drawLine(gleamColor, Offset(w * 0.58f, h * 0.61f), Offset(w * 0.67f, h * 0.49f), w * 0.03f, StrokeCap.Round)
            }

            // Eyes driven strictly by RML Emotion ID
            val isHappyArc = emotionId in listOf(1, 7, 13, 15, 18, 22, 24, 35, 40)
            val isStarEyes = emotionId in listOf(11, 32, 37, 52)
            val isWince = emotionId in listOf(5, 23, 50)
            val eyeStroke = Stroke(width = w * 0.036f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (isHappyArc) {
                val leftArc = Path().apply {
                    moveTo(w * 0.28f, h * 0.57f)
                    quadraticTo(w * 0.345f, h * 0.49f, w * 0.41f, h * 0.57f)
                }
                val rightArc = Path().apply {
                    moveTo(w * 0.59f, h * 0.57f)
                    quadraticTo(w * 0.655f, h * 0.49f, w * 0.72f, h * 0.57f)
                }
                drawPath(leftArc, color = ink, style = eyeStroke)
                drawPath(rightArc, color = ink, style = eyeStroke)
            } else if (isStarEyes) {
                listOf(w * 0.345f, w * 0.655f).forEach { ecx ->
                    drawCircle(ink, radius = w * 0.048f, center = Offset(ecx, h * 0.55f))
                    // Sharp inner 4-point paper sparkle
                    val star = Path().apply {
                        moveTo(ecx, h * 0.515f)
                        lineTo(ecx + w * 0.012f, h * 0.54f)
                        lineTo(ecx + w * 0.035f, h * 0.55f)
                        lineTo(ecx + w * 0.012f, h * 0.56f)
                        lineTo(ecx, h * 0.585f)
                        lineTo(ecx - w * 0.012f, h * 0.56f)
                        lineTo(ecx - w * 0.035f, h * 0.55f)
                        lineTo(ecx - w * 0.012f, h * 0.54f)
                        close()
                    }
                    drawPath(star, color = paper)
                }
            } else if (isWince) {
                val lw = Path().apply {
                    moveTo(w * 0.29f, h * 0.51f); lineTo(w * 0.39f, h * 0.55f); lineTo(w * 0.29f, h * 0.59f)
                }
                val rw = Path().apply {
                    moveTo(w * 0.71f, h * 0.51f); lineTo(w * 0.61f, h * 0.55f); lineTo(w * 0.71f, h * 0.59f)
                }
                drawPath(lw, color = ink, style = eyeStroke)
                drawPath(rw, color = ink, style = eyeStroke)
            } else if (isBlinking) {
                drawLine(ink, Offset(w * 0.285f, h * 0.55f), Offset(w * 0.405f, h * 0.55f), w * 0.036f, StrokeCap.Round)
                drawLine(ink, Offset(w * 0.595f, h * 0.55f), Offset(w * 0.715f, h * 0.55f), w * 0.036f, StrokeCap.Round)
            } else {
                val gazeShiftX = if (emotionId == 2 || emotionId == 38) w * 0.02f else 0f
                val gazeShiftY = if (emotionId == 2) -h * 0.012f else 0f
                drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.345f + gazeShiftX, h * 0.55f + gazeShiftY))
                drawCircle(ink, radius = w * 0.044f, center = Offset(w * 0.655f + gazeShiftX, h * 0.55f + gazeShiftY))
                drawCircle(paper, radius = w * 0.013f, center = Offset(w * 0.332f + gazeShiftX, h * 0.536f + gazeShiftY))
                drawCircle(paper, radius = w * 0.013f, center = Offset(w * 0.642f + gazeShiftX, h * 0.536f + gazeShiftY))
            }

            // Nose & expressive mouth
            drawCircle(ink, radius = w * 0.014f, center = Offset(w * 0.50f, h * 0.625f))
            if (emotionId in listOf(7, 11, 24, 37, 40, 52)) {
                // Big celebratory grin with clean paper teeth highlight
                val grin = Path().apply {
                    moveTo(w * 0.42f, h * 0.675f)
                    quadraticTo(w * 0.50f, h * 0.695f, w * 0.58f, h * 0.675f)
                    cubicTo(w * 0.58f, h * 0.76f, w * 0.42f, h * 0.76f, w * 0.42f, h * 0.675f)
                    close()
                }
                drawPath(grin, color = ink)
                val teeth = Path().apply {
                    moveTo(w * 0.445f, h * 0.684f)
                    quadraticTo(w * 0.50f, h * 0.698f, w * 0.555f, h * 0.684f)
                    lineTo(w * 0.54f, h * 0.706f)
                    lineTo(w * 0.46f, h * 0.706f)
                    close()
                }
                drawPath(teeth, color = paper)
            } else {
                val mouth = Path().apply {
                    if (isHappyArc || emotionId in listOf(1, 15, 19, 47)) {
                        moveTo(w * 0.43f, h * 0.68f)
                        quadraticTo(w * 0.50f, h * 0.74f, w * 0.57f, h * 0.68f)
                    } else if (isWince || emotionId == 53) {
                        moveTo(w * 0.44f, h * 0.70f)
                        quadraticTo(w * 0.50f, h * 0.66f, w * 0.56f, h * 0.70f)
                    } else {
                        moveTo(w * 0.45f, h * 0.695f)
                        lineTo(w * 0.55f, h * 0.695f)
                    }
                }
                drawPath(mouth, color = ink, style = Stroke(width = w * 0.032f, cap = StrokeCap.Round))
            }

            // Floating mini props around Kid (celebration stars, thinking bubbles, streak flame)
            when (emotionId) {
                7, 24, 40 -> {
                    val pulse = 0.85f + 0.2f * sin(phase * 2.0).toFloat()
                    listOf(
                        Offset(w * 0.14f, h * 0.16f),
                        Offset(w * 0.86f, h * 0.14f)
                    ).forEach { c ->
                        val r = w * 0.055f * pulse
                        val star = Path().apply {
                            moveTo(c.x, c.y - r)
                            lineTo(c.x + r * 0.3f, c.y - r * 0.3f)
                            lineTo(c.x + r, c.y)
                            lineTo(c.x + r * 0.3f, c.y + r * 0.3f)
                            lineTo(c.x, c.y + r)
                            lineTo(c.x - r * 0.3f, c.y + r * 0.3f)
                            lineTo(c.x - r, c.y)
                            lineTo(c.x - r * 0.3f, c.y - r * 0.3f)
                            close()
                        }
                        drawPath(star, color = ink)
                    }
                }
                2, 38 -> {
                    drawCircle(paper, radius = w * 0.03f, center = Offset(w * 0.82f, h * 0.22f))
                    drawCircle(ink, radius = w * 0.03f, center = Offset(w * 0.82f, h * 0.22f), style = Stroke(w * 0.018f))
                    drawCircle(paper, radius = w * 0.048f, center = Offset(w * 0.89f, h * 0.13f))
                    drawCircle(ink, radius = w * 0.048f, center = Offset(w * 0.89f, h * 0.13f), style = Stroke(w * 0.02f))
                }
                37, 52 -> {
                    drawLine(ink, Offset(w * 0.85f, h * 0.22f), Offset(w * 0.89f, h * 0.14f), w * 0.026f, StrokeCap.Round)
                    drawLine(ink, Offset(w * 0.89f, h * 0.14f), Offset(w * 0.93f, h * 0.22f), w * 0.026f, StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Artisanal Hand-Inked LeetLingo Kid Mascot with optional dialog speech bubble.
 */
@Composable
fun DuoNinjaMascot(
    modifier: Modifier = Modifier,
    mood: String = "HAPPY",
    dialogText: String? = null,
    compact: Boolean = false
) {
    val theme = getAppThemeColors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "LeetLingo Kid Mascot feeling $mood. ${dialogText ?: ""}"
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        LeetLingoKidAvatar(
            mood = mood,
            size = if (compact) 58.dp else 78.dp,
            cornerRadius = if (compact) 14.dp else 18.dp,
            borderWidth = 2.dp
        )

        Spacer(modifier = Modifier.width(if (compact) 10.dp else 12.dp))

        dialogText?.let {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(if (compact) 14.dp else 18.dp))
                    .background(theme.cardBackground)
                    .border(2.dp, theme.border, RoundedCornerShape(if (compact) 14.dp else 18.dp))
                    .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp)
            ) {
                Text(
                    text = it,
                    color = theme.textPrimary,
                    style = if (compact) HelveticaSmall else HelveticaBody,
                    maxLines = if (compact) 3 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val distFrac: Float,
    val sizeDp: Float,
    val color: Color,
    val spinDeg: Float,
    val isRibbon: Boolean
)

/**
 * Fast, punchy 950ms Duolingo celebration burst overlay (party poppers, confetti, ribbons)
 * that plays once on entry without cluttering the screen or delaying navigation.
 */
@Composable
fun DuoCelebrationBurstOverlay(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val theme = getAppThemeColors()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    val particles = remember(accentColor, theme.isZen) {
        val palette = if (theme.isZen) {
            listOf(Color.White, Color.White, Color(0xFF141111))
        } else {
            listOf(accentColor, VaultYellow, ReelBlue, AscendGreen, ReflectRed, Color(0xFF141111))
        }
        List(26) { i ->
            val deg = -165f + (i / 25f) * 150f + ((i % 3) - 1) * 8f
            val rad = (deg * PI / 180.0).toFloat()
            ConfettiParticle(
                angleRad = rad,
                distFrac = 0.28f + (i % 5) * 0.13f,
                sizeDp = 6f + (i % 4) * 2.5f,
                color = palette[i % palette.size],
                spinDeg = (if (i % 2 == 0) 1f else -1f) * (120f + i * 18f),
                isRibbon = i % 3 == 0
            )
        }
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.26f
        val maxRadius = size.minDimension * 0.58f
        val alpha = if (p < 0.7f) 1f else (1f - (p - 0.7f) / 0.3f).coerceIn(0f, 1f)
        val gravity = p * p * size.height * 0.14f

        particles.forEach { pt ->
            val r = pt.distFrac * maxRadius * p
            val x = cx + cos(pt.angleRad) * r
            val y = cy + sin(pt.angleRad) * r + gravity
            val sz = pt.sizeDp.dp.toPx() * (0.8f + (1f - p) * 0.35f)
            val col = pt.color.copy(alpha = alpha)

            rotate(degrees = pt.spinDeg * p, pivot = Offset(x, y)) {
                if (pt.isRibbon) {
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x - sz * 0.9f, y - sz * 0.28f),
                        size = Size(sz * 1.8f, sz * 0.56f),
                        cornerRadius = CornerRadius(sz * 0.2f, sz * 0.2f)
                    )
                } else {
                    drawCircle(
                        color = col,
                        radius = sz * 0.48f,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

/**
 * Single-focus Duolingo-style Celebration Stage shared by Reel Win, Ascend Complete, and Reflect Gap Patched.
 * Snappy staggered entrance (< 320ms), celebratory Kid Hero, animated XP/Streak counters, and ONE primary 3D CTA.
 */
@Composable
fun DuoCelebrationStage(
    mood: String = "VICTORY",
    eyebrow: String,
    headline: String,
    subheadline: String,
    accentColor: Color,
    xpGain: Int,
    secondaryStatLabel: String,
    secondaryStatValue: String,
    secondaryStatIcon: ImageVector = Icons.Filled.LocalFireDepartment,
    secondaryStatColor: Color = VaultYellowDark,
    primaryCtaText: String,
    buttonColor: Color,
    shadowColor: Color,
    onPrimaryClick: () -> Unit,
    proofCardContent: @Composable (() -> Unit)? = null
) {
    val theme = getAppThemeColors()
    val context = LocalContext.current
    val view = LocalView.current
    var revealStep by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        DuoFeedback.playCelebration(context, view)
        revealStep = 1
        delay(80)
        revealStep = 2
        delay(80)
        revealStep = 3
    }

    val animatedXp by animateIntAsState(
        targetValue = if (revealStep >= 2) xpGain else 0,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "xpCount"
    )

    val accentResolved = if (theme.isZen) Color.White else accentColor
    val secondaryResolved = if (theme.isZen) Color.White else secondaryStatColor
    val xpResolved = if (theme.isZen) Color.White else VaultYellowDark

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Centered Hero Celebration Kid
                AnimatedVisibility(
                    visible = revealStep >= 1,
                    enter = scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(160))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (theme.isZen) Color.White else accentResolved.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                eyebrow,
                                color = if (theme.isZen) Color.Black else accentResolved,
                                style = HelveticaSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LeetLingoKidAvatar(
                            mood = mood,
                            size = 112.dp,
                            cornerRadius = 26.dp,
                            borderWidth = 3.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hero Headline + Subheadline
                AnimatedVisibility(
                    visible = revealStep >= 2,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { 18 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = headline,
                            color = accentResolved,
                            style = HelveticaHero,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subheadline,
                            color = theme.textSecondary,
                            style = HelveticaBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Duolingo Maximalist 3D-Bordered Stat Pair (XP + Secondary Stat)
                AnimatedVisibility(
                    visible = revealStep >= 2,
                    enter = fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.9f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CelebrationStatTile(
                            label = "TOTAL XP",
                            value = "+$animatedXp XP",
                            icon = Icons.Filled.Bolt,
                            accent = xpResolved,
                            modifier = Modifier.weight(1f)
                        )
                        CelebrationStatTile(
                            label = secondaryStatLabel,
                            value = secondaryStatValue,
                            icon = secondaryStatIcon,
                            accent = secondaryResolved,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (proofCardContent != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AnimatedVisibility(
                        visible = revealStep >= 3,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { 20 },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        proofCardContent()
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Single Focus Chunky 3D CTA
            Duo3DButton(
                text = primaryCtaText,
                buttonColor = if (theme.isZen) Color.White else buttonColor,
                shadowColor = if (theme.isZen) Color(0xFFD0D0D0) else shadowColor,
                textColor = if (theme.isZen) Color.Black else Color.White,
                onClick = onPrimaryClick
            )
        }

        // Fast celebratory confetti burst over hero
        DuoCelebrationBurstOverlay(accentColor = accentResolved)
    }
}

@Composable
private fun CelebrationStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val theme = getAppThemeColors()
    val headerTextColor = if (accent.luminance() > 0.58f) Color.Black else Color.White
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(theme.cardBackground)
            .border(2.dp, accent, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = headerTextColor,
                    style = HelveticaSmall,
                    fontSize = 11.sp
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = value,
                    color = accent,
                    style = HelveticaSubtitle,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
