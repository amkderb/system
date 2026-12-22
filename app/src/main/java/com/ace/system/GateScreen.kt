package com.ace.system

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

object GateWatch {
    var onLeftApp: (() -> Unit)? = null
}

@Composable
fun GateScreen(game: Game) {
    val rev = game.rev
    val s = game.st
    val durations = listOf(1, 5, 15, 25, 45, 60)
    var minutes by remember { mutableStateOf(25) }
    var running by remember { mutableStateOf(false) }
    var remain by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(1) }
    var slain by remember { mutableStateOf(0) }
    val info = gateRank(minutes)
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        if (running) {
            GateWatch.onLeftApp = {
                if (running) {
                    running = false
                    game.failGate(minutes)
                }
            }
        }
        onDispose {
            view.keepScreenOn = false
            GateWatch.onLeftApp = null
        }
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (running && remain > 0) {
            delay(1000L)
            remain -= 1
            if (remain > 0 && remain % 9 == 0) slain += 1
            if (remain <= 0) {
                running = false
                game.finishFocus(minutes)
            }
        }
    }
    if (running) {
        GateRun(game, minutes, total, remain, slain, onLeave = { running = false })
    } else {
        val xpPreview = game.gateXpPreview(minutes)
        val coinPreview = game.gateCoinPreview(minutes)
        val bestRank = s.focusHistory.maxByOrNull { gateRank(it.minutes).tier }?.rank ?: "—"
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (s.pendingArise) {
                SysWindow(glow = C.Purple) {
                    SysHeader("SHADOW ARISING", "GATE CLEARED", color = C.Purple)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "A fallen enemy leaves a shadow behind. Answer the call and add it to your shadow army.",
                        color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    SysButton("ARISE", modifier = Modifier.fillMaxWidth(), color = C.Purple) { game.ariseShadow() }
                }
            }
            SysWindow {
                SysHeader("FOCUS GATE", "DUNGEON")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Enter a gate. Stay inside until the boss falls. Every second inside deals damage and earns XP. Leave early and nothing counts.",
                    color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 15.sp
                )
                val mod = game.modifier()
                Spacer(Modifier.height(6.dp))
                Text(
                    "TODAY'S MODIFIER · ${mod.name}",
                    color = C.Gold, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
                Text(mod.desc, color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
                Spacer(Modifier.height(10.dp))
                Text("CHOOSE DURATION", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    durations.forEach { d ->
                        SysChip("$d MIN", minutes == d) { minutes = d }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(92.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("GATE RANK", color = C.Muted, fontSize = 8.sp, fontFamily = C.Mono, letterSpacing = 1.5.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(info.label, color = C.Cyan, fontSize = 34.sp, fontFamily = C.Mono, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("BOSS · ${info.boss.uppercase()}", color = C.Text, fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("DURATION ${minutes} MIN", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("REWARD ~$xpPreview XP · ~$coinPreview COINS", color = C.Gold, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 0.8.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("+ LOOT CHANCE", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                SysButton("START GATE", modifier = Modifier.fillMaxWidth(), color = C.Cyan) {
                    total = minutes * 60
                    remain = total
                    slain = 0
                    running = true
                }
            }
            SysWindow {
                SysHeader("GATE STATS")
                Spacer(Modifier.height(8.dp))
                Text(
                    "GATES ${s.totalGates} · FOCUS ${s.totalFocusMin} MIN · BEST $bestRank",
                    color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(10.dp))
                Text("GATE HISTORY · LAST 14 DAYS", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(6.dp))
                val gateDays = s.focusHistory.map { it.date }.toSet()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (off in -13..0) {
                        val date = dayOffsetStr(off)
                        val hit = gateDays.contains(date)
                        val isToday = off == 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.width(16.dp).height(16.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (hit) C.Danger.copy(alpha = 0.75f) else if (isToday) C.Glow.copy(alpha = 0.25f) else C.Bg2)
                                    .border(1.dp, if (hit) C.Danger else if (isToday) C.Glow else C.Border.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(dayLetter(off), color = if (isToday) C.Cyan else C.Dim, fontSize = 7.sp, fontFamily = C.Mono)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (s.focusHistory.isEmpty()) {
                    Text("No gates cleared yet. The first gate is the hardest.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono)
                } else {
                    s.focusHistory.sortedByDescending { it.ts }.take(6).forEach { f ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${f.rank} GATE · ${f.minutes} MIN", color = C.Cyan, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text("${shortDate(f.ts).uppercase()} · ${f.boss}", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                            }
                            Text("+${f.xp} XP", color = C.Gold, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun GateRun(game: Game, minutes: Int, total: Int, remain: Int, slain: Int, onLeave: () -> Unit) {
    val info = gateRank(minutes)
    var confirmLeave by remember { mutableStateOf(false) }
    val t = gateAnim()
    val frac = if (total > 0) remain.toFloat() / total.toFloat() else 0f
    val phase = when {
        frac > 0.66f -> 1
        frac > 0.33f -> 2
        else -> 3
    }
    val phaseColor = when (phase) {
        2 -> C.Gold
        3 -> C.Danger
        else -> C.Cyan
    }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawGateScene(t, frac, info.tier, phase)
        }
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${info.label} GATE", color = C.Cyan, fontSize = 16.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("BOSS · ${info.boss.uppercase()}", color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                }
                Text(mmss(remain), color = C.Glow, fontSize = 26.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            SysWindow(glow = C.Danger, pad = 10.dp) {
                Row {
                    Text("BOSS HP", color = C.Danger, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${if (total > 0) (remain.toFloat() / total * 100).toInt() else 0}%", color = C.Text, fontSize = 10.sp, fontFamily = C.Mono)
                }
                Spacer(Modifier.height(4.dp))
                SysBar(frac, if (phase == 3) C.Danger else if (phase == 2) C.Gold else C.Danger)
                Spacer(Modifier.height(4.dp))
                Text(
                    "PHASE $phase" + when (phase) {
                        1 -> " · OPENING"
                        2 -> " · ENRAGED"
                        else -> " · FINAL STAND"
                    },
                    color = phaseColor, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("ENEMIES SLAIN: $slain · STAY INSIDE THE GATE", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
            }
            Spacer(Modifier.weight(1f))
            SysButton("LEAVE GATE", modifier = Modifier.fillMaxWidth(), color = C.Danger) { confirmLeave = true }
        }
    }
    if (confirmLeave) {
        SysDialog("LEAVE THE GATE?", onDismiss = { confirmLeave = false }) {
            Text(
                "Leaving early gives NO reward. The System does not count abandoned gates.",
                color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, lineHeight = 16.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton("LEAVE", Modifier.weight(1f), color = C.Danger) {
                    confirmLeave = false
                    onLeave()
                }
                SysButton("STAY", Modifier.weight(1f), color = C.Cyan) { confirmLeave = false }
            }
        }
    }
}

@Composable
fun gateAnim(): Float {
    val t by rememberInfiniteTransition(label = "gate").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "t"
    )
    return t
}
