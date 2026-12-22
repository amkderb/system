package com.ace.system

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val startTab = if (intent?.getStringExtra("open_tab") == "gate") 3 else 0
        setContent { SystemRoot(startTab) }
    }

    override fun onStop() {
        super.onStop()
        try { GateWatch.onLeftApp?.invoke() } catch (_: Throwable) {}
    }
}

@Composable
fun SystemRoot(startTab: Int = 0) {
    val ctx = LocalContext.current.applicationContext
    val game = remember { Game(ctx) }
    val rev = game.rev
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        ScanlineBg()
        if (!game.st.onboarded) {
            OnboardingScreen(game)
        } else {
            MainShell(game, startTab)
        }
        SystemPopupHost(game)
        AriseOverlay(game)
    }
}

@Composable
fun MainShell(game: Game, startTab: Int = 0) {
    val rev = game.rev
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(startTab) }
    var sub by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            game.processDaily()
            delay(10000L)
        }
    }
    LaunchedEffect(Unit) { DarkLock.ensure(ctx) }
    LaunchedEffect(Unit) { Shortcuts.ensure(ctx) }
    LaunchedEffect(game.st.reminders) {
        if (game.st.reminders) Reminders.schedule(ctx) else Reminders.cancel(ctx)
    }
    BackHandler(enabled = sub.isNotEmpty()) {
        if (sub == "lock") sub = "settings" else sub = ""
    }
    BackHandler(enabled = sub.isEmpty() && tab != 0) {
        tab = 0
    }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        if (sub.isEmpty()) {
            TopBar(game, onMenu = { sub = "settings" })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> StatusScreen(game)
                    1 -> QuestsScreen(game)
                    2 -> TrainingScreen(game)
                    3 -> GateScreen(game)
                    else -> ArmoryScreen(game)
                }
            }
            BottomNav(tab = tab) { tab = it }
        } else {
            if (sub == "lock") {
                LockScreen(game, onBack = { sub = "settings" })
            } else {
                SettingsScreen(game, onBack = { sub = "" }, onOpenLock = { sub = "lock" })
            }
        }
    }
}

@Composable
fun TopBar(game: Game, onMenu: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).background(C.Cyan))
        Spacer(Modifier.width(8.dp))
        Text(
            "THE SYSTEM",
            color = C.Text,
            fontSize = 14.sp,
            fontFamily = C.Mono,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.weight(1f)
        )
        val rank = rankForLevel(game.st.level)
        Text("Lv ${game.st.level} · ${rank.id}", color = C.Glow, fontSize = 11.sp, fontFamily = C.Mono, letterSpacing = 1.sp)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.clip(RoundedCornerShape(4.dp))
                .border(1.dp, C.Border.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .clickable { onMenu() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("MENU", color = C.Glow, fontSize = 10.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
    }
}

private val TABS = listOf("STATUS", "QUESTS", "TRAIN", "GATE", "ARMORY")

@Composable
fun BottomNav(tab: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color(0xF2050A14))
            .border(1.dp, C.Border.copy(alpha = 0.25f))
            .padding(vertical = 4.dp)
    ) {
        TABS.forEachIndexed { i, name ->
            val sel = i == tab
            Column(
                Modifier.weight(1f).clickable { onSelect(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (sel) {
                    Box(Modifier.width(26.dp).height(2.dp).background(C.Cyan))
                    Spacer(Modifier.height(3.dp))
                } else {
                    Spacer(Modifier.height(5.dp))
                }
                NavGlyph(i, if (sel) C.Cyan else C.Dim, Modifier.size(20.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    name,
                    color = if (sel) C.Cyan else C.Dim,
                    fontSize = 8.sp,
                    fontFamily = C.Mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}
