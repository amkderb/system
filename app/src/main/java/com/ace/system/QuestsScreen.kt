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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun QuestsScreen(game: Game) {
    val rev = game.rev
    val s = game.st
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var editing by remember { mutableStateOf<DailyQuest?>(null) }
    var adding by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = System.currentTimeMillis()
            game.processDaily()
        }
    }
    val left = millisToMidnight(now)
    val doneCount = s.daily.count { it.done }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysWindow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SysHeader("DAILY QUEST")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "CLEAR ALL BEFORE MIDNIGHT OR THE SYSTEM COLLECTS A PENALTY.",
                        color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("RESETS IN", color = C.Muted, fontSize = 8.sp, fontFamily = C.Mono, letterSpacing = 1.5.sp)
                    Text(
                        hms(left),
                        color = if (left < 7200000L) C.Danger else C.Cyan,
                        fontSize = 18.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SysBar(doneCount.toFloat() / s.daily.size.toFloat().coerceAtLeast(1f), if (s.dailyCompleted) C.Green else C.Glow)
            Spacer(Modifier.height(6.dp))
            Row {
                Text("$doneCount / ${s.daily.size} COMPLETE", color = C.Text, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
                Spacer(Modifier.weight(1f))
                if (s.dailyCompleted) {
                    Text("STREAK ${s.streak} SECURED", color = C.Green, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                }
            }
        }
        SysWindow {
            SysHeader("TODAY'S QUESTS")
            Spacer(Modifier.height(6.dp))
            s.daily.forEach { q ->
                DailyRow(q, onCheck = { game.toggleDaily(q.id) }, onEdit = { editing = q })
                Spacer(Modifier.height(6.dp))
            }
            if (s.dailyCompleted) {
                Text(
                    "[ DAILY QUEST COMPLETE · +50 XP BONUS CLAIMED ]",
                    color = C.Green, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp
                )
            }
        }
        SysWindow {
            SysHeader("CUSTOM QUESTS", "${s.custom.size}")
            Spacer(Modifier.height(6.dp))
            if (s.custom.isEmpty()) {
                Text(
                    "No custom quests yet. Add your own trial with its own difficulty and XP.",
                    color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
                )
                Spacer(Modifier.height(8.dp))
            }
            s.custom.forEach { q ->
                CustomRow(q, onCheck = { game.toggleCustom(q.id) }, onDelete = { game.deleteCustom(q.id) })
                Spacer(Modifier.height(6.dp))
            }
            SysButton("ADD QUEST") { adding = true }
        }
        SysWindow {
            SysHeader("PENALTY", "THE SYSTEM")
            Spacer(Modifier.height(4.dp))
            Text(
                "Fail the Daily Quest and the System takes 20 HP at midnight. If HP hits 0, one random stat drops by 1. Streak freezes shield your streak (you hold ${s.freezes}).",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 15.sp
            )
        }
        Spacer(Modifier.height(4.dp))
    }
    editing?.let { q ->
        EditQuestDialog(q, onDismiss = { editing = null }) { v ->
            game.setDailyTarget(q.id, v)
            editing = null
        }
    }
    if (adding) {
        AddQuestDialog(onDismiss = { adding = false }) { title, diff ->
            game.addCustomQuest(title, diff)
            adding = false
        }
    }
}

@Composable
fun DailyRow(q: DailyQuest, onCheck: () -> Unit, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (q.done) Color(0x1A34D399) else Color(0x99060D19))
            .border(1.dp, if (q.done) C.Green.copy(alpha = 0.6f) else C.Border.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                q.title.uppercase(),
                color = if (q.done) C.Green else C.Text,
                fontSize = 13.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${fmtNum(q.target)} ${q.unit} · +${q.xp} XP",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 0.8.sp
            )
        }
        if (!q.done) {
            Box(
                Modifier.clip(RoundedCornerShape(4.dp))
                    .border(1.dp, C.Border.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .clickable { onEdit() }
                    .semantics { contentDescription = "edit ${q.title}" }
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Text("EDIT", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.width(6.dp))
        }
        Box(
            Modifier.clip(RoundedCornerShape(4.dp))
                .background(if (q.done) C.Green.copy(alpha = 0.2f) else C.Cyan.copy(alpha = 0.14f))
                .border(1.dp, if (q.done) C.Green else C.Cyan, RoundedCornerShape(4.dp))
                .clickable(enabled = !q.done) { onCheck() }
                .semantics { contentDescription = "check ${q.title}" }
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                if (q.done) "DONE" else "COMPLETE",
                color = if (q.done) C.Green else C.Cyan,
                fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun CustomRow(q: CustomQuest, onCheck: () -> Unit, onDelete: () -> Unit) {
    val color = when (q.difficulty) {
        "EASY" -> C.Green
        "HARD" -> C.Gold
        "BOSS" -> C.Danger
        else -> C.Glow
    }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (q.done) Color(0x1A34D399) else Color(0x99060D19))
            .border(1.dp, if (q.done) C.Green.copy(alpha = 0.6f) else C.Border.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                q.title.uppercase(),
                color = if (q.done) C.Green else C.Text,
                fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
            )
            Spacer(Modifier.height(2.dp))
            Text("${q.difficulty} · +${q.xp} XP", color = color, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 0.8.sp)
        }
        Box(
            Modifier.clip(RoundedCornerShape(4.dp))
                .border(1.dp, C.Danger.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                .clickable { onDelete() }
                .semantics { contentDescription = "delete ${q.title}" }
                .padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Text("X", color = C.Danger, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.clip(RoundedCornerShape(4.dp))
                .background(if (q.done) C.Green.copy(alpha = 0.2f) else C.Cyan.copy(alpha = 0.14f))
                .border(1.dp, if (q.done) C.Green else C.Cyan, RoundedCornerShape(4.dp))
                .clickable(enabled = !q.done) { onCheck() }
                .semantics { contentDescription = "check custom ${q.title}" }
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                if (q.done) "DONE" else "COMPLETE",
                color = if (q.done) C.Green else C.Cyan,
                fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun EditQuestDialog(q: DailyQuest, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var text by remember { mutableStateOf(fmtNum(q.target)) }
    SysDialog("EDIT ${q.title.uppercase()}", onDismiss = onDismiss) {
        Text("TARGET (${q.unit})", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        SysField(text, { v -> text = v.filter { ch -> ch.isDigit() || ch == '.' }.take(6) }, fmtNum(q.target), decimal = true)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SysButton("SAVE", Modifier.weight(1f)) {
                val v = text.toDoubleOrNull()
                if (v != null && v > 0.0) onSave(v)
            }
            SysButton("CANCEL", Modifier.weight(1f), color = C.Muted) { onDismiss() }
        }
    }
}

@Composable
fun AddQuestDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var diff by remember { mutableStateOf("NORMAL") }
    SysDialog("NEW CUSTOM QUEST", onDismiss = onDismiss) {
        Text("QUEST NAME", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        SysField(title, { title = it.take(28) }, "e.g. Read 10 pages")
        Spacer(Modifier.height(10.dp))
        Text("DIFFICULTY", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Catalog.difficulties.forEach { pair ->
                val d = pair.first
                SysChip(d, diff == d, if (d == "BOSS") C.Danger else C.Glow) { diff = d }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("REWARD: +${Catalog.difficultyXp(diff)} XP", color = C.Gold, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SysButton("CREATE QUEST", Modifier.weight(1f), enabled = title.trim().isNotEmpty()) { onCreate(title.trim(), diff) }
            SysButton("CANCEL", Modifier.weight(1f), color = C.Muted) { onDismiss() }
        }
    }
}
