package com.eliyschool.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One learner portrait, drawn with shapes so it stays sharp at any size and adds nothing to the APK. */
data class AvatarStyle(
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val skin: Color,
    val hair: Color,
    val shirt: Color,
    val accent: Color,
    val hairKind: Int,
    val glasses: Boolean = false
)

val avatarCatalog = listOf(
    AvatarStyle("Amina", Color(0xFF5BC0F8), Color(0xFF1D6FE8), Color(0xFF8D5524), Color(0xFF1F1824), Color(0xFF10B968), Color(0xFFFFC800), 0),
    AvatarStyle("Tanyi", Color(0xFF3FE09A), Color(0xFF0A9955), Color(0xFF6B3E1C), Color(0xFF17161C), Color(0xFF1CB0F6), Color(0xFFFFC800), 1, glasses = true),
    AvatarStyle("Mireille", Color(0xFFFFC233), Color(0xFFFF8A00), Color(0xFFC68642), Color(0xFF2A1B1E), Color(0xFF9B51E0), Color(0xFFFF4B4B), 2),
    AvatarStyle("Kofi", Color(0xFFB57BFF), Color(0xFF5836C9), Color(0xFF7A441F), Color(0xFF181822), Color(0xFFFF9600), Color(0xFF1CB0F6), 3),
    AvatarStyle("Chloe", Color(0xFFFF7E9C), Color(0xFFE11D48), Color(0xFFF1C27D), Color(0xFF4A2511), Color(0xFF00C2B2), Color(0xFFFFD426), 4, glasses = true),
    AvatarStyle("Samuel", Color(0xFF22DCC4), Color(0xFF0284C7), Color(0xFFA46331), Color(0xFF1D1824), Color(0xFFFF4B4B), Color(0xFFFFC800), 5),
    AvatarStyle("Nadine", Color(0xFF7D80F5), Color(0xFF3730A3), Color(0xFF5E3418), Color(0xFF14131B), Color(0xFFFFC800), Color(0xFF2EE88A), 6, glasses = true),
    AvatarStyle("Yannick", Color(0xFFFFA733), Color(0xFFE04819), Color(0xFFD89A60), Color(0xFF231B1C), Color(0xFF5865F2), Color(0xFF2EE88A), 7),
    AvatarStyle("Fatima", Color(0xFF8BE3C9), Color(0xFF0F8A6B), Color(0xFFB0703A), Color(0xFF14131B), Color(0xFFEF4444), Color(0xFF7C3AED), 8),
    AvatarStyle("Ngozi", Color(0xFFFFB4C8), Color(0xFFDB2777), Color(0xFF7A441F), Color(0xFF1A1418), Color(0xFF0EA5E9), Color(0xFFFFD426), 9),
    AvatarStyle("Junior", Color(0xFF9AD0FF), Color(0xFF2563EB), Color(0xFF5E3418), Color(0xFF111111), Color(0xFF111827), Color(0xFFFFC800), 10),
    AvatarStyle("Brenda", Color(0xFFFFD98A), Color(0xFFF59E0B), Color(0xFFE0AC69), Color(0xFF3B2314), Color(0xFF16A34A), Color(0xFFFFFFFF), 11, glasses = true)
)

