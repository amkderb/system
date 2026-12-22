package com.ace.system

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.random.Random

class GameState {
    var name: String = ""
    var onboarded: Boolean = false
    var level: Int = 1
    var xp: Int = 0
    var statPoints: Int = 0
    var str: Int = 10
    var agi: Int = 10
    var vit: Int = 10
    var intel: Int = 10
    var sense: Int = 10
    var hp: Int = 100
    var coins: Int = 0
    var streak: Int = 0
    var bestStreak: Int = 0
    var freezes: Int = 0
    var potions: Int = 0
    var titlesOwned: MutableList<String> = mutableListOf("t_awakened")
    var titleEquipped: String = "t_awakened"
    var gearOwned: MutableList<String> = mutableListOf()
    var equipped: MutableMap<String, String> = mutableMapOf()
    var presetId: String = "p_standard"
    var daily: MutableList<DailyQuest> = defaultDaily()
    var dailyDoneDate: String = ""
    var dailyCompleted: Boolean = false
    var custom: MutableList<CustomQuest> = mutableListOf()
    var workouts: MutableList<WorkoutEntry> = mutableListOf()
    var focusHistory: MutableList<FocusSession> = mutableListOf()
    var totalGates: Int = 0
    var totalFocusMin: Int = 0
    var totalQuestsDone: Int = 0
    var totalXp: Int = 0
    var darkLockEnabled: Boolean = false
    var appLimits: MutableMap<String, Int> = mutableMapOf()
    var haptics: Boolean = true
    var sound: Boolean = true
    var reminders: Boolean = true
    var shadows: MutableList<String> = mutableListOf()
    var pendingArise: Boolean = false
    var weekKey: String = ""
    var weekGates: Int = 0
    var weekDailies: Int = 0
    var weeklyClaimed: MutableList<String> = mutableListOf()
    var streakHistory: MutableList<String> = mutableListOf()
    var lastRoutine: MutableMap<String, String> = mutableMapOf()
    var sysLog: MutableList<String> = mutableListOf()
    var reminderEvening: Int = 18
    var reminderLate: Int = 23
    var soundLevel: Boolean = true
    var soundGate: Boolean = true
    var soundChime: Boolean = true
    var achievements: MutableList<String> = mutableListOf()
}

class Game(ctx: Context) {
    private val appCtx: Context = ctx.applicationContext
    private val prefs = appCtx.getSharedPreferences("system_state", Context.MODE_PRIVATE)
    var st: GameState = GameState()
    var rev by mutableStateOf(0)
    val notices = mutableStateListOf<SysNotice>()
    var arise by mutableStateOf<AriseEvent?>(null)
    private var seq = 1L

    init {
        st = loadState()
        if (st.onboarded && st.dailyDoneDate.isNotEmpty()) processDaily()
    }

    fun bump() {
        checkAchievements()
        rev += 1
        save()
    }

    fun pushNotice(title: String, lines: List<String>, kind: String) {
        notices.add(SysNotice(seq++, title, lines, kind))
        if (notices.size > 6) {
            try { notices.removeAt(0) } catch (_: Throwable) {}
        }
        try {
            st.sysLog.add(0, "${shortDate(System.currentTimeMillis()).uppercase(Locale.US)} · $title")
            while (st.sysLog.size > 40) st.sysLog.removeAt(st.sysLog.size - 1)
        } catch (_: Throwable) {
        }
    }

    // ---------- persistence ----------

