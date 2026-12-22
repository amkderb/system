package com.ace.system

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun SysWindow(
    modifier: Modifier = Modifier,
    glow: Color = C.Glow,
    pad: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "win").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val r = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                drawRoundRect(
                    color = glow.copy(alpha = 0.10f * pulse),
                    topLeft = Offset(-5f, -5f),
                    size = Size(size.width + 10f, size.height + 10f),
                    cornerRadius = r
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xF20B1830), Color(0xF2071020))),
                    cornerRadius = r
                )
                drawRoundRect(color = glow.copy(alpha = 0.55f + 0.35f * pulse), style = Stroke(width = 2f), cornerRadius = r)
                drawRoundRect(
                    color = glow.copy(alpha = 0.14f),
                    topLeft = Offset(5f, 5f),
                    size = Size(size.width - 10f, size.height - 10f),
                    style = Stroke(width = 1f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                val c = glow.copy(alpha = 0.95f)
                val len = 14.dp.toPx()
                val w = 2.5.dp.toPx()
                val o = 3.dp.toPx()
                drawLine(c, Offset(o, o + len), Offset(o, o), strokeWidth = w)
                drawLine(c, Offset(o, o), Offset(o + len, o), strokeWidth = w)
                drawLine(c, Offset(size.width - o - len, o), Offset(size.width - o, o), strokeWidth = w)
                drawLine(c, Offset(size.width - o, o), Offset(size.width - o, o + len), strokeWidth = w)
                drawLine(c, Offset(o, size.height - o - len), Offset(o, size.height - o), strokeWidth = w)
                drawLine(c, Offset(o, size.height - o), Offset(o + len, size.height - o), strokeWidth = w)
                drawLine(c, Offset(size.width - o - len, size.height - o), Offset(size.width - o, size.height - o), strokeWidth = w)
                drawLine(c, Offset(size.width - o, size.height - o), Offset(size.width - o, size.height - o - len), strokeWidth = w)
            }
    ) {
        Column(Modifier.padding(pad), content = content)
    }
}

@Composable
fun SysHeader(title: String, right: String = "", color: Color = C.Glow) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color))
        Spacer(Modifier.width(8.dp))
        Text(
            title.uppercase(),
            color = color,
            fontSize = 13.sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            modifier = Modifier.weight(1f)
        )
        if (right.isNotEmpty()) {
            Text(right.uppercase(), color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun SysButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = C.Glow,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.96f else 1f, label = "btn")
    Box(
        modifier
            .scale(scale)
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = if (enabled) 0.16f else 0.05f))
            .border(1.dp, color.copy(alpha = if (enabled) 0.85f else 0.22f), RoundedCornerShape(6.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.uppercase(),
            color = if (enabled) color else C.Dim,
            fontSize = 12.sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SysChip(text: String, selected: Boolean, color: Color = C.Glow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) color.copy(alpha = 0.22f) else C.Bg2.copy(alpha = 0.7f))
            .border(1.dp, if (selected) color.copy(alpha = 0.95f) else C.Border.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text.uppercase(),
            color = if (selected) color else C.Muted,
            fontSize = 10.sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
fun SysBar(progress: Float, color: Color = C.Glow, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = Color(0xFF0A2038), cornerRadius = r)
        val p = progress.coerceIn(0f, 1f)
        if (p > 0f) {
            drawRoundRect(color = color, size = Size(size.width * p, size.height), cornerRadius = r)
        }
        drawRoundRect(color = color.copy(alpha = 0.45f), style = Stroke(1.5f), cornerRadius = r)
    }
}

@Composable
fun SysField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    decimal: Boolean = false
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(color = C.Text, fontFamily = C.Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
        cursorBrush = SolidColor(C.Cyan),
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                decimal -> KeyboardType.Decimal
                numeric -> KeyboardType.Number
                else -> KeyboardType.Text
            }
        ),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC050B16), RoundedCornerShape(5.dp))
                    .border(1.dp, C.Border.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (value.isEmpty()) {
                    Text(hint, color = C.Dim, fontSize = 12.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                }
                inner()
            }
        }
    )
}

@Composable
fun SysDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
            SysWindow(glow = C.Glow) {
                SysHeader(title)
                Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
fun StatBlock(label: String, value: String, color: Color = C.Glow, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x99070F1C))
            .border(1.dp, C.Border.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(label, color = C.Muted, fontSize = 8.sp, fontFamily = C.Mono, letterSpacing = 1.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(value, color = color, fontSize = 16.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label.uppercase(),
            color = C.Text,
            fontSize = 11.sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = C.Cyan,
                checkedTrackColor = C.Blue.copy(alpha = 0.5f),
                uncheckedThumbColor = C.Muted,
                uncheckedTrackColor = C.Bg2
            )
        )
    }
}

