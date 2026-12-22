package com.ace.system

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun ScanlineBg() {
    val t by rememberInfiniteTransition(label = "bg").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "t"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(C.Bg)
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0xFF0C2A55), Color(0x0004070E)),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.width * 1.25f
            )
        )
        val step = 46.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(Color(0xFF12315A).copy(alpha = 0.16f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(Color(0xFF12315A).copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
        val sy = size.height * t
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, C.Cyan.copy(alpha = 0.07f), Color.Transparent),
                startY = sy - 140f,
                endY = sy + 140f
            ),
            topLeft = Offset(0f, sy - 140f),
            size = Size(size.width, 280f)
        )
    }
}

@Composable
fun SystemPopupHost(game: Game) {
    val first = game.notices.firstOrNull()
    var shown by remember { mutableStateOf<SysNotice?>(null) }
    LaunchedEffect(first?.id) {
        if (first == null) {
            shown = null
            return@LaunchedEffect
        }
        shown = first
        delay(if (first.kind == "penalty") 5200L else 4300L)
        if (game.notices.firstOrNull()?.id == first.id) {
            try { game.notices.removeAt(0) } catch (_: Throwable) {}
        }
        shown = null
    }
    Box(
        Modifier.fillMaxSize().systemBarsPadding().padding(start = 12.dp, end = 12.dp, top = 50.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = shown != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            shown?.let { n -> PopupCard(n) }
        }
    }
}

