package com.ace.system

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingScreen(game: Game) {
    var name by remember { mutableStateOf("") }
    Box(
        Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(30.dp))
            SysWindow(glow = C.Cyan) {
                Text("[ SYSTEM ]", color = C.Cyan, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 3.sp)
                Spacer(Modifier.height(12.dp))
                Text(
                    "YOU HAVE ACQUIRED THE\nQUALIFICATIONS\nTO BE A PLAYER.",
                    color = C.Text,
                    fontSize = 19.sp,
                    fontFamily = C.Mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    lineHeight = 26.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "DAILY QUESTS · FOCUS GATES · SHADOWS · RANKS",
                    color = C.Muted,
                    fontSize = 9.sp,
                    fontFamily = C.Mono,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "WILL YOU ACCEPT?",
                    color = C.Glow,
                    fontSize = 14.sp,
                    fontFamily = C.Mono,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(22.dp))
                Text("HUNTER NAME", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(6.dp))
                SysField(name, { name = it.take(16) }, "ENTER YOUR NAME")
                Spacer(Modifier.height(18.dp))
                SysButton(
                    "ACCEPT THE SYSTEM",
                    modifier = Modifier.fillMaxWidth(),
                    color = C.Cyan,
                    enabled = name.trim().isNotEmpty()
                ) { game.completeOnboarding(name) }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Everything stays on this phone.\nNo accounts. No ads.",
                color = C.Dim,
                fontSize = 10.sp,
                fontFamily = C.Mono,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}
