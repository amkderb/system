package com.ace.system

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StatusScreen(game: Game) {
    val rev = game.rev
    val s = game.st
    val rank = rankForLevel(s.level)
    val ctx = LocalContext.current
    var showTitles by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysWindow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(rank)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        s.name.ifEmpty { "HUNTER" },
                        color = C.Text,
                        fontSize = 22.sp,
                        fontFamily = C.Mono,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        "TITLE: " + (Catalog.titleById(s.titleEquipped)?.name ?: "Awakened").uppercase(),
                        color = C.Cyan,
                        fontSize = 10.sp,
                        fontFamily = C.Mono,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "LEVEL ${s.level}",
                        color = C.Glow,
                        fontSize = 15.sp,
                        fontFamily = C.Mono,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    val nextRank = RANKS.firstOrNull { it.minLevel > s.level }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (nextRank != null) "NEXT RANK: ${nextRank.label} AT LEVEL ${nextRank.minLevel}" else "MAX RANK REACHED",
                        color = C.Muted,
                        fontSize = 9.sp,
                        fontFamily = C.Mono,
                        letterSpacing = 1.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row {
                Text("XP", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text("${s.xp} / ${xpForLevel(s.level)}", color = C.Text, fontSize = 10.sp, fontFamily = C.Mono)
            }
            Spacer(Modifier.height(4.dp))
            SysBar(s.xp.toFloat() / xpForLevel(s.level).toFloat(), C.Glow)
            Spacer(Modifier.height(10.dp))
            Row {
                Text("HP", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text("${s.hp} / ${game.maxHp()}", color = C.Text, fontSize = 10.sp, fontFamily = C.Mono)
            }
            Spacer(Modifier.height(4.dp))
            val hpColor = if (s.hp.toFloat() / game.maxHp().toFloat() < 0.35f) C.Danger else C.Green
            SysBar(s.hp.toFloat() / game.maxHp().toFloat(), hpColor)
        }
        SysWindow {
            SysHeader("STATUS", "${s.statPoints} POINTS")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBlock("STREAK", "${s.streak}", C.Cyan, Modifier.weight(1f))
                StatBlock("BEST", "${s.bestStreak}", C.Glow, Modifier.weight(1f))
                StatBlock("COINS", "${s.coins}", C.Gold, Modifier.weight(1f))
            }
        }
        SysWindow {
            SysHeader("STREAK CALENDAR", "LAST 14 DAYS")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (off in -13..0) {
                    val date = dayOffsetStr(off)
                    val hit = s.streakHistory.contains(date)
                    val isToday = off == 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (hit) C.Green else if (isToday) C.Glow.copy(alpha = 0.25f) else C.Bg2)
                                .border(1.dp, if (hit) C.Green else if (isToday) C.Glow else C.Border.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(dayLetter(off), color = if (isToday) C.Cyan else C.Dim, fontSize = 7.sp, fontFamily = C.Mono)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Green means the Daily Quest was cleared that day.", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
        }
        SysWindow {
            SysHeader("ATTRIBUTES", if (s.statPoints > 0) "TAP + TO SPEND" else "")
            Spacer(Modifier.height(8.dp))
            StatRow(game, "STR", s.str + game.gearStr(), "STR", C.Danger)
            StatRow(game, "AGI", s.agi, "AGI", C.Green)
            StatRow(game, "VIT", s.vit, "VIT", C.Glow)
            StatRow(game, "INT", s.intel, "INT", C.Purple)
            StatRow(game, "SENSE", s.sense, "SENSE", C.Cyan)
            if (s.statPoints > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "${s.statPoints} stat point(s) available. Tap + beside a stat.",
                    color = C.Gold,
                    fontSize = 10.sp,
                    fontFamily = C.Mono
                )
            }
        }
        SysWindow {
            SysHeader("SHADOW COMPANION", shadowTitle(s.level))
            Spacer(Modifier.height(4.dp))
            if (s.level < 5) {
                Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
                    Text("AWAKENS AT LEVEL 5", color = C.Dim, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 2.sp)
                }
            } else {
                ShadowCompanion(s.level, Modifier.fillMaxWidth().height(170.dp))
            }
            Text(
                if (s.level < 5) "Clear quests and gates to grow stronger. A shadow will answer your call."
                else "${shadowTitle(s.level)} fights beside you. It grows with every level.",
                color = C.Muted,
                fontSize = 10.sp,
                fontFamily = C.Mono,
                lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "SHADOW ARMY · ${s.shadows.size}/${Catalog.shadows.size} ARISEN · ARMY LEVEL ${game.shadowLevel()}",
                color = C.Cyan, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(4.dp))
            Catalog.shadows.forEach { sh ->
                val owned = s.shadows.contains(sh.id)
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        sh.name.uppercase(),
                        color = if (owned) C.Text else C.Muted,
                        fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        sh.passive.uppercase() + if (owned) " · LV ${game.shadowLevel()}" else " · LOCKED",
                        color = if (owned) C.Purple else C.Dim,
                        fontSize = 9.sp, fontFamily = C.Mono
                    )
                }
            }
            if (s.level >= 5 && s.shadows.isEmpty() && !s.pendingArise) {
                Spacer(Modifier.height(6.dp))
                Text("Clear a gate, then ARISE your first shadow.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono)
            }
            if (s.pendingArise) {
                Spacer(Modifier.height(8.dp))
                SysButton("ARISE", color = C.Purple) { game.ariseShadow() }
            }
        }
        SysWindow {
            SysHeader("HUNTER RECORD")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBlock("TOTAL XP", "${s.totalXp}", C.Glow, Modifier.weight(1f))
                StatBlock("QUESTS CLEARED", "${s.totalQuestsDone}", C.Cyan, Modifier.weight(1f))
                StatBlock("WORKOUTS", "${s.workouts.size}", C.Green, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBlock("GATES CLEARED", "${s.totalGates}", C.Danger, Modifier.weight(1f))
                StatBlock("FOCUS MIN", "${s.totalFocusMin}", C.Gold, Modifier.weight(1f))
                StatBlock("ACTIVE DAYS", "${s.streakHistory.size}", C.Purple, Modifier.weight(1f))
            }
        }
        SysWindow {
            val unlockedAch = Catalog.achievements.count { game.achUnlocked(it.id) }
            SysHeader("ACHIEVEMENTS", "$unlockedAch/${Catalog.achievements.size}")
            Spacer(Modifier.height(8.dp))
            Catalog.achievements.forEach { a ->
                val prog = game.achProgress(a.id)
                val done = prog.first >= prog.second
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            a.name.uppercase(),
                            color = if (done) C.Gold else C.Text,
                            fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(a.desc, color = if (done) C.Muted else C.Dim, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (done) "DONE" else "${prog.first.coerceAtMost(prog.second)}/${prog.second}",
                        color = if (done) C.Gold else C.Muted,
                        fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
                    )
                }
            }
        }
        SysWindow {
            SysHeader("RANK LADDER")
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RANKS.forEach { r ->
                    val reached = s.level >= r.minLevel
                    val current = r.id == rank.id
                    Column(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (current) r.color.copy(alpha = 0.22f) else Color(0x66070F1C))
                            .border(
                                1.dp,
                                if (current) r.color else if (reached) r.color.copy(alpha = 0.5f) else C.Border.copy(alpha = 0.25f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(r.id, color = if (reached) r.color else C.Dim, fontSize = 13.sp, fontFamily = C.Mono, fontWeight = FontWeight.Black)
                        Text("Lv${r.minLevel}", color = if (reached) C.Muted else C.Dim, fontSize = 7.sp, fontFamily = C.Mono)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "CLIMB: E → D → C → B → A → S → NATIONAL → SHADOW MONARCH",
                color = C.Muted, fontSize = 8.sp, fontFamily = C.Mono, letterSpacing = 0.6.sp, lineHeight = 12.sp
            )
        }
        SysWindow {
            SysHeader("TITLE")
            Spacer(Modifier.height(6.dp))
            Text(
                "EQUIPPED: " + (Catalog.titleById(s.titleEquipped)?.name ?: "Awakened").uppercase(),
                color = C.Cyan,
                fontSize = 13.sp,
                fontFamily = C.Mono,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(8.dp))
            SysButton("CHANGE TITLE") { showTitles = true }
        }
        SysButton("ASK PALLY ABOUT MY STATUS", color = C.Cyan) {
            shareText(ctx, buildStatsText(game))
        }
        Spacer(Modifier.height(8.dp))
        SysButton("SHARE PROGRESS CARD", color = C.Gold) {
            shareText(ctx, buildProgressCard(game))
        }
        Spacer(Modifier.height(4.dp))
    }
    if (showTitles) {
        SysDialog("TITLES", onDismiss = { showTitles = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Catalog.titles.forEach { t ->
                    val owned = s.titlesOwned.contains(t.id)
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .border(1.dp, if (owned) C.Border.copy(alpha = 0.6f) else C.Border.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .clickable(enabled = owned) {
                                game.equipTitle(t.id)
                                showTitles = false
                            }
                            .padding(10.dp)
                    ) {
                        Text(
                            t.name.uppercase(),
                            color = if (owned) C.Text else C.Dim,
                            fontSize = 12.sp,
                            fontFamily = C.Mono,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            if (owned) t.desc else "LOCKED · ${t.desc}",
                            color = if (owned) C.Muted else C.Dim,
                            fontSize = 10.sp,
                            fontFamily = C.Mono
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                SysButton("CLOSE") { showTitles = false }
            }
        }
    }
}

@Composable
fun StatRow(game: Game, label: String, value: Int, key: String, color: Color) {
    val s = game.st
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp, modifier = Modifier.width(52.dp))
        Text("$value", color = color, fontSize = 15.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
        SysBar((value / 60f).coerceAtMost(1f), color, Modifier.weight(1f), 7.dp)
        if (s.statPoints > 0) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(26.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color.copy(alpha = 0.16f))
                    .border(1.dp, color.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .clickable { game.spendStat(key) },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = color, fontSize = 15.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
            }
        }
    }
}
