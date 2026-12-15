package com.eliyschool.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eliyschool.ui.sound.LocalSoundFx
import com.eliyschool.ui.sound.Sfx
import com.eliyschool.ui.theme.LocalKamerColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

fun Color.darker(factor: Float = 0.22f): Color =
    Color(red * (1f - factor), green * (1f - factor), blue * (1f - factor), alpha)

/**
 * Compact tactile button: a coloured face over a darker lip that sinks when pressed.
 * Default height is 44dp so it stays professional (no oversized buttons).
 */
@Composable
fun PushButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    clickSound: Boolean = true
) {
    val sound = LocalSoundFx.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val lip = 4.dp
    val offset by animateDpAsState(if (pressed && enabled) lip else 0.dp, spring(stiffness = 800f), label = "press")
    val face = if (enabled) color else MaterialTheme.colorScheme.surfaceVariant
    val lipColor = if (enabled) color.darker() else MaterialTheme.colorScheme.outline
    val fg = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .height(height + lip)
            .clickable(interactionSource = source, indication = null, enabled = enabled) {
                if (clickSound) sound?.play(Sfx.TAP, 0.5f)
                onClick()
            }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(12.dp))
                .background(lipColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = offset)
                .clip(RoundedCornerShape(12.dp))
                .background(face)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A small rounded pill with an icon and a value, e.g. a streak or XP counter. */
@Composable
fun StatPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
    container: Color = Color.Transparent,
    contentDescription: String? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Circular progress ring with content in the middle. */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    stroke: Dp = 4.dp,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable () -> Unit = {}
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "ring")
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val d = this.size.minDimension - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
            drawArc(color, -90f, 360f * animated, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Horizontal progress bar with a glossy highlight, used for lesson and quiz progress. */
@Composable
fun JuicyProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(450), label = "bar")
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (animated > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            ) {
                Box(
                    Modifier
                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                        .fillMaxWidth()
                        .height(height / 4)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}

/** Compact sub-page bar (48dp, no status bar padding: the app header above already handles it). */
@Composable
fun CompactTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    @Suppress("UNUSED_PARAMETER") colors: TopAppBarColors? = null
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navigationIcon()
            Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                ) { title() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

private data class Particle(val angle: Float, val speed: Float, val size: Float, val color: Color, val spin: Float, val round: Boolean)

/** One-shot confetti burst; a new [trigger] value fires it again. */
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val rng = Random(trigger * 31 + 7)
        val palette = listOf(
            Color(0xFF16A34A), Color(0xFF2563EB), Color(0xFFFACC15),
            Color(0xFFEF4444), Color(0xFFA855F7), Color(0xFFF97316), Color(0xFF06B6D4)
        )
        List(64) {
            Particle(
                angle = -160f + rng.nextFloat() * 140f,
                speed = 0.35f + rng.nextFloat() * 0.75f,
                size = 7f + rng.nextFloat() * 9f,
                color = palette[it % palette.size],
                spin = (rng.nextFloat() - 0.5f) * 900f,
                round = rng.nextFloat() < 0.3f
            )
        }
    }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1700, easing = FastOutSlowInEasing))
    }
    if (progress.value < 0.995f) {
        Canvas(modifier.fillMaxSize()) {
            val t = progress.value
            val origin = Offset(size.width / 2f, size.height * 0.42f)
            val reach = size.minDimension * 0.75f
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            particles.forEach { p ->
                val rad = Math.toRadians(p.angle.toDouble())
                val d = reach * p.speed * t
                val x = origin.x + (cos(rad) * d).toFloat()
                val y = origin.y + (sin(rad) * d).toFloat() + 900f * t * t
                if (p.round) {
                    drawCircle(p.color.copy(alpha = alpha), p.size / 2.4f, Offset(x, y))
                } else {
                    rotate(p.spin * t, Offset(x, y)) {
                        drawRect(p.color.copy(alpha = alpha), Offset(x - p.size / 2, y - p.size / 3), Size(p.size, p.size * 0.6f))
                    }
                }
            }
        }
    }
}

/** Slide-up answer feedback panel shown after the learner checks an answer. */
@Composable
fun AnswerFeedbackPanel(
    visible: Boolean,
    correct: Boolean,
    title: String,
    detail: String,
    buttonText: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalKamerColors.current
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        val accent = if (correct) extra.emeraldAccent else extra.coralAccent
        val bg = if (correct) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
        Surface(
            color = bg,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
                }
                if (detail.isNotBlank()) {
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PushButton(text = buttonText, onClick = onContinue, color = accent, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** What a celebration card shows: lesson finished, quiz passed, level up... */
data class Celebration(
    val id: Int,
    val title: String,
    val message: String,
    val xp: Int = 0,
    val positive: Boolean = true,
    val levelUp: Int? = null
)

/**
 * Full-screen celebration with confetti and sound. Plays applause/victory for good results and a
 * gentle "try again" tune otherwise.
 */
@Composable
fun CelebrationOverlay(
    celebration: Celebration?,
    onDismiss: () -> Unit,
    avatarIndex: Int
) {
    val sound = LocalSoundFx.current
    val extra = LocalKamerColors.current
    LaunchedEffect(celebration?.id) {
        val c = celebration ?: return@LaunchedEffect
        when {
            c.levelUp != null -> sound?.play(Sfx.LEVEL_UP)
            c.positive -> sound?.play(Sfx.VICTORY)
            else -> sound?.play(Sfx.DEFEAT)
        }
        if (c.positive) {
            kotlinx.coroutines.delay(350)
            sound?.play(Sfx.APPLAUSE, 0.7f)
        }
    }
    AnimatedVisibility(visible = celebration != null, enter = fadeIn(), exit = fadeOut()) {
        val c = celebration ?: return@AnimatedVisibility
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
            contentAlignment = Alignment.Center
        ) {
            if (c.positive) ConfettiBurst(trigger = c.id)
            val bounce = rememberInfiniteTransition(label = "celebBounce")
            val dy by bounce.animateFloat(-4f, 4f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy")
            val pop = remember(c.id) { Animatable(0.6f) }
            LaunchedEffect(c.id) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
            run {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .padding(24.dp)
                        .scale(pop.value)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LearnerAvatar(
                            avatarIndex = avatarIndex,
                            size = 72.dp,
                            ring = if (c.positive) extra.goldAccent else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.offset(y = dy.dp)
                        )
                        Text(
                            c.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            c.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        if (c.xp > 0) {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = extra.goldAccent, modifier = Modifier.size(18.dp))
                                Text("+${c.xp} XP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                        if (c.levelUp != null) {
                            Text(
                                "Level ${c.levelUp} reached!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        PushButton(
                            text = if (c.positive) "Continue" else "Try again later",
                            onClick = onDismiss,
                            color = if (c.positive) extra.emeraldAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/** Gently pulses its content to draw the eye to the next step. */
@Composable
fun Pulse(active: Boolean, content: @Composable () -> Unit) {
    if (!active) {
        content(); return
    }
    val inf = rememberInfiniteTransition(label = "pulse")
    val s by inf.animateFloat(1f, 1.06f, infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s")
    Box(Modifier.scale(s)) { content() }
}

/** Small circular count badge (e.g. unread messages). */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Box(
        modifier
            .size(if (count > 9) 20.dp else 16.dp)
            .clip(CircleShape)
            .background(Color(0xFFDC2626)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
