package com.ace.system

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ArmoryScreen(game: Game) {
    val rev = game.rev
    val s = game.st
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysWindow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SysHeader("ARMORY")
                    Spacer(Modifier.height(4.dp))
                    Text("GEAR · TITLES · CONSUMABLES", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("COINS", color = C.Muted, fontSize = 8.sp, fontFamily = C.Mono, letterSpacing = 1.5.sp)
                    Text("${s.coins}", color = C.Gold, fontSize = 22.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Catalog.slots.forEach { slot ->
                val id = s.equipped[slot]
                val g = id?.let { Catalog.gearById(it) }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(slot, color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.sp, modifier = Modifier.width(64.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            g?.name?.uppercase() ?: "EMPTY",
                            color = g?.let { rarityColor(it.rarity) } ?: C.Dim,
                            fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        if (g != null) Text(gearBonus(g), color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    if (g != null) {
                        Box(
                            Modifier.clip(RoundedCornerShape(4.dp))
                                .border(1.dp, C.Danger.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .clickable { game.unequip(slot) }
                                .semantics { contentDescription = "unequip $slot" }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("OFF", color = C.Danger, fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        SysWindow {
            SysHeader("GEAR", "${s.gearOwned.size} OWNED")
            Spacer(Modifier.height(6.dp))
            if (s.gearOwned.isEmpty()) {
                Text("No gear yet. Clear quests and gates for loot, or buy from the Shop below.", color = C.Muted, fontSize = 10.sp, fontFamily = C.Mono, lineHeight = 14.sp)
            }
            s.gearOwned.forEach { id ->
                val g = Catalog.gearById(id) ?: return@forEach
                val equipped = s.equipped[g.slot] == g.id
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            g.name.uppercase(),
                            color = rarityColor(g.rarity),
                            fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text("${g.rarity} · ${g.slot} · ${gearBonus(g)}", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    if (equipped) {
                        Text("EQUIPPED", color = C.Green, fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    } else {
                        SysButton("EQUIP", color = rarityColor(g.rarity), modifier = Modifier.semantics { contentDescription = "equip ${g.name}" }) {
                            game.equip(g.id)
                        }
                    }
                }
            }
        }

        SysWindow {
            SysHeader("SHOP")
            Spacer(Modifier.height(8.dp))
            Text("CONSUMABLES", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(4.dp))
            ShopConsumable("HP POTION", "Heals 30 HP · 40 coins", "BUY POTION", "potion") { game.buyPotion() }
            Spacer(Modifier.height(6.dp))
            ShopConsumable("STREAK FREEZE", "Saves your streak once · 100 coins", "BUY FREEZE", "freeze") { game.buyFreeze() }
            Spacer(Modifier.height(10.dp))
            Text("GEAR", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(4.dp))
            Catalog.gear.forEach { g ->
                val owned = s.gearOwned.contains(g.id)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            g.name.uppercase(),
                            color = rarityColor(g.rarity),
                            fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text("${gearBonus(g)} · ${g.price} coins", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    if (owned) {
                        Text("OWNED", color = C.Green, fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                    } else {
                        SysButton("BUY", color = C.Gold, modifier = Modifier.semantics { contentDescription = "buy ${g.name}" }) {
                            game.buyGear(g.id)
                        }
                    }
                }
            }
        }

        SysWindow {
            SysHeader("CONSUMABLES")
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("HP POTIONS: ${s.potions}", color = C.Text, fontSize = 12.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                    Text("Restores 30 HP.", color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
                }
                SysButton("USE", color = C.Green, enabled = s.potions > 0 && s.hp < game.maxHp()) { game.usePotion() }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "STREAK FREEZES: ${s.freezes} — used automatically when you miss a Daily Quest.",
                color = C.Text, fontSize = 11.sp, fontFamily = C.Mono
            )
        }

        SysWindow {
            SysHeader("TITLES", "${s.titlesOwned.size}/${Catalog.titles.size}")
            Spacer(Modifier.height(6.dp))
            Catalog.titles.forEach { t ->
                val owned = s.titlesOwned.contains(t.id)
                val eq = s.titleEquipped == t.id
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            t.name.uppercase(),
                            color = if (owned) C.Cyan else C.Dim,
                            fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                        )
                        Text(if (owned) t.desc else "LOCKED · ${t.desc}", color = if (owned) C.Muted else C.Dim, fontSize = 9.sp, fontFamily = C.Mono)
                    }
                    if (eq) {
                        Text("EQUIPPED", color = C.Green, fontSize = 9.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold)
                    } else if (owned) {
                        SysButton("EQUIP", modifier = Modifier.semantics { contentDescription = "equip title ${t.name}" }) {
                            game.equipTitle(t.id)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
fun ShopConsumable(name: String, sub: String, btn: String, key: String, onBuy: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = C.Text, fontSize = 11.sp, fontFamily = C.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(sub, color = C.Muted, fontSize = 9.sp, fontFamily = C.Mono)
        }
        SysButton(btn, color = C.Gold, modifier = Modifier.semantics { contentDescription = "buy $key" }) { onBuy() }
    }
}