@Composable
fun NavGlyph(index: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.09f
        when (index) {
            0 -> {
                drawCircle(color, radius = w * 0.2f, center = Offset(w * 0.5f, h * 0.28f))
                drawArc(
                    color, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.46f), size = Size(w * 0.68f, h * 0.62f),
                    style = Stroke(sw, cap = StrokeCap.Round)
                )
                drawLine(color, Offset(w * 0.18f, h * 0.86f), Offset(w * 0.82f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            1 -> {
                for (i in 0..2) {
                    val y = h * (0.22f + i * 0.28f)
                    drawRect(color, topLeft = Offset(w * 0.1f, y - sw), size = Size(sw * 1.4f, sw * 1.4f))
                    drawLine(color, Offset(w * 0.36f, y), Offset(w * 0.92f, y), strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            2 -> {
                drawLine(color, Offset(w * 0.2f, h * 0.5f), Offset(w * 0.8f, h * 0.5f), strokeWidth = sw * 1.2f, cap = StrokeCap.Round)
                drawRoundRect(color, topLeft = Offset(w * 0.06f, h * 0.28f), size = Size(w * 0.14f, h * 0.44f), cornerRadius = CornerRadius(sw, sw))
                drawRoundRect(color, topLeft = Offset(w * 0.8f, h * 0.28f), size = Size(w * 0.14f, h * 0.44f), cornerRadius = CornerRadius(sw, sw))
            }
            3 -> {
                drawArc(
                    color, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.12f), size = Size(w * 0.72f, h * 0.62f),
                    style = Stroke(sw, cap = StrokeCap.Round)
                )
                drawLine(color, Offset(w * 0.14f, h * 0.42f), Offset(w * 0.14f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.86f, h * 0.42f), Offset(w * 0.86f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.44f), Offset(w * 0.5f, h * 0.86f), strokeWidth = sw * 0.7f, cap = StrokeCap.Round)
            }
            else -> {
                val p = Path()
                p.moveTo(w * 0.5f, h * 0.06f)
                p.lineTo(w * 0.88f, h * 0.22f)
                p.lineTo(w * 0.84f, h * 0.62f)
                p.lineTo(w * 0.5f, h * 0.94f)
                p.lineTo(w * 0.16f, h * 0.62f)
                p.lineTo(w * 0.12f, h * 0.22f)
                p.close()
                drawPath(p, color, style = Stroke(sw, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun RankBadge(rank: RankInfo, size: Dp = 74.dp) {
    val t by rememberInfiniteTransition(label = "rb").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing)),
        label = "spin"
    )
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.42f
            drawCircle(rank.color.copy(alpha = 0.12f), radius = r, center = c)
            drawCircle(rank.color.copy(alpha = 0.7f), radius = r, center = c, style = Stroke(3f))
            drawCircle(rank.color.copy(alpha = 0.25f), radius = r * 1.18f, center = c, style = Stroke(1.5f))
            drawArc(
                rank.color, startAngle = t, sweepAngle = 70f, useCenter = false,
                topLeft = Offset(c.x - r * 1.18f, c.y - r * 1.18f), size = Size(r * 2.36f, r * 2.36f),
                style = Stroke(3f, cap = StrokeCap.Round)
            )
            drawArc(
                rank.color.copy(alpha = 0.8f), startAngle = t + 180f, sweepAngle = 40f, useCenter = false,
                topLeft = Offset(c.x - r * 1.18f, c.y - r * 1.18f), size = Size(r * 2.36f, r * 2.36f),
                style = Stroke(3f, cap = StrokeCap.Round)
            )
        }
        Text(
            rank.id,
            color = rank.color,
            fontSize = (size.value * 0.34f).sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Black
        )
    }
}

fun shareText(ctx: Context, text: String) {
    try {
        val i = Intent(Intent.ACTION_SEND)
        i.type = "text/plain"
        i.putExtra(Intent.EXTRA_TEXT, text)
        val chooser = Intent.createChooser(i, "Ask Pally")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    } catch (_: Throwable) {
    }
}

fun buildStatsText(game: Game): String {
    val s = game.st
    val rank = rankForLevel(s.level)
    val sb = StringBuilder()
    sb.appendLine("SYSTEM STATUS — ${s.name}")
    sb.appendLine("Level ${s.level} · ${rank.label} · HP ${s.hp}/${game.maxHp()}")
    sb.appendLine("STR ${s.str + game.gearStr()} · AGI ${s.agi} · VIT ${s.vit} · INT ${s.intel} · SENSE ${s.sense}")
    sb.appendLine("Streak ${s.streak} (best ${s.bestStreak}) · Coins ${s.coins}")
    sb.appendLine("Plan: ${Catalog.presetById(s.presetId)?.name ?: "Standard"}")
    sb.appendLine("Daily Quest:")
    s.daily.forEach { q -> sb.appendLine("${if (q.done) "[x]" else "[ ]"} ${dailyLabel(q)} ${fmtNum(q.target)} ${q.unit}") }
    s.custom.forEach { q -> sb.appendLine("${if (q.done) "[x]" else "[ ]"} ${q.title} (${q.difficulty})") }
    sb.appendLine("Gates cleared ${s.totalGates} · Focus ${s.totalFocusMin} min")
    sb.append("What should I do next?")
    return sb.toString()
}

fun buildProgressCard(game: Game): String {
    val s = game.st
    val rank = rankForLevel(s.level)
    val unlockedAch = Catalog.achievements.count { game.achUnlocked(it.id) }
    val sb = StringBuilder()
    sb.appendLine("⚔ SYSTEM PROGRESS — ${s.name}")
    sb.appendLine("Level ${s.level} · ${rank.label} · Title: ${Catalog.titleById(s.titleEquipped)?.name ?: "Awakened"}")
    sb.appendLine("Streak ${s.streak} (best ${s.bestStreak}) · Coins ${s.coins}")
    sb.appendLine("Gates cleared ${s.totalGates} · Focus ${s.totalFocusMin} min")
    sb.appendLine("Shadows ${s.shadows.size}/${Catalog.shadows.size} · Army level ${game.shadowLevel()}")
    sb.appendLine("Achievements $unlockedAch/${Catalog.achievements.size} · Workouts ${s.workouts.size}")
    sb.append("Daily modifier: ${game.modifier().name}")
    return sb.toString()
}