@Composable
fun PopupCard(n: SysNotice) {
    val color = when (n.kind) {
        "penalty" -> C.Danger
        "complete" -> C.Cyan
        "loot" -> C.Gold
        "quest" -> C.Glow
        else -> C.Glow
    }
    SysWindow(glow = color, pad = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("[ SYSTEM ]", color = color.copy(alpha = 0.8f), fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            Text(if (n.kind == "penalty") "!!" else "//", color = color, fontSize = 10.sp, fontFamily = C.Mono)
        }
        Spacer(Modifier.height(4.dp))
        Text(n.title, color = color, fontSize = 14.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        n.lines.forEach { line ->
            Spacer(Modifier.height(3.dp))
            Text(line, color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, lineHeight = 15.sp)
        }
    }
}

@Composable
fun AriseOverlay(game: Game) {
    val ev = game.arise ?: return
    val haptic = LocalHapticFeedback.current
    val s = game.st
    val t by rememberInfiniteTransition(label = "ar").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "t"
    )
    val enter by animateFloatAsState(targetValue = 1f, animationSpec = tween(700), label = "enter")
    LaunchedEffect(ev) {
        if (s.haptics) {
            try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(ev) {
        delay(14000L)
        if (game.arise == ev) game.arise = null
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xEE02050B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { game.arise = null },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val n = 22
            for (i in 0 until n) {
                val a = (i.toFloat() / n) * 6.2832f + t * 0.6f
                val len = size.height * 0.42f
                val x2 = cx + kotlin.math.cos(a) * len
                val y2 = cy + kotlin.math.sin(a) * len
                drawLine(
                    C.Cyan.copy(alpha = 0.14f + 0.10f * kotlin.math.sin(t * 6.28f + i)),
                    Offset(cx, cy), Offset(x2, y2), strokeWidth = 3f
                )
            }
            drawCircle(
                Brush.radialGradient(listOf(C.Cyan.copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, cy), radius = size.width * 0.7f),
                radius = size.width * 0.7f,
                center = Offset(cx, cy)
            )
            for (i in 0 until 36) {
                val px = ((i * 97) % 1000) / 1000f * size.width
                val prog = ((t + i * 0.13f) % 1f)
                val py = size.height * (1f - prog)
                drawCircle(C.Glow.copy(alpha = 0.7f * (1f - prog)), radius = 3f + (i % 4) * 1.6f, center = Offset(px, py))
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp).scale(0.85f + 0.15f * enter)
        ) {
            Text(
                when (ev.mode) {
                    "AWAKEN" -> "AWAKENED"
                    "RANK" -> "RANK UP"
                    else -> "LEVEL UP"
                },
                color = C.Cyan, fontSize = 40.sp, fontFamily = C.Mono, fontWeight = FontWeight.Black, letterSpacing = 4.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("THE SYSTEM", color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 4.sp)
            Spacer(Modifier.height(18.dp))
            SysWindow(glow = C.Cyan) {
                Text(ev.name.uppercase(), color = C.Text, fontSize = 16.sp, fontFamily = C.Mono, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                Text("LEVEL ${ev.level}", color = C.Glow, fontSize = 22.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(ev.rankLabel, color = C.Cyan, fontSize = 13.sp, fontFamily = C.Mono, letterSpacing = 2.sp)
                Spacer(Modifier.height(8.dp))
                Text("+3 STAT POINTS", color = C.Gold, fontSize = 12.sp, fontFamily = C.Mono, letterSpacing = 1.5.sp)
            }
            Spacer(Modifier.height(22.dp))
            Text("TAP TO CONTINUE", color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 2.sp)
        }
    }
}

@Composable
fun ShadowCompanion(level: Int, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "sh").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "t"
    )
    Canvas(modifier) {
        if (level < 5) return@Canvas
        val grow = 1f + (level - 5).coerceAtMost(60) * 0.012f
        val cx = size.width / 2f
        val cy = size.height * 0.55f + kotlin.math.sin(t * 6.2832f) * 8f
        val unit = size.minDimension * 0.3f * grow
        drawCircle(
            Brush.radialGradient(listOf(C.Purple.copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, cy), radius = unit * 2.1f),
            radius = unit * 2.1f,
            center = Offset(cx, cy)
        )
        val p = Path()
        p.moveTo(cx, cy - unit * 1.3f)
        p.quadraticBezierTo(cx + unit * 0.9f, cy - unit * 0.4f, cx + unit * 0.8f, cy + unit * 1.2f)
        p.lineTo(cx - unit * 0.8f, cy + unit * 1.2f)
        p.quadraticBezierTo(cx - unit * 0.9f, cy - unit * 0.4f, cx, cy - unit * 1.3f)
        drawPath(p, Brush.verticalGradient(listOf(Color(0xFF1B1430), Color(0xFF05060C)), startY = cy - unit * 1.3f, endY = cy + unit * 1.2f))
        drawPath(p, C.Purple.copy(alpha = 0.7f), style = Stroke(3f))
        drawCircle(C.Cyan.copy(alpha = 0.25f), radius = unit * 0.24f, center = Offset(cx - unit * 0.22f, cy - unit * 0.55f))
        drawCircle(C.Cyan.copy(alpha = 0.25f), radius = unit * 0.24f, center = Offset(cx + unit * 0.22f, cy - unit * 0.55f))
        drawCircle(C.Cyan, radius = unit * 0.1f, center = Offset(cx - unit * 0.22f, cy - unit * 0.55f))
        drawCircle(C.Cyan, radius = unit * 0.1f, center = Offset(cx + unit * 0.22f, cy - unit * 0.55f))
        for (i in 0 until 10) {
            val prog = ((t + i * 0.11f) % 1f)
            val ex = cx + (i - 5) * unit * 0.28f + kotlin.math.sin(t * 6f + i) * 6f
            val ey = cy + unit * 1.2f - prog * unit * 2.6f
            drawCircle(C.Glow.copy(alpha = 0.5f * (1f - prog)), radius = 3f + (i % 3), center = Offset(ex, ey))
        }
    }
}

fun DrawScope.drawGateScene(t: Float, hp: Float, tier: Int, phase: Int = 1) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF03060C), Color(0xFF071427), Color(0xFF03060C))))
    val cx = size.width * 0.5f
    val floorY = size.height * 0.78f
    val pw = size.width * 0.64f
    val ph = size.height * 0.46f
    val top = floorY - ph
    drawRoundRect(
        C.Blue.copy(alpha = 0.12f + 0.08f * kotlin.math.sin(t * 6.28f)),
        topLeft = Offset(cx - pw / 2f, top), size = Size(pw, ph),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pw / 2f, pw / 2f)
    )
    drawRoundRect(
        C.Cyan.copy(alpha = 0.7f),
        topLeft = Offset(cx - pw / 2f, top), size = Size(pw, ph),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pw / 2f, pw / 2f),
        style = Stroke(6f)
    )
    for (i in 0..3) {
        val r = pw * (0.14f + i * 0.09f) * (0.8f + 0.2f * kotlin.math.sin(t * 6.28f + i))
        drawCircle(C.Glow.copy(alpha = 0.22f - i * 0.04f), radius = r, center = Offset(cx, top + ph * 0.55f), style = Stroke(3f))
    }
    drawLine(C.Border.copy(alpha = 0.5f), Offset(0f, floorY), Offset(size.width, floorY), strokeWidth = 3f)

    val bob = kotlin.math.sin(t * 6.28f) * 5f
    val hx = size.width * 0.24f
    drawCircle(Color(0xFF0B1526), radius = 24.dp.toPx(), center = Offset(hx, floorY - 78.dp.toPx() + bob))
    drawLine(Color(0xFF0B1526), Offset(hx, floorY - 56.dp.toPx() + bob), Offset(hx, floorY - 10.dp.toPx()), strokeWidth = 20.dp.toPx(), cap = StrokeCap.Round)
    drawLine(C.Cyan, Offset(hx - 8.dp.toPx(), floorY - 46.dp.toPx() + bob), Offset(hx + 36.dp.toPx(), floorY - 66.dp.toPx() + bob), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    drawArc(
        C.Cyan.copy(alpha = 0.5f + 0.4f * kotlin.math.sin(t * 12f)),
        startAngle = -40f, sweepAngle = 80f, useCenter = false,
        topLeft = Offset(hx - 10.dp.toPx(), floorY - 112.dp.toPx() + bob),
        size = Size(110.dp.toPx(), 90.dp.toPx()),
        style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
    )

    val bx = size.width * 0.74f
    val bs = 1f + tier * 0.08f + (phase - 1) * 0.06f
    val phaseCol = when (phase) {
        1 -> C.Danger
        2 -> C.Gold
        else -> Color(0xFFFF4D6D)
    }
    if (phase >= 2) {
        drawCircle(
            Brush.radialGradient(listOf(phaseCol.copy(alpha = 0.22f), Color.Transparent), center = Offset(bx, floorY - 82.dp.toPx() * bs), radius = 120.dp.toPx() * bs),
            radius = 120.dp.toPx() * bs,
            center = Offset(bx, floorY - 82.dp.toPx() * bs)
        )
    }
    drawCircle(Color(0xFF0A0F1C), radius = 36.dp.toPx() * bs, center = Offset(bx, floorY - 82.dp.toPx() * bs))
    drawRoundRect(
        Color(0xFF0A0F1C),
        topLeft = Offset(bx - 36.dp.toPx() * bs, floorY - 66.dp.toPx() * bs),
        size = Size(72.dp.toPx() * bs, 66.dp.toPx() * bs),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx())
    )
    drawCircle(C.Danger.copy(alpha = 0.9f), radius = 5.dp.toPx() * bs, center = Offset(bx - 13.dp.toPx() * bs, floorY - 90.dp.toPx() * bs))
    drawCircle(C.Danger.copy(alpha = 0.9f), radius = 5.dp.toPx() * bs, center = Offset(bx + 13.dp.toPx() * bs, floorY - 90.dp.toPx() * bs))
    for (i in 0 until (8 + (phase - 1) * 4)) {
        val a = t * 6.28f * (1f + (phase - 1) * 0.4f) + i * 0.8f
        val px = bx + kotlin.math.cos(a) * (60.dp.toPx() + 40.dp.toPx() * hp)
        val py = floorY - 82.dp.toPx() * bs + kotlin.math.sin(a) * 50.dp.toPx()
        drawCircle(if (phase >= 2) phaseCol.copy(alpha = 0.6f * hp) else C.Gold.copy(alpha = 0.5f * hp), radius = 3.dp.toPx(), center = Offset(px, py))
    }
}
