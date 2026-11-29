package com.sonicresq.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.domain.model.EmergencyType
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.Navy
import com.sonicresq.app.ui.theme.NavyOutline
import com.sonicresq.app.ui.theme.NavyRaised
import com.sonicresq.app.ui.theme.NavySurface
import com.sonicresq.app.ui.theme.SafeGreen
import com.sonicresq.app.ui.theme.SafeGreenDeep
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary

// ======================================================
// SCREEN FRAME
// ======================================================

/**
 * Every screen: top bar, scrolling content, optional sticky bottom button.
 * [onBack] null = home screen (shows the logo instead of a back arrow).
 */
@Composable
fun ScreenFrame(
    onBack: (() -> Unit)?,
    onSettings: (() -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AppTopBar(onBack = onBack, onSettings = onSettings)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )

        if (bottomBar != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Navy)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                bottomBar()
            }
        }
    }
}

@Composable
private fun AppTopBar(onBack: (() -> Unit)?, onSettings: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            RoundIconButton(symbol = "←", onClick = onBack)
        } else {
            Logo()
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = TextPrimary)) { append("Sonic") }
                withStyle(SpanStyle(color = Cyan)) { append("ResQ") }
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.width(10.dp))

        Pill(text = "OFFLINE", color = SafeGreen, background = SafeGreenDeep, dot = true)

        Spacer(modifier = Modifier.weight(1f))

        if (onSettings != null) {
            RoundIconButton(symbol = "⚙", onClick = onSettings)
        }
    }
}

/** Cyan sound-wave mark. */
@Composable
private fun Logo() {
    Row(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavyRaised)
            .border(1.dp, Cyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(8, 16, 22, 14, 8).forEach { h ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Cyan)
            )
        }
    }
}

@Composable
fun RoundIconButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavyRaised)
            .border(1.dp, NavyOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontSize = 18.sp, color = TextPrimary)
    }
}

// ======================================================
// SMALL PIECES
// ======================================================

@Composable
fun Pill(text: String, color: Color, background: Color, dot: Boolean = false) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = TextMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp
    )
}

/** Dark rounded panel with a thin outline. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    border: Color = NavyOutline,
    background: Color = NavySurface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = background,
        border = BorderStroke(1.dp, border)
    ) {
        Box(modifier = Modifier.padding(18.dp)) { content() }
    }
}

/** Big tappable card like "SEND HELP" / "RECEIVE ALERTS". */
@Composable
fun ActionCard(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    background: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = background,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Text("›", color = accent, fontSize = 28.sp)
        }
    }
}

/** Selectable square tile (emergency type). */
@Composable
fun SelectTile(
    emoji: String,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else NavySurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else NavyOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 26.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = if (selected) TextPrimary else TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 13.sp
            )
        }
    }
}

/** Small selectable chip (urgency, condition). */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else NavySurface)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else NavyOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun BigButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = contentColor)
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = TextPrimary) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, NavyOutline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ======================================================
// PULSE (broadcasting / listening animation)
// ======================================================

@Composable
fun PulseCircle(
    emoji: String,
    color: Color,
    animate: Boolean,
    size: Dp = 200.dp
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseProgress"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val core = this.size.minDimension * 0.28f
            val max = this.size.minDimension / 2f
            if (animate) {
                // Two rings expanding outward, half a cycle apart.
                listOf(progress, (progress + 0.5f) % 1f).forEach { p ->
                    drawCircle(
                        color = color.copy(alpha = (1f - p) * 0.5f),
                        radius = core + (max - core) * p,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            drawCircle(color = color.copy(alpha = 0.15f), radius = core)
            drawCircle(color = color, radius = core, style = Stroke(width = 3.dp.toPx()))
        }
        Text(emoji, fontSize = 44.sp)
    }
}

// ======================================================
// LABELS
// ======================================================

val EmergencyType.emoji: String
    get() = when (this) {
        EmergencyType.SOS -> "🆘"
        EmergencyType.MEDICAL -> "🏥"
        EmergencyType.FIRE -> "🔥"
        EmergencyType.FLOOD -> "🌊"
        EmergencyType.COLLAPSE -> "🏚️"
        EmergencyType.SECURITY -> "⚠️"
    }

val EmergencyType.shortName: String
    get() = when (this) {
        EmergencyType.SOS -> "SOS / GENERAL"
        EmergencyType.MEDICAL -> "MEDICAL"
        EmergencyType.FIRE -> "FIRE"
        EmergencyType.FLOOD -> "FLOOD / WATER"
        EmergencyType.COLLAPSE -> "COLLAPSE"
        EmergencyType.SECURITY -> "SECURITY"
    }