    private fun parseArray(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a != null) for (i in 0 until a.length()) out.add(a.optString(i))
        return out
    }

    private fun parseState(j: JSONObject): GameState {
        val s = GameState()
        s.name = j.optString("name", "")
        s.onboarded = j.optBoolean("onboarded", false)
        s.level = j.optInt("level", 1).coerceAtLeast(1)
        s.xp = j.optInt("xp", 0).coerceAtLeast(0)
        s.statPoints = j.optInt("statPoints", 0).coerceAtLeast(0)
        s.str = j.optInt("str", 10).coerceAtLeast(1)
        s.agi = j.optInt("agi", 10).coerceAtLeast(1)
        s.vit = j.optInt("vit", 10).coerceAtLeast(1)
        s.intel = j.optInt("intel", 10).coerceAtLeast(1)
        s.sense = j.optInt("sense", 10).coerceAtLeast(1)
        s.hp = j.optInt("hp", 100)
        s.coins = j.optInt("coins", 0).coerceAtLeast(0)
        s.streak = j.optInt("streak", 0)
        s.bestStreak = j.optInt("bestStreak", 0)
        s.freezes = j.optInt("freezes", 0)
        s.potions = j.optInt("potions", 0)
        val titles = parseArray(j.optJSONArray("titlesOwned")).toMutableList()
        if (!titles.contains("t_awakened")) titles.add("t_awakened")
        s.titlesOwned = titles
        s.titleEquipped = j.optString("titleEquipped", "t_awakened")
        s.gearOwned = parseArray(j.optJSONArray("gearOwned")).toMutableList()
        val eq = j.optJSONObject("equipped")
        if (eq != null) {
            val keys = eq.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                s.equipped[k] = eq.optString(k)
            }
        }
        s.presetId = j.optString("presetId", "")
        val d = j.optJSONArray("daily")
        if (s.presetId.isNotEmpty() && d != null && d.length() > 0) {
            val list = ArrayList<DailyQuest>()
            for (i in 0 until d.length()) {
                val o = d.optJSONObject(i) ?: continue
                val qid = o.optString("id", "d_" + i)
                list.add(
                    DailyQuest(
                        qid,
                        o.optString("title", "Quest"),
                        o.optDouble("target", 30.0),
                        o.optString("unit", "REPS"),
                        o.optBoolean("done", false),
                        o.optInt("xp", 20),
                        o.optString("mode", if (qid == "d_run") "RUN" else ""),
                        o.optString("variant", "")
                    )
                )
            }
            if (list.isNotEmpty()) s.daily = list
        }
        if (Catalog.presetById(s.presetId) == null) {
            s.presetId = "p_standard"
            s.daily = Catalog.presetQuests("p_standard")
        }
        s.dailyDoneDate = j.optString("dailyDoneDate", "")
        s.dailyCompleted = j.optBoolean("dailyCompleted", false)
        val c = j.optJSONArray("custom")
        if (c != null) {
            for (i in 0 until c.length()) {
                val o = c.optJSONObject(i) ?: continue
                s.custom.add(
                    CustomQuest(
                        o.optString("id", "c_" + i),
                        o.optString("title", "Quest"),
                        o.optString("difficulty", "NORMAL"),
                        o.optInt("xp", 20),
                        o.optBoolean("done", false)
                    )
                )
            }
        }
        val w = j.optJSONArray("workouts")
        if (w != null) {
            for (i in 0 until w.length()) {
                val o = w.optJSONObject(i) ?: continue
                val sets = ArrayList<WorkoutSet>()
                val sa = o.optJSONArray("sets")
                if (sa != null) {
                    for (k in 0 until sa.length()) {
                        val so = sa.optJSONObject(k) ?: continue
                        sets.add(WorkoutSet(so.optInt("count", 0), so.optDouble("weight", 0.0).toFloat(), so.optDouble("km", 0.0).toFloat(), so.optString("unit", "")))
                    }
                }
                s.workouts.add(
                    WorkoutEntry(
                        o.optString("id", "w_" + i),
                        o.optString("exercise", "Push-ups"),
                        o.optString("date", ""),
                        sets,
                        o.optInt("xp", 0),
                        o.optLong("ts", 0L)
                    )
                )
            }
        }
        val f = j.optJSONArray("focusHistory")
        if (f != null) {
            for (i in 0 until f.length()) {
                val o = f.optJSONObject(i) ?: continue
                s.focusHistory.add(
                    FocusSession(
                        o.optString("id", "f_" + i),
                        o.optString("date", ""),
                        o.optInt("minutes", 0),
                        o.optString("rank", "E"),
                        o.optString("boss", "Goblin Scout"),
                        o.optInt("xp", 0),
                        o.optInt("coins", 0),
                        o.optLong("ts", 0L)
                    )
                )
            }
        }
        s.totalGates = j.optInt("totalGates", 0)
        s.totalFocusMin = j.optInt("totalFocusMin", 0)
        s.totalQuestsDone = j.optInt("totalQuestsDone", 0)
        s.totalXp = j.optInt("totalXp", 0)
        s.darkLockEnabled = j.optBoolean("darkLockEnabled", false)
        val al = j.optJSONObject("appLimits")
        if (al != null) {
            val keys = al.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                s.appLimits[k] = al.optInt(k, 0)
            }
        }
        s.haptics = j.optBoolean("haptics", true)
        s.sound = j.optBoolean("sound", true)
        s.reminders = j.optBoolean("reminders", true)
        s.shadows = parseArray(j.optJSONArray("shadows")).toMutableList()
        s.pendingArise = j.optBoolean("pendingArise", false)
        s.weekKey = j.optString("weekKey", "")
        s.weekGates = j.optInt("weekGates", 0)
        s.weekDailies = j.optInt("weekDailies", 0)
        s.weeklyClaimed = parseArray(j.optJSONArray("weeklyClaimed")).toMutableList()
        s.streakHistory = parseArray(j.optJSONArray("streakHistory")).toMutableList()
        val lr = j.optJSONObject("lastRoutine")
        if (lr != null) {
            val keys = lr.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                s.lastRoutine[k] = lr.optString(k)
            }
        }
        s.sysLog = parseArray(j.optJSONArray("sysLog")).toMutableList()
        s.reminderEvening = j.optInt("reminderEvening", 18).coerceIn(0, 23)
        s.reminderLate = j.optInt("reminderLate", 23).coerceIn(0, 23)
        s.soundLevel = j.optBoolean("soundLevel", true)
        s.soundGate = j.optBoolean("soundGate", true)
        s.soundChime = j.optBoolean("soundChime", true)
        s.achievements = parseArray(j.optJSONArray("achievements")).toMutableList()
        return s
    }

    private fun loadState(): GameState {
        val raw = prefs.getString("state", null) ?: return defaultState()
        return try {
            parseState(JSONObject(raw))
        } catch (_: Throwable) {
            defaultState()
        }
    }

    private fun defaultState(): GameState {
        val s = GameState()
        s.weekKey = weekKeyNow()
        return s
    }

    private fun stateJson(s: GameState): JSONObject {
        val j = JSONObject()
        j.put("name", s.name)
        j.put("onboarded", s.onboarded)
        j.put("level", s.level)
        j.put("xp", s.xp)
        j.put("statPoints", s.statPoints)
        j.put("str", s.str)
        j.put("agi", s.agi)
        j.put("vit", s.vit)
        j.put("intel", s.intel)
        j.put("sense", s.sense)
        j.put("hp", s.hp)
        j.put("coins", s.coins)
        j.put("streak", s.streak)
        j.put("bestStreak", s.bestStreak)
        j.put("freezes", s.freezes)
        j.put("potions", s.potions)
        val titles = JSONArray()
        s.titlesOwned.forEach { titles.put(it) }
        j.put("titlesOwned", titles)
        j.put("titleEquipped", s.titleEquipped)
        val gearOwned = JSONArray()
        s.gearOwned.forEach { gearOwned.put(it) }
        j.put("gearOwned", gearOwned)
        val eq = JSONObject()
        s.equipped.forEach { (k, v) -> eq.put(k, v) }
        j.put("equipped", eq)
        val daily = JSONArray()
        s.daily.forEach { q ->
            daily.put(
                JSONObject()
                    .put("id", q.id).put("title", q.title).put("target", q.target)
                    .put("unit", q.unit).put("done", q.done).put("xp", q.xp)
                    .put("mode", q.mode).put("variant", q.variant)
            )
        }
        j.put("daily", daily)
        j.put("presetId", s.presetId)
        j.put("dailyDoneDate", s.dailyDoneDate)
        j.put("dailyCompleted", s.dailyCompleted)
        val custom = JSONArray()
        s.custom.forEach { q ->
            custom.put(
                JSONObject()
                    .put("id", q.id).put("title", q.title).put("difficulty", q.difficulty)
                    .put("xp", q.xp).put("done", q.done)
            )
        }
        j.put("custom", custom)
        val workouts = JSONArray()
        s.workouts.forEach { w ->
            val sets = JSONArray()
            w.sets.forEach { st ->
                sets.put(JSONObject().put("count", st.count).put("weight", st.weight.toDouble()).put("km", st.km.toDouble()).put("unit", st.unit))
            }
            workouts.put(
                JSONObject()
                    .put("id", w.id).put("exercise", w.exercise).put("date", w.date)
                    .put("sets", sets).put("xp", w.xp).put("ts", w.ts)
            )
        }
        j.put("workouts", workouts)
        val focus = JSONArray()
        s.focusHistory.forEach { f ->
            focus.put(
                JSONObject()
                    .put("id", f.id).put("date", f.date).put("minutes", f.minutes).put("rank", f.rank)
                    .put("boss", f.boss).put("xp", f.xp).put("coins", f.coins).put("ts", f.ts)
            )
        }
        j.put("focusHistory", focus)
        j.put("totalGates", s.totalGates)
        j.put("totalFocusMin", s.totalFocusMin)
        j.put("totalQuestsDone", s.totalQuestsDone)
        j.put("totalXp", s.totalXp)
        j.put("darkLockEnabled", s.darkLockEnabled)
        val al = JSONObject()
        s.appLimits.forEach { (k, v) -> al.put(k, v) }
        j.put("appLimits", al)
        j.put("haptics", s.haptics)
        j.put("sound", s.sound)
        j.put("reminders", s.reminders)
        val shadows = JSONArray()
        s.shadows.forEach { shadows.put(it) }
        j.put("shadows", shadows)
        j.put("pendingArise", s.pendingArise)
        j.put("weekKey", s.weekKey)
        j.put("weekGates", s.weekGates)
        j.put("weekDailies", s.weekDailies)
        val wc = JSONArray()
        s.weeklyClaimed.forEach { wc.put(it) }
        j.put("weeklyClaimed", wc)
        val sh = JSONArray()
        s.streakHistory.forEach { sh.put(it) }
        j.put("streakHistory", sh)
        val lr = JSONObject()
        s.lastRoutine.forEach { (k, v) -> lr.put(k, v) }
        j.put("lastRoutine", lr)
        val lg = JSONArray()
        s.sysLog.forEach { lg.put(it) }
        j.put("sysLog", lg)
        j.put("reminderEvening", s.reminderEvening)
        j.put("reminderLate", s.reminderLate)
        j.put("soundLevel", s.soundLevel)
        j.put("soundGate", s.soundGate)
        j.put("soundChime", s.soundChime)
        val ach = JSONArray()
        s.achievements.forEach { ach.put(it) }
        j.put("achievements", ach)
        return j
    }

    fun save() {
        try {
            prefs.edit().putString("state", stateJson(st).toString()).commit()
        } catch (_: Throwable) {
        }
    }

    // ---------- derived stats ----------

    private fun equippedGear(): List<GearDef> = st.equipped.values.mapNotNull { Catalog.gearById(it) }

    fun gearHp(): Int = equippedGear().sumOf { it.hp }

    fun gearStr(): Int = equippedGear().sumOf { it.str }

    fun bonusXpPct(): Int = equippedGear().sumOf { it.xpPct }

    fun bonusCoinPct(): Int = equippedGear().sumOf { it.coinPct }

    fun xpMult(): Float = 1f + bonusXpPct() / 100f + (st.sense - 10) * 0.005f

    fun coinMult(): Float = 1f + bonusCoinPct() / 100f

    fun modifier(): DailyMod = todayModifier()

    fun modXpMult(): Float = if (modifier().id == "mod_xp") 1.2f else 1f

    fun modCoinMult(): Float = if (modifier().id == "mod_coins") 1.25f else 1f

    fun modGateXpMult(): Float = if (modifier().id == "mod_gate") 1.25f else 1f

    fun modGateCoinMult(): Float = if (modifier().id == "mod_gate") 1.25f else 1f

    fun modLootBonus(): Int = if (modifier().id == "mod_loot") 10 else 0

    fun maxHp(): Int = 100 + (st.vit - 10) * 5 + gearHp() + (st.level - 1) * 2 + shadowHp()

    // ---------- onboarding and profile ----------

    fun completeOnboarding(rawName: String) {
        st.name = rawName.trim().ifEmpty { "Hunter" }
        st.onboarded = true
        st.dailyDoneDate = todayStr()
        st.hp = maxHp()
        pushNotice("[SYSTEM] Welcome, ${st.name}", listOf("You have become a Player.", "Clear the Daily Quest before midnight."), "system")
        arise = AriseEvent(1, rankForLevel(1).id, rankForLevel(1).label, st.name, "AWAKEN")
        bump()
    }

    fun rename(newName: String) {
        if (newName.isBlank()) return
        st.name = newName.trim()
        bump()
    }

    fun setHaptics(on: Boolean) {
        st.haptics = on
        bump()
    }

    fun setSound(on: Boolean) {
        st.sound = on
        bump()
    }

    fun setReminders(on: Boolean) {
        st.reminders = on
        bump()
    }

    fun setSoundLevel(on: Boolean) { st.soundLevel = on; bump() }

    fun setSoundGate(on: Boolean) { st.soundGate = on; bump() }

    fun setSoundChime(on: Boolean) { st.soundChime = on; bump() }

    fun setReminderTimes(evening: Int, late: Int) {
        st.reminderEvening = evening.coerceIn(0, 23)
        st.reminderLate = late.coerceIn(0, 23)
        bump()
    }

    fun respecStats() {
        val spent = (st.str - 10).coerceAtLeast(0) + (st.agi - 10).coerceAtLeast(0) +
            (st.vit - 10).coerceAtLeast(0) + (st.intel - 10).coerceAtLeast(0) + (st.sense - 10).coerceAtLeast(0)
        if (spent <= 0) {
            pushNotice("[SYSTEM] Nothing to reset", listOf("No stat points have been spent.", "Base stats are 10."), "quest")
            bump()
            return
        }
        st.statPoints += spent
        st.str = 10
        st.agi = 10
        st.vit = 10
        st.intel = 10
        st.sense = 10
        st.hp = st.hp.coerceAtMost(maxHp()).coerceAtLeast(1)
        pushNotice("[SYSTEM] Stats reset", listOf("+$spent stat points returned.", "Spend them again on Status."), "complete")
        bump()
    }

    // ---------- achievements ----------

    fun achProgress(id: String): Pair<Int, Int> = when (id) {
        "a_first_gate" -> st.totalGates to 1
        "a_gate10" -> st.totalGates to 10
        "a_gate25" -> st.totalGates to 25
        "a_focus100" -> st.totalFocusMin to 100
        "a_focus500" -> st.totalFocusMin to 500
        "a_streak7" -> maxOf(st.streak, st.bestStreak) to 7
        "a_streak30" -> maxOf(st.streak, st.bestStreak) to 30
        "a_lv10" -> st.level to 10
        "a_lv25" -> st.level to 25
        "a_shadow3" -> st.shadows.size to 3
        "a_shadow6" -> st.shadows.size to 6
        "a_workout10" -> st.workouts.size to 10
        "a_workout25" -> st.workouts.size to 25
        "a_coin500" -> st.coins to 500
        else -> 0 to 1
    }

    fun achUnlocked(id: String): Boolean {
        val p = achProgress(id)
        return p.first >= p.second
    }

    private fun checkAchievements() {
        try {
            for (a in Catalog.achievements) {
                if (!st.achievements.contains(a.id) && achUnlocked(a.id)) {
                    st.achievements.add(a.id)
                    pushNotice("[ACHIEVEMENT] ${a.name}", listOf("${a.desc}", "Achievement unlocked."), "loot")
                }
            }
        } catch (_: Throwable) {
        }
    }

    // ---------- xp, level, ranks ----------

    fun addXp(raw: Int): Int {
        val gain = (raw * xpMult() * modXpMult()).toInt().coerceAtLeast(1)
        st.totalXp += gain
        st.xp += gain
        val oldRank = rankForLevel(st.level).id
        var leveled = false
        while (st.xp >= xpForLevel(st.level)) {
            st.xp -= xpForLevel(st.level)
            st.level += 1
            st.statPoints += 3
            leveled = true
        }
        if (leveled) {
            st.hp = maxHp()
            val r = rankForLevel(st.level)
            val rankUp = r.id != oldRank
            if (rankUp) {
                val bonus = 50 * (RANKS.indexOfFirst { it.id == r.id } + 1).coerceAtLeast(1)
                st.coins += bonus
                pushNotice("[RANK] ${r.label}", listOf("You climbed to ${r.label}.", "Rank up reward: +$bonus coins"), "complete")
            }
            arise = AriseEvent(st.level, r.id, r.label, st.name, if (rankUp) "RANK" else "LEVEL")
            if (st.sound && st.soundLevel) SoundFx.play(appCtx, "level")
            checkTitles()
        }
        bump()
        return gain
    }

    fun spendStat(key: String): Boolean {
        if (st.statPoints <= 0) return false
        when (key) {
            "STR" -> st.str += 1
            "AGI" -> st.agi += 1
            "VIT" -> { st.vit += 1; st.hp += 5 }
            "INT" -> st.intel += 1
            "SENSE" -> st.sense += 1
            else -> return false
        }
        st.statPoints -= 1
        bump()
        return true
    }

    fun titleUnlocked(id: String): Boolean = when (id) {
        "t_awakened" -> true
        "t_e" -> st.level >= 5
        "t_d" -> st.level >= 10
        "t_c" -> st.level >= 20
        "t_b" -> st.level >= 35
        "t_a" -> st.level >= 50
        "t_s" -> st.level >= 70
        "t_monarch" -> st.level >= 100
        "t_iron" -> st.streak >= 7 || st.bestStreak >= 7
        "t_unbroken" -> st.streak >= 30 || st.bestStreak >= 30
        "t_gate" -> st.totalGates >= 10
        "t_slayer" -> st.totalGates >= 25
        else -> false
    }

    fun checkTitles() {
        for (t in Catalog.titles) {
            if (!st.titlesOwned.contains(t.id) && titleUnlocked(t.id)) {
                st.titlesOwned.add(t.id)
                pushNotice("[TITLE] ${t.name}", listOf("Title unlocked.", "Equip it from Status or Armory."), "loot")
            }
        }
    }

    fun equipTitle(id: String) {
        if (st.titlesOwned.contains(id)) {
            st.titleEquipped = id
            bump()
        }
    }

    // ---------- daily quests ----------

    fun processDaily() {
        val wk = weekKeyNow()
        if (st.weekKey != wk) {
            st.weekKey = wk
            st.weekGates = 0
            st.weekDailies = 0
            st.weeklyClaimed.clear()
            bump()
        }
        val today = todayStr()
        if (st.dailyDoneDate == today) return
        val had = st.dailyDoneDate.isNotEmpty()
        if (had && !st.dailyCompleted) applyPenalty()
        st.daily.forEach { it.done = false }
        st.custom.forEach { it.done = false }
        st.dailyCompleted = false
        st.dailyDoneDate = today
        if (had) {
            pushNotice("[QUEST] Daily Quest", listOf("A new Daily Quest has arrived.", "Clear every quest before midnight."), "quest")
        }
        bump()
    }

    private fun applyPenalty() {
        val lines = ArrayList<String>()
        lines.add("You failed the Daily Quest.")
        st.hp = (st.hp - 20).coerceAtLeast(0)
        lines.add("HP -20.")
        if (st.freezes > 0) {
            st.freezes -= 1
            lines.add("Streak Freeze used. Streak kept (${st.streak}).")
        } else if (st.streak > 0) {
            st.streak = 0
            lines.add("Streak reset to 0.")
        }
        if (st.hp <= 0) {
            val pick = listOf("STR", "AGI", "VIT", "INT", "SENSE").random()
            when (pick) {
                "STR" -> st.str = (st.str - 1).coerceAtLeast(1)
                "AGI" -> st.agi = (st.agi - 1).coerceAtLeast(1)
                "VIT" -> st.vit = (st.vit - 1).coerceAtLeast(1)
                "INT" -> st.intel = (st.intel - 1).coerceAtLeast(1)
                "SENSE" -> st.sense = (st.sense - 1).coerceAtLeast(1)
            }
            st.hp = (maxHp() / 2).coerceAtLeast(1)
            lines.add("Penalty: $pick -1.")
        }
        pushNotice("[PENALTY] Daily Quest Failed", lines, "penalty")
    }

    fun toggleDaily(id: String) {
        val q = st.daily.firstOrNull { it.id == id } ?: return
        if (q.done) return
        q.done = true
        st.totalQuestsDone += 1
        val gained = (q.xp * xpMult()).toInt().coerceAtLeast(1)
        pushNotice("[QUEST] ${q.title}", listOf("Completed.", "+$gained XP"), "quest")
        addXp(q.xp)
        if (!st.dailyCompleted && st.daily.all { it.done }) completeDaily()
        bump()
    }

    fun setDailyTarget(id: String, value: Double) {
        val q = st.daily.firstOrNull { it.id == id } ?: return
        if (value > 0.0) q.target = value
        bump()
    }

    fun setCardio(id: String, mode: String, variant: String, unit: String, value: Double) {
        val q = st.daily.firstOrNull { it.id == id } ?: return
        if (value <= 0.0) return
        q.mode = mode
        q.variant = if (mode == "INPLACE") variant else ""
        q.unit = if (mode == "RUN") "KM" else unit
        q.target = value
        bump()
    }

    fun applyPreset(id: String) {
        val p = Catalog.presetById(id) ?: return
        st.presetId = p.id
        st.daily = Catalog.presetQuests(p.id)
        pushNotice("[QUEST] Preset: ${p.name}", listOf(p.desc, "Quests set. Nothing else to choose."), "quest")
        bump()
    }

    fun logRoutine(routineId: String) {
        val r = Catalog.routineById(routineId) ?: return
        if (r.items.isEmpty()) return
        st.lastRoutine[routineId] = todayStr()
        for (item in r.items) {
            val set = if (item.km > 0f) {
                WorkoutSet(0, 0f, item.km, "KM")
            } else {
                WorkoutSet(item.count, 0f, 0f, item.unit)
            }
            val sets = ArrayList<WorkoutSet>()
            for (i in 0 until item.sets) sets.add(set)
            logWorkout(item.name, sets)
        }
        pushNotice("[TRAINING] ${r.name} routine logged", listOf("${r.items.size} exercises complete.", "Preset routine done."), "complete")
        bump()
    }

    private fun completeDaily() {
        st.dailyCompleted = true
        st.streak += 1
        if (st.streak > st.bestStreak) st.bestStreak = st.streak
        st.weekDailies += 1
        val day = todayStr()
        if (!st.streakHistory.contains(day)) {
            st.streakHistory.add(day)
            while (st.streakHistory.size > 60) st.streakHistory.removeAt(0)
        }
        if (st.sound && st.soundChime) SoundFx.play(appCtx, "complete")
        val bonus = (50 * xpMult() * modXpMult()).toInt()
        val coins = (30 * coinMult() * modCoinMult()).toInt()
        st.coins += coins
        pushNotice(
            "[QUEST] Daily Quest Complete",
            listOf("All daily quests cleared.", "Streak ${st.streak} · best ${st.bestStreak}", "+$bonus XP · +$coins coins"),
            "complete"
        )
        addXp(50)
        rollLoot(0)
        checkTitles()
        bump()
    }

    fun addCustomQuest(title: String, difficulty: String) {
        val t = title.trim()
        if (t.isEmpty()) return
        st.custom.add(CustomQuest("c_" + System.currentTimeMillis(), t, difficulty, Catalog.difficultyXp(difficulty), false))
        bump()
    }

    fun toggleCustom(id: String) {
        val q = st.custom.firstOrNull { it.id == id } ?: return
        if (q.done) return
        q.done = true
        st.totalQuestsDone += 1
        val gained = (q.xp * xpMult()).toInt().coerceAtLeast(1)
        pushNotice("[QUEST] ${q.title}", listOf("Custom quest cleared.", "+$gained XP"), "quest")
        addXp(q.xp)
        bump()
    }

    fun deleteCustom(id: String) {
        st.custom.removeAll { it.id == id }
        bump()
    }

    // ---------- loot, gear, shop, consumables ----------

    fun rollLoot(bonus: Int = 0) {
        val roll = Random.nextInt(100)
        val leg = 3 + bonus
        val epi = 12 + bonus
        val rar = 25 + bonus
        val rarity = when {
            roll < leg -> "LEGENDARY"
            roll < leg + epi -> "EPIC"
            roll < leg + epi + rar -> "RARE"
            else -> "COMMON"
        }
        val pool = Catalog.gear.filter { it.rarity == rarity }
        if (pool.isEmpty()) return
        val g = pool[Random.nextInt(pool.size)]
        if (st.gearOwned.contains(g.id)) {
            val c = when (rarity) {
                "LEGENDARY" -> 150
                "EPIC" -> 60
                "RARE" -> 25
                else -> 10
            }
            st.coins += c
            pushNotice("[LOOT] ${g.name}", listOf("Duplicate $rarity gear converted.", "+$c coins"), "loot")
        } else {
            st.gearOwned.add(g.id)
            pushNotice("[LOOT] ${g.name}", listOf("$rarity · ${g.slot}", g.desc, gearBonus(g), "Added to Armory."), "loot")
        }
        bump()
    }

    fun buyGear(id: String) {
        val g = Catalog.gearById(id) ?: return
        if (st.gearOwned.contains(g.id)) return
        if (st.coins < g.price) {
            pushNotice("[SHOP] Not enough coins", listOf("${g.name} costs ${g.price} coins.", "You have ${st.coins}."), "penalty")
            return
        }
        st.coins -= g.price
        st.gearOwned.add(g.id)
        pushNotice("[SHOP] Acquired ${g.name}", listOf("${g.rarity} · ${g.slot}", g.desc, gearBonus(g)), "loot")
        bump()
    }

    fun equip(id: String) {
        val g = Catalog.gearById(id) ?: return
        if (!st.gearOwned.contains(g.id)) return
        st.equipped[g.slot] = g.id
        bump()
    }

    fun unequip(slot: String) {
        st.equipped.remove(slot)
        bump()
    }

    fun buyPotion() {
        if (st.coins < 40) {
            pushNotice("[SHOP] Not enough coins", listOf("HP Potion costs 40 coins.", "You have ${st.coins}."), "penalty")
            return
        }
        st.coins -= 40
        st.potions += 1
        pushNotice("[SHOP] HP Potion", listOf("One potion added.", "Use it to heal 30 HP."), "loot")
        bump()
    }

    fun buyFreeze() {
        if (st.coins < 100) {
            pushNotice("[SHOP] Not enough coins", listOf("Streak Freeze costs 100 coins.", "You have ${st.coins}."), "penalty")
            return
        }
        st.coins -= 100
        st.freezes += 1
        pushNotice("[SHOP] Streak Freeze", listOf("One freeze added.", "It shields your streak when you miss a day."), "loot")
        bump()
    }

    fun usePotion() {
        if (st.potions <= 0 || st.hp >= maxHp()) return
        st.potions -= 1
        st.hp = (st.hp + 30).coerceAtMost(maxHp())
        pushNotice("[ITEM] HP Potion used", listOf("HP restored.", "HP ${st.hp} / ${maxHp()}"), "quest")
        bump()
    }

    // ---------- workout ----------

    fun logWorkout(exercise: String, sets: List<WorkoutSet>) {
        if (sets.isEmpty()) return
        val xp = 15 + sets.size * 5
        val now = System.currentTimeMillis()
        st.workouts.add(WorkoutEntry("w_$now", exercise, todayStr(), sets.toList(), xp, now))
        pushNotice("[TRAINING] $exercise", listOf("${sets.size} set(s) logged.", "+${(xp * xpMult()).toInt()} XP"), "quest")
        addXp(xp)
        val total = sets.sumOf { it.count }
        val dailyId = when (exercise) {
            "Push-ups" -> "d_push"
            "Sit-ups" -> "d_sit"
            "Squats" -> "d_squat"
            else -> null
        }
        if (dailyId != null) {
            val q = st.daily.firstOrNull { it.id == dailyId }
            if (q != null && !q.done && total >= q.target) toggleDaily(dailyId)
        }
        if (exercise == "Plank") {
            val q = st.daily.firstOrNull { it.id == "d_plank" }
            if (q != null && !q.done && total >= q.target) toggleDaily("d_plank")
        }
        if (exercise == "Running") {
            val q = st.daily.firstOrNull { it.id == "d_run" }
            val km = sets.sumOf { it.km.toDouble() }
            if (q != null && !q.done && q.mode != "INPLACE" && km >= q.target) toggleDaily("d_run")
        }
        if (exercise == "In-place Cardio") {
            val q = st.daily.firstOrNull { it.id == "d_run" }
            if (q != null && !q.done && q.mode == "INPLACE" && total >= q.target) toggleDaily("d_run")
        }
        bump()
    }

    fun prCount(exercise: String): Int =
        st.workouts.filter { it.exercise == exercise }.flatMap { it.sets }.maxOfOrNull { it.count } ?: 0

    fun prWeight(exercise: String): Float =
        st.workouts.filter { it.exercise == exercise }.flatMap { it.sets }.maxOfOrNull { it.weight } ?: 0f

    fun prKm(): Float =
        st.workouts.filter { it.exercise == "Running" }.flatMap { it.sets }.maxOfOrNull { it.km } ?: 0f

    // ---------- focus gate ----------

    fun finishFocus(minutes: Int) {
        val info = gateRank(minutes)
        val xpRaw = (minutes * 4 * info.mult * shadowGateXpMult() * modGateXpMult()).toInt().coerceAtLeast(4)
        val xpGained = (xpRaw * xpMult()).toInt().coerceAtLeast(1)
        val rawCoins = ((minutes * 0.8f + 1f) * (1f + info.tier * 0.2f))
        val coins = (rawCoins * coinMult() * shadowCoinMult() * modCoinMult() * modGateCoinMult()).toInt().coerceAtLeast(2)
        val now = System.currentTimeMillis()
        st.coins += coins
        st.totalGates += 1
        st.weekGates += 1
        st.totalFocusMin += minutes
        if (st.sound && st.soundGate) SoundFx.play(appCtx, "gate")
        st.focusHistory.add(FocusSession("f_$now", todayStr(), minutes, info.label, info.boss, xpGained, coins, now))
        pushNotice(
            "[GATE] ${info.label} Gate Cleared",
            listOf("Boss: ${info.boss} defeated.", "+$xpGained XP · +$coins coins", "$minutes min inside the gate."),
            "complete"
        )
        addXp(xpRaw)
        if (st.level >= 5 && st.shadows.size < Catalog.shadows.size && !st.pendingArise) {
            st.pendingArise = true
            pushNotice("[ARISE] A shadow stirs", listOf("The gate left a shadow behind.", "Tap ARISE to claim it."), "complete")
        }
        val chance = 35 + info.tier * 8 + modLootBonus()
        if (Random.nextInt(100) < chance) rollLoot(info.tier * 3)
        checkTitles()
        bump()
    }

    // ---------- dark lock ----------

    fun setDarkLock(on: Boolean) {
        st.darkLockEnabled = on
        bump()
    }

    fun setAppLimit(pkg: String, limitMin: Int) {
        if (limitMin <= 0) st.appLimits.remove(pkg) else st.appLimits[pkg] = limitMin
        bump()
    }

    // ---------- backup ----------

    fun exportBackup(): String {
        val json = stateJson(st).toString(2)
        val name = "system-backup.json"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues()
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                values.put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/System")
                val resolver = appCtx.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri == null) return "Could not create the backup file"
                resolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                "Download/System/$name"
            } else {
                val dir = File(appCtx.getExternalFilesDir(null), "System")
                dir.mkdirs()
                val f = File(dir, name)
                f.writeText(json)
                f.absolutePath
            }
        } catch (e: Exception) {
            "Export failed: ${e.message}"
        }
    }

    fun importBackup(text: String): Boolean {
        return try {
            val j = JSONObject(text)
            if (!j.has("level") || !j.has("daily")) return false
            st = parseState(j)
            bump()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun resetAll() {
        st = defaultState()
        notices.clear()
        arise = null
        bump()
    }

    // ---------- weekly quests, shadows, today reset ----------

    fun weeklyProgress(id: String): Int = if (id == "w_gates") st.weekGates else st.weekDailies

    fun claimWeekly(id: String): Boolean {
        val w = Catalog.weeklyById(id) ?: return false
        if (st.weeklyClaimed.contains(id)) return false
        if (weeklyProgress(id) < w.goal) return false
        st.weeklyClaimed.add(id)
        val coins = (w.coins * coinMult()).toInt()
        st.coins += coins
        pushNotice("[WEEKLY] ${w.title}", listOf("Weekly quest claimed.", "+${w.xp} XP · +$coins coins"), "complete")
        addXp(w.xp)
        bump()
        return true
    }

    fun ariseShadow(): Boolean {
        if (!st.pendingArise) return false
        val next = Catalog.shadows.firstOrNull { !st.shadows.contains(it.id) } ?: return false
        st.shadows.add(next.id)
        st.pendingArise = false
        pushNotice("[ARISE] ${next.name}", listOf("Your shadow answered the call.", "${next.passive} · ${st.shadows.size}/${Catalog.shadows.size} shadows."), "complete")
        bump()
        return true
    }

    fun shadowLevel(): Int = (1 + st.totalGates / 4).coerceAtMost(10)

    fun shadowEffective(sh: ShadowDef): Int = sh.value + (shadowLevel() - 1) * maxOf(1, sh.value / 5)

    private fun shadowPct(kind: String): Int =
        st.shadows.mapNotNull { Catalog.shadowById(it) }.filter { it.kind == kind }.sumOf { shadowEffective(it) }

    fun shadowCoinMult(): Float = 1f + shadowPct("coins") / 100f

    fun shadowGateXpMult(): Float = 1f + shadowPct("gatexp") / 100f

    fun shadowHp(): Int = shadowPct("hp")

    fun gateCoinPreview(minutes: Int): Int {
        val info = gateRank(minutes)
        val raw = ((minutes * 0.8f + 1f) * (1f + info.tier * 0.2f))
        return (raw * coinMult() * shadowCoinMult() * modCoinMult() * modGateCoinMult()).toInt().coerceAtLeast(2)
    }

    fun gateXpPreview(minutes: Int): Int {
        val info = gateRank(minutes)
        return (minutes * 4 * info.mult * shadowGateXpMult() * modGateXpMult() * xpMult() * modXpMult()).toInt().coerceAtLeast(4)
    }

    fun failGate(minutes: Int) {
        val info = gateRank(minutes)
        pushNotice(
            "[GATE] Gate Collapsed",
            listOf("You left the ${info.label} gate before ${info.boss} fell.", "No reward. No gate counted. Stay inside the gate."),
            "penalty"
        )
        bump()
    }

    fun resetTodayQuests() {
        val day = todayStr()
        if (st.dailyCompleted && st.dailyDoneDate == day) {
            st.dailyCompleted = false
            if (st.streak > 0) st.streak -= 1
            if (st.weekDailies > 0) st.weekDailies -= 1
            st.streakHistory.remove(day)
        }
        st.daily.forEach { it.done = false }
        st.custom.forEach { it.done = false }
        pushNotice("[QUEST] Today reset", listOf("All quests are open again.", "Clear them before midnight."), "quest")
        bump()
    }

    fun routineLast(id: String): String = st.lastRoutine[id] ?: ""
}
