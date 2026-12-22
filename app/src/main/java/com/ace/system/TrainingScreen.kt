package com.ace.system

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.floor

@Composable
fun TrainingScreen(game: Game) {
    val rev = game.rev
    val s = game.st
    var exercise by remember { mutableStateOf("Push-ups") }
    var countText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var session by remember { mutableStateOf(listOf<WorkoutSet>()) }
    var timerTotal by remember { mutableStateOf(60) }
    var remain by remember { mutableStateOf(60) }
    var running by remember { mutableStateOf(false) }
    var restRemain by remember { mutableStateOf(60) }
    var restOn by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val ctx = LocalContext.current
    LaunchedEffect(restOn) {
        while (restOn && restRemain > 0) {
            delay(1000L)
            restRemain -= 1
            if (restRemain <= 0) {
                restOn = false
                try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Throwable) {}
                if (game.st.sound && game.st.soundChime) SoundFx.play(ctx, "complete")
            }
        }
    }
    LaunchedEffect(running) {
        while (running && remain > 0) {
            delay(1000L)
            remain -= 1
            if (remain == 0) {
                running = false
                try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Throwable) {}
                if (game.st.sound && game.st.soundChime) SoundFx.play(ctx, "complete")
                game.pushNotice("[TIMER] Time's up", listOf("$timerTotal seconds complete.", "Get back to the set."), "quest")
            }
        }
    }
    val isPlank = exercise == "Plank"
    val isCardioMin = exercise == "In-place Cardio"
    val setUnit = when { isPlank -> "sec"; isCardioMin -> "min"; else -> "reps" }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysWindow {
            SysHeader("PRESET ROUTINES", "${Catalog.routines.size} READY")
            Spacer(Modifier.height(6.dp))
            Text("ONE TAP LOGS THE WHOLE ROUTINE. NO SETUP, NO CHOOSING.", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
            Spacer(Modifier.height(8.dp))
            Catalog.routines.forEach { r ->
                Text(
                    r.name.uppercase() + " · " + r.tag,
                    color = C.Text, fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    r.items.joinToString(" · ") { item ->
                        if (item.km > 0f) "${item.name} ${fmtW(item.km)} km"
                        else "${item.name} ${item.sets}×${item.count}" + when (item.unit) {
                            "SEC" -> "s"
                            "MIN" -> " min"
                            else -> ""
                        }
                    },
                    color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "LAST: " + (if (game.routineLast(r.id).isEmpty()) "—" else game.routineLast(r.id)),
                    color = C.Dim, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(6.dp))
                SysButton(
                    "LOG ROUTINE",
                    color = C.Cyan,
                    modifier = Modifier.semantics { contentDescription = "log routine ${r.name}" }
                ) { game.logRoutine(r.id) }
                Spacer(Modifier.height(12.dp))
            }
        }

        SysWindow {
            SysHeader("WORKOUT LOG")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Catalog.exercises.chunked(3).forEach { rowEx ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowEx.forEach { ex ->
                            SysChip(ex, exercise == ex) {
                                if (exercise != ex) {
                                    exercise = ex
                                    session = emptyList()
                                    countText = ""
                                    weightText = ""
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(1.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isPlank) "SECONDS" else if (isCardioMin) "MINUTES" else "REPS", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                    Spacer(Modifier.height(4.dp))
                    SysField(countText, { v -> countText = v.filter { it.isDigit() }.take(5) }, "TYPE", numeric = true)
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("WEIGHT", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
                    Spacer(Modifier.height(4.dp))
                    SysField(weightText, { v -> weightText = v.filter { it.isDigit() || it == '.' }.take(5) }, "KG (OPT)", decimal = true)
                }
            }
            Spacer(Modifier.height(10.dp))
            SysButton("LOG SET", color = C.Cyan) {
                val c = countText.trim().toIntOrNull()
                if (c != null && c > 0) {
                    val w = weightText.trim().toFloatOrNull() ?: 0f
                    session = session + WorkoutSet(c, w)
                    countText = ""
                    weightText = ""
                    focus.clearFocus()
                    restRemain = 60
                    restOn = true
                }
            }
            if (restOn) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("REST ${mmss(restRemain)}", color = C.Cyan, fontSize = 14.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("Next set is waiting.", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    SysChip("-15", false, C.Muted) {
                        restRemain = (restRemain - 15).coerceAtLeast(0)
                        if (restRemain <= 0) restOn = false
                    }
                    Spacer(Modifier.width(4.dp))
                    SysChip("+15", false, C.Cyan) { restRemain += 15 }
                    Spacer(Modifier.width(4.dp))
                    SysChip("SKIP", false, C.Danger) { restOn = false }
                }
            }
            if (session.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                session.forEachIndexed { i, set ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("SET ${i + 1}", color = C.Cyan, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.width(54.dp))
                        Text(
                            "${set.count} $setUnit" + (if (set.weight > 0f) " × ${fmtW(set.weight)} kg" else ""),
                            color = C.Text, fontSize = 11.sp, fontFamily = C.Mono
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SysButton("FINISH WORKOUT", color = C.Green) {
                    if (session.isNotEmpty()) {
                        game.logWorkout(exercise, session)
                        session = emptyList()
                    }
                    focus.clearFocus()
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Log 30 push-ups, sit-ups or squats and the System clears that daily quest for you. Cardio is logged in minutes, Running in km.", color = C.Dim, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
        }

        SysWindow {
            SysHeader("TIMER")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 60, 90, 120).forEach { sec ->
                    SysChip(mmss(sec), timerTotal == sec) {
                        timerTotal = sec
                        remain = sec
                        running = false
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                mmss(remain),
                color = if (running) C.Cyan else C.Glow,
                fontSize = 44.sp,
                fontFamily = C.Mono,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton(if (running) "STOP TIMER" else "START TIMER", Modifier.weight(1f), color = C.Cyan) {
                    if (!running) {
                        if (remain <= 0) remain = timerTotal
                        running = true
                    } else {
                        running = false
                    }
                }
                SysButton("RESET", Modifier.weight(1f), color = C.Muted) {
                    running = false
                    remain = timerTotal
                }
            }
        }

        val history = s.workouts.filter { it.exercise == exercise }.sortedByDescending { it.ts }
        SysWindow {
            SysHeader("PERSONAL RECORDS", exercise.uppercase())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBlock("PR ${if (isPlank || isCardioMin) "TIME" else "REPS"}", "${game.prCount(exercise)}", C.Cyan, Modifier.weight(1f))
                StatBlock("PR WEIGHT", "${fmtW(game.prWeight(exercise))} KG", C.Gold, Modifier.weight(1f))
                StatBlock("SESSIONS", "${history.size}", C.Glow, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            if (history.isEmpty()) {
                Text("No sessions logged for $exercise yet.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono)
            }
            history.take(5).forEach { w ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(shortDate(w.ts).uppercase(), color = C.Cyan, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(formatSets(w, isPlank), color = C.Text, fontSize = 10.sp, fontFamily = C.Mono)
                    }
                    Text("+${w.xp} XP", color = C.Gold, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                }
            }
        }

        SysWindow {
            SysHeader("PROGRESS", "LAST 7 SESSIONS")
            Spacer(Modifier.height(8.dp))
            if (history.isEmpty()) {
                Text("Log a workout to start the chart.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono)
            } else {
                VolumeChart(history.take(7).reversed(), C.Glow, Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun formatSets(w: WorkoutEntry, plank: Boolean): String {
    return w.sets.joinToString(" · ") { st ->
        val base = if (plank) "${st.count}s" else if (w.exercise == "In-place Cardio") "${st.count} min" else "${st.count}×"
        base + (if (st.weight > 0f) " @ ${fmtW(st.weight)}kg" else "")
    }
}

private fun setVolume(st: WorkoutSet): Int = (st.count * (if (st.weight > 0f) st.weight else 1f)).toInt()

@Composable
fun VolumeChart(entries: List<WorkoutEntry>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        if (entries.isEmpty()) return@Canvas
        val vols = entries.map { e -> e.sets.sumOf { setVolume(it) } }
        val maxV = (vols.maxOrNull() ?: 1).coerceAtLeast(1)
        val gap = size.width * 0.04f
        val bw = (size.width - gap * (entries.size + 1)) / entries.size
        entries.forEachIndexed { i, e ->
            val v = vols[i]
            val h = size.height * 0.88f * v.toFloat() / maxV.toFloat()
            val x = gap + i * (bw + gap)
            drawRect(Color(0xFF0A2038), topLeft = Offset(x, 0f), size = Size(bw, size.height))
            drawRect(color.copy(alpha = 0.85f), topLeft = Offset(x, size.height - h), size = Size(bw, h))
            drawRect(color, topLeft = Offset(x, size.height - h), size = Size(bw, 3f))
        }
    }
}
