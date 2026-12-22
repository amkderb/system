package com.ace.system

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(game: Game, onBack: () -> Unit, onOpenLock: () -> Unit) {
    val rev = game.rev
    val s = game.st
    val ctx = LocalContext.current
    var nameText by remember { mutableStateOf(s.name) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmResetToday by remember { mutableStateOf(false) }
    var confirmRespec by remember { mutableStateOf(false) }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        game.setReminders(granted)
        if (granted) Reminders.schedule(ctx) else Reminders.cancel(ctx)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            } catch (_: Throwable) {
                ""
            }
            val ok = game.importBackup(text)
            game.pushNotice(
                if (ok) "[SYSTEM] Backup restored" else "[SYSTEM] Import failed",
                if (ok) listOf("Progress restored from file.") else listOf("That file is not a valid System backup."),
                if (ok) "complete" else "penalty"
            )
            if (ok) nameText = game.st.name
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SysButton("BACK", color = C.Muted) { onBack() }
            Spacer(Modifier.width(10.dp))
            Text("SETTINGS", color = C.Text, fontSize = 16.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
        SysWindow {
            SysHeader("HUNTER")
            Spacer(Modifier.height(8.dp))
            Text("NAME", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SysField(nameText, { nameText = it.take(16) }, "ENTER YOUR NAME")
                }
                Spacer(Modifier.width(8.dp))
                SysButton("SAVE NAME", enabled = nameText.trim().isNotEmpty()) {
                    game.rename(nameText.trim())
                    game.pushNotice("[SYSTEM] Name saved", listOf("You are now ${nameText.trim()}."), "complete")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Respec: return every stat point you spent back to the pool and put it somewhere else.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            SysButton("RESET STAT POINTS", color = C.Gold) { confirmRespec = true }
        }
        SysWindow {
            SysHeader("DAILY QUEST")
            Spacer(Modifier.height(4.dp))
            Text(
                "Missed a quest you already cleared, or want a clean run at today? Reset tonight's quests without a penalty.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            SysButton("RESET TODAY'S QUESTS", color = C.Gold) { confirmResetToday = true }
        }
        SysWindow {
            SysHeader("DARK LOCK")
            Spacer(Modifier.height(4.dp))
            Text(
                "Seal distracting apps when you pass your daily limit. Optional: nothing is tracked or blocked until you turn it on.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            SysButton("OPEN DARK LOCK", color = C.Cyan) { onOpenLock() }
        }
        SysWindow {
            SysHeader("BACKUP")
            Spacer(Modifier.height(4.dp))
            Text(
                "Everything lives on this phone. Export a JSON backup to Downloads/System or restore one.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton("EXPORT BACKUP", Modifier.weight(1f)) {
                    val res = game.exportBackup()
                    game.pushNotice("[SYSTEM] Backup exported", listOf(res), "complete")
                }
                SysButton("IMPORT BACKUP", Modifier.weight(1f), color = C.Cyan) {
                    try { importer.launch(arrayOf("*/*")) } catch (_: Throwable) {}
                }
            }
        }
        SysWindow {
            SysHeader("PREFERENCES")
            Spacer(Modifier.height(6.dp))
            SwitchRow("HAPTICS", s.haptics) { game.setHaptics(it) }
            Spacer(Modifier.height(6.dp))
            SwitchRow("SOUND", s.sound) { game.setSound(it) }
            if (s.sound) {
                Spacer(Modifier.height(6.dp))
                SwitchRow("SOUND · LEVEL UP", s.soundLevel) { game.setSoundLevel(it) }
                Spacer(Modifier.height(6.dp))
                SwitchRow("SOUND · GATE", s.soundGate) { game.setSoundGate(it) }
                Spacer(Modifier.height(6.dp))
                SwitchRow("SOUND · CHIMES", s.soundChime) { game.setSoundChime(it) }
            }
            Spacer(Modifier.height(6.dp))
            SwitchRow("DAILY REMINDERS", s.reminders) { on ->
                if (on) {
                    val needsPerm = Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    if (needsPerm) {
                        try { notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) } catch (_: Throwable) {
                            game.setReminders(true)
                            Reminders.schedule(ctx)
                        }
                    } else {
                        game.setReminders(true)
                        Reminders.schedule(ctx)
                    }
                } else {
                    game.setReminders(false)
                    Reminders.cancel(ctx)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("REMINDER TIMES", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(5.dp))
            Text("QUEST NUDGE", color = C.Dim, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(16, 17, 18, 19, 20).forEach { h ->
                    SysChip("%02d:00".format(h), s.reminderEvening == h) {
                        game.setReminderTimes(h, s.reminderLate)
                        if (game.st.reminders) Reminders.schedule(ctx)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("PENALTY WARNING", color = C.Dim, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(21, 22, 23).forEach { h ->
                    SysChip("%02d:00".format(h), s.reminderLate == h) {
                        game.setReminderTimes(s.reminderEvening, h)
                        if (game.st.reminders) Reminders.schedule(ctx)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Reminders: ${"%02d".format(s.reminderEvening)}:00 Daily Quest nudge and ${"%02d".format(s.reminderLate)}:00 penalty warning, only while today's quest is unfinished.",
                color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp
            )
        }
        SysWindow {
            SysHeader("SYSTEM LOG", if (s.sysLog.isNotEmpty()) "${s.sysLog.size}" else "")
            Spacer(Modifier.height(6.dp))
            if (s.sysLog.isEmpty()) {
                Text(
                    "No entries yet. Quests, loot, gates and penalties will show here.",
                    color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
                )
            } else {
                s.sysLog.take(10).forEach { line ->
                    Text(line.uppercase(), color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
                    Spacer(Modifier.height(2.dp))
                }
                if (s.sysLog.size > 10) {
                    Text("+${s.sysLog.size - 10} OLDER ENTRIES KEPT IN BACKUPS.", color = C.Dim, fontSize = 9.sp, fontFamily = C.Mono)
                }
            }
        }
        SysWindow {
            SysHeader("ABOUT")
            Spacer(Modifier.height(6.dp))
            Text(
                "SYSTEM v${BuildConfig.VERSION_NAME}",
                color = C.Cyan, fontSize = 13.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Offline. No ads. No accounts. No tracking.\nAll progress, loot and history stay on this phone.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "THE SYSTEM CHOSE YOU. Clear the Daily Quest before midnight, enter the Gates to grind focus and loot, ARISE the shadows of the fallen, and climb from E-Rank to Shadow Monarch.",
                color = C.Glow, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            SysButton("ASK PALLY ABOUT MY STATUS", color = C.Cyan) { shareText(ctx, buildStatsText(game)) }
        }
        SysButton("RESET ALL PROGRESS", modifier = Modifier.fillMaxWidth(), color = C.Danger) { confirmReset = true }
        Spacer(Modifier.height(8.dp))
    }
    if (confirmResetToday) {
        SysDialog("RESET TODAY'S QUESTS?", onDismiss = { confirmResetToday = false }) {
            Text(
                "Every daily and custom quest goes back to not done. No penalty, no streak loss.",
                color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, lineHeight = 16.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton("RESET", Modifier.weight(1f), color = C.Gold) {
                    game.resetTodayQuests()
                    confirmResetToday = false
                }
                SysButton("CANCEL", Modifier.weight(1f), color = C.Muted) { confirmResetToday = false }
            }
        }
    }
    if (confirmRespec) {
        SysDialog("RESET STAT POINTS?", onDismiss = { confirmRespec = false }) {
            Text(
                "Every STR / AGI / VIT / INT / SENSE goes back to 10 and all spent points return to the pool. Spend them again on Status.",
                color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, lineHeight = 16.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton("RESET", Modifier.weight(1f), color = C.Gold) {
                    game.respecStats()
                    confirmRespec = false
                }
                SysButton("CANCEL", Modifier.weight(1f), color = C.Muted) { confirmRespec = false }
            }
        }
    }
    if (confirmReset) {
        SysDialog("RESET EVERYTHING?", onDismiss = { confirmReset = false }) {
            Text(
                "This erases your hunter, loot, workouts, focus history and settings on this phone. It cannot be undone.",
                color = C.Muted, fontSize = 11.sp, fontFamily = C.Mono, lineHeight = 16.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysButton("RESET", Modifier.weight(1f), color = C.Danger) {
                    DarkLock.stop(ctx)
                    game.resetAll()
                    confirmReset = false
                    onBack()
                }
                SysButton("CANCEL", Modifier.weight(1f), color = C.Muted) { confirmReset = false }
            }
        }
    }
}

@Composable
fun LockScreen(game: Game, onBack: () -> Unit) {
    val rev = game.rev
    val ctx = LocalContext.current
    val s = game.st
    var usageOk by remember { mutableStateOf(DarkLock.hasUsageAccess(ctx)) }
    var overlayOk by remember { mutableStateOf(DarkLock.hasOverlay(ctx)) }
    var apps by remember { mutableStateOf(listOf<AppEntry>()) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { DarkLock.loadApps(ctx) }
        while (true) {
            usageOk = DarkLock.hasUsageAccess(ctx)
            overlayOk = DarkLock.hasOverlay(ctx)
            delay(1000L)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SysButton("BACK", color = C.Muted) { onBack() }
            Spacer(Modifier.width(10.dp))
            Text("DARK LOCK", color = C.Text, fontSize = 16.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
        SysWindow(glow = C.Cyan) {
            Text("DARK LOCK", color = C.Cyan, fontSize = 18.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "The System seals an app for the day when you run past its limit. Everything is optional and lives on this phone.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 15.sp
            )
            Spacer(Modifier.height(10.dp))
            PermRow("USAGE ACCESS", usageOk, "Lets the System see how long an app was open today.") {
                try { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (_: Throwable) {}
            }
            Spacer(Modifier.height(8.dp))
            PermRow("DRAW OVER OTHER APPS", overlayOk, "Needed to show the Dark Lock screen over a sealed app.") {
                try {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)))
                } catch (_: Throwable) {}
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("DARK LOCK ON", color = C.Text, fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(
                        if (s.darkLockEnabled) "The System is watching limits." else "Off. No app is limited.",
                        color = if (s.darkLockEnabled) C.Cyan else C.Muted, fontSize = 9.sp, fontFamily = C.Mono
                    )
                }
                androidx.compose.material3.Switch(
                    checked = s.darkLockEnabled,
                    onCheckedChange = { on ->
                        if (on) {
                            if (usageOk && overlayOk) {
                                game.setDarkLock(true)
                                DarkLock.start(ctx)
                            } else {
                                game.pushNotice("[DARK LOCK] Permissions needed", listOf("Grant USAGE ACCESS and DRAW OVER OTHER APPS first."), "penalty")
                            }
                        } else {
                            game.setDarkLock(false)
                            DarkLock.stop(ctx)
                        }
                    },
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = C.Cyan,
                        checkedTrackColor = C.Blue.copy(alpha = 0.5f),
                        uncheckedThumbColor = C.Muted,
                        uncheckedTrackColor = C.Bg2
                    )
                )
            }
        }
        SysWindow {
            SysHeader("DAILY LIMITS", if (apps.isNotEmpty()) "${apps.size} APPS" else "")
            Spacer(Modifier.height(4.dp))
            Text(
                "Pick an app, then a daily limit. BLOCK seals it all day. Hit the limit and Dark Lock takes the screen until you return to your training.",
                color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            if (apps.isEmpty()) {
                Text("No apps found yet. Grant usage access and come back.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono)
            }
            apps.sortedBy { it.label.lowercase() }.forEach { app ->
                val cur = s.appLimits[app.pkg] ?: 0
                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(app.label.take(26).uppercase(), color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        LimitChip("OFF", cur == 0) { game.setAppLimit(app.pkg, 0) }
                        LimitChip("15M", cur == 15) { game.setAppLimit(app.pkg, 15) }
                        LimitChip("30M", cur == 30) { game.setAppLimit(app.pkg, 30) }
                        LimitChip("1H", cur == 60) { game.setAppLimit(app.pkg, 60) }
                        LimitChip("2H", cur == 120) { game.setAppLimit(app.pkg, 120) }
                        LimitChip("BLOCK", cur == -1, C.Danger) { game.setAppLimit(app.pkg, -1) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun PermRow(label: String, ok: Boolean, hint: String, onGrant: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(if (ok) "GRANTED" else hint, color = if (ok) C.Green else C.Muted, fontSize = 9.sp, fontFamily = C.Mono, lineHeight = 13.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (ok) {
            Text("READY", color = C.Green, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        } else {
            SysButton("GRANT", color = C.Cyan, modifier = Modifier.semantics { contentDescription = "grant $label" }) { onGrant() }
        }
    }
}

@Composable
fun LimitChip(text: String, selected: Boolean, color: Color = C.Glow, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (selected) color.copy(alpha = 0.25f) else Color(0x66050A14))
            .border(1.dp, if (selected) color else C.Border.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(text, color = if (selected) color else C.Muted, fontSize = 8.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}