@Composable
fun LearnerAvatar(
    avatarIndex: Int,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
    ring: Color? = null
) {
    val style = avatarCatalog[avatarIndex.mod(avatarCatalog.size)]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(style.bgTop, style.bgBottom)))
            .semantics { contentDescription = "Avatar ${style.label}" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawPortrait(style) }
        if (ring != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(ring, radius = this.size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawPortrait(s: AvatarStyle) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val ink = Color(0xFF1A1420)

    // Shoulders and collar
    drawCircle(s.shirt, radius = w * 0.42f, center = Offset(cx, h * 1.0f))
    drawArc(
        color = s.accent, startAngle = 200f, sweepAngle = 140f, useCenter = false,
        topLeft = Offset(cx - w * 0.16f, h * 0.68f), size = Size(w * 0.32f, h * 0.2f),
        style = Stroke(width = w * 0.05f, cap = StrokeCap.Round)
    )
    // Neck
    drawRoundRect(
        color = s.skin, topLeft = Offset(cx - w * 0.085f, h * 0.6f), size = Size(w * 0.17f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.05f)
    )

    val faceR = w * 0.235f
    val face = Offset(cx, h * 0.45f)

    // Hair that sits behind the head
    when (s.hairKind) {
        0 -> {
            drawCircle(s.hair, radius = w * 0.13f, center = Offset(cx - w * 0.24f, h * 0.24f))
            drawCircle(s.hair, radius = w * 0.13f, center = Offset(cx + w * 0.24f, h * 0.24f))
        }
        4 -> drawCircle(s.hair, radius = w * 0.3f, center = Offset(cx, h * 0.46f))
        6 -> drawRoundRect(
            s.hair, topLeft = Offset(cx - w * 0.29f, h * 0.3f), size = Size(w * 0.58f, h * 0.5f),
            cornerRadius = CornerRadius(w * 0.2f)
        )
        8 -> { // head wrap / hijab framing the face
            drawCircle(s.accent, radius = w * 0.31f, center = Offset(cx, h * 0.47f))
            drawRoundRect(
                s.accent, topLeft = Offset(cx - w * 0.31f, h * 0.47f), size = Size(w * 0.62f, h * 0.3f),
                cornerRadius = CornerRadius(w * 0.1f)
            )
        }
        9 -> drawCircle(s.hair, radius = w * 0.31f, center = Offset(cx, h * 0.4f)) // full afro
        11 -> drawCircle(s.hair, radius = w * 0.11f, center = Offset(cx + w * 0.28f, h * 0.36f)) // ponytail
    }

    // Ears and face
    if (s.hairKind != 8) {
        drawCircle(s.skin, radius = w * 0.06f, center = Offset(cx - w * 0.235f, h * 0.47f))
        drawCircle(s.skin, radius = w * 0.06f, center = Offset(cx + w * 0.235f, h * 0.47f))
    }
    drawCircle(s.skin, radius = faceR, center = face)

    // Hair on top / headwear
    when (s.hairKind) {
        0 -> drawArc(s.hair, 190f, 160f, true, Offset(cx - faceR, face.y - faceR * 1.05f), Size(faceR * 2, faceR * 1.15f))
        1 -> drawRoundRect(
            s.hair, topLeft = Offset(cx - w * 0.2f, h * 0.13f), size = Size(w * 0.4f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        2 -> {
            drawCircle(s.hair, radius = w * 0.17f, center = Offset(cx, h * 0.2f))
            drawArc(s.hair, 185f, 170f, true, Offset(cx - faceR, face.y - faceR * 1.05f), Size(faceR * 2, faceR * 1.05f))
            drawCircle(s.accent, radius = w * 0.05f, center = Offset(cx + w * 0.13f, h * 0.24f))
        }
        3 -> {
            drawArc(s.accent, 180f, 180f, true, Offset(cx - faceR * 1.06f, face.y - faceR * 1.15f), Size(faceR * 2.12f, faceR * 1.35f))
            drawRoundRect(
                s.accent.copy(alpha = 0.85f), topLeft = Offset(cx - w * 0.03f, h * 0.27f), size = Size(w * 0.3f, h * 0.06f),
                cornerRadius = CornerRadius(w * 0.03f)
            )
        }
        4 -> {
            drawArc(s.hair, 180f, 180f, true, Offset(cx - faceR * 1.05f, face.y - faceR * 1.06f), Size(faceR * 2.1f, faceR))
            drawCircle(s.accent, radius = w * 0.04f, center = Offset(cx - w * 0.15f, h * 0.28f))
        }
        5 -> {
            for (dx in listOf(-0.14f, -0.05f, 0.05f, 0.14f)) drawCircle(s.hair, w * 0.085f, Offset(cx + w * dx, h * 0.23f))
            drawLine(s.accent, Offset(cx - faceR * 0.9f, h * 0.29f), Offset(cx + faceR * 0.9f, h * 0.29f), w * 0.04f, StrokeCap.Round)
        }
        6 -> {
            drawArc(s.hair, 185f, 170f, true, Offset(cx - faceR * 1.04f, face.y - faceR * 1.06f), Size(faceR * 2.08f, faceR * 1.05f))
            drawLine(s.accent, Offset(cx - faceR * 0.92f, h * 0.3f), Offset(cx + faceR * 0.92f, h * 0.3f), w * 0.04f, StrokeCap.Round)
        }
        7 -> {
            for (dx in listOf(-0.12f, 0f, 0.12f)) drawCircle(s.hair, w * 0.09f, Offset(cx + w * dx, h * 0.23f))
            drawArc(s.accent, 185f, 170f, false, Offset(cx - w * 0.28f, h * 0.16f), Size(w * 0.56f, h * 0.5f), style = Stroke(w * 0.04f, cap = StrokeCap.Round))
            drawCircle(s.accent, w * 0.06f, Offset(cx - w * 0.27f, h * 0.45f))
            drawCircle(s.accent, w * 0.06f, Offset(cx + w * 0.27f, h * 0.45f))
        }
        8 -> drawArc(s.accent, 180f, 180f, true, Offset(cx - faceR * 1.12f, face.y - faceR * 1.2f), Size(faceR * 2.24f, faceR * 1.2f))
        9 -> drawArc(s.hair, 185f, 170f, true, Offset(cx - faceR, face.y - faceR * 1.02f), Size(faceR * 2, faceR * 0.95f))
        10 -> { // graduation cap
            drawArc(s.hair, 185f, 170f, true, Offset(cx - faceR, face.y - faceR * 1.02f), Size(faceR * 2, faceR * 0.9f))
            val board = Path().apply {
                moveTo(cx, h * 0.08f); lineTo(cx + w * 0.3f, h * 0.17f); lineTo(cx, h * 0.26f); lineTo(cx - w * 0.3f, h * 0.17f); close()
            }
            drawPath(board, ink)
            drawRect(ink, topLeft = Offset(cx - w * 0.15f, h * 0.18f), size = Size(w * 0.3f, h * 0.09f))
            drawLine(s.accent, Offset(cx + w * 0.02f, h * 0.17f), Offset(cx + w * 0.22f, h * 0.3f), w * 0.022f, StrokeCap.Round)
            drawCircle(s.accent, w * 0.03f, Offset(cx + w * 0.22f, h * 0.31f))
        }
        11 -> drawArc(s.hair, 180f, 180f, true, Offset(cx - faceR * 1.03f, face.y - faceR * 1.06f), Size(faceR * 2.06f, faceR * 1.0f))
    }

    // Cheeks
    drawCircle(Color(0xFFFF7A8A).copy(alpha = 0.35f), w * 0.05f, Offset(cx - w * 0.13f, h * 0.51f))
    drawCircle(Color(0xFFFF7A8A).copy(alpha = 0.35f), w * 0.05f, Offset(cx + w * 0.13f, h * 0.51f))

    // Eyebrows, eyes with highlight
    val eyeY = h * 0.44f
    val lx = cx - w * 0.085f
    val rx = cx + w * 0.085f
    drawLine(s.hair.copy(alpha = 0.9f), Offset(lx - w * 0.04f, eyeY - w * 0.07f), Offset(lx + w * 0.035f, eyeY - w * 0.078f), w * 0.02f, StrokeCap.Round)
    drawLine(s.hair.copy(alpha = 0.9f), Offset(rx - w * 0.035f, eyeY - w * 0.078f), Offset(rx + w * 0.04f, eyeY - w * 0.07f), w * 0.02f, StrokeCap.Round)
    drawCircle(ink, w * 0.034f, Offset(lx, eyeY))
    drawCircle(ink, w * 0.034f, Offset(rx, eyeY))
    drawCircle(Color.White, w * 0.012f, Offset(lx - w * 0.01f, eyeY - w * 0.012f))
    drawCircle(Color.White, w * 0.012f, Offset(rx - w * 0.01f, eyeY - w * 0.012f))

    if (s.glasses) {
        val g = Color(0xFF1F2937)
        drawCircle(g, w * 0.068f, Offset(lx, eyeY), style = Stroke(w * 0.018f))
        drawCircle(g, w * 0.068f, Offset(rx, eyeY), style = Stroke(w * 0.018f))
        drawLine(g, Offset(lx + w * 0.068f, eyeY), Offset(rx - w * 0.068f, eyeY), w * 0.018f)
    }

    // Nose hint and smile
    drawArc(ink.copy(alpha = 0.35f), 20f, 140f, false, Offset(cx - w * 0.025f, h * 0.465f), Size(w * 0.05f, h * 0.035f), style = Stroke(w * 0.014f, cap = StrokeCap.Round))
    val smile = Path().apply {
        moveTo(cx - w * 0.075f, h * 0.525f)
        quadraticBezierTo(cx, h * 0.6f, cx + w * 0.075f, h * 0.525f)
        close()
    }
    drawPath(smile, Color.White)
    drawArc(Color(0xFF3E1922), 15f, 150f, false, Offset(cx - w * 0.078f, h * 0.495f), Size(w * 0.156f, h * 0.09f), style = Stroke(w * 0.02f, cap = StrokeCap.Round))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarPickerGrid(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemSize: Dp = 48.dp
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        avatarCatalog.forEachIndexed { idx, style ->
            val selected = idx == selectedIndex
            val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.5f), label = "avatarScale")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .scale(scale)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelect(idx) }
                    .padding(2.dp)
                    .testTag("avatar_option_$idx")
            ) {
                Surface(
                    shape = CircleShape,
                    border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    LearnerAvatar(avatarIndex = idx, size = itemSize, modifier = Modifier.padding(2.dp))
                }
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
