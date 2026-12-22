package com.ace.system

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class RankInfo(val id: String, val label: String, val minLevel: Int, val color: Color)

val RANKS: List<RankInfo> = listOf(
    RankInfo("E", "E-RANK", 1, Color(0xFF9FB0C6)),
    RankInfo("D", "D-RANK", 5, Color(0xFF34D399)),
    RankInfo("C", "C-RANK", 10, Color(0xFF38BDF8)),
    RankInfo("B", "B-RANK", 20, Color(0xFFA78BFA)),
    RankInfo("A", "A-RANK", 35, Color(0xFFF59E0B)),
    RankInfo("S", "S-RANK", 50, Color(0xFFF87171)),
    RankInfo("N", "NATIONAL LEVEL", 70, Color(0xFF22D3EE)),
    RankInfo("M", "SHADOW MONARCH", 100, Color(0xFFC084FC))
)

fun rankForLevel(level: Int): RankInfo {
    var r = RANKS.first()
    for (x in RANKS) if (level >= x.minLevel) r = x
    return r
}

fun xpForLevel(level: Int): Int = 100 + (level - 1) * 50

data class GateInfo(val label: String, val tier: Int, val mult: Float, val boss: String)

fun gateRank(minutes: Int): GateInfo {
    val pair: Pair<String, Int> = when {
        minutes < 10 -> "E-" to 0
        minutes < 15 -> "E" to 1
        minutes < 20 -> "E+" to 1
        minutes < 25 -> "D-" to 2
        minutes < 30 -> "D" to 2
        minutes < 40 -> "D+" to 2
        minutes < 50 -> "C-" to 3
        minutes < 60 -> "C" to 3
        minutes < 75 -> "C+" to 3
        minutes < 90 -> "B-" to 4
        minutes < 105 -> "B" to 4
        minutes < 120 -> "B+" to 4
        minutes < 150 -> "A-" to 5
        minutes < 180 -> "A" to 5
        minutes < 210 -> "A+" to 5
        minutes < 270 -> "S-" to 6
        minutes < 330 -> "S" to 6
        minutes < 390 -> "S+" to 6
        else -> "NATIONAL" to 7
    }
    val mult = when (pair.second) {
        0 -> 0.8f
        1 -> 0.9f
        2 -> 1.0f
        3 -> 1.2f
        4 -> 1.45f
        5 -> 1.7f
        6 -> 2.0f
        else -> 2.5f
    }
    val boss = Catalog.bosses[pair.second.coerceIn(0, Catalog.bosses.size - 1)]
    return GateInfo(pair.first, pair.second, mult, boss)
}

data class GearDef(
    val id: String,
    val name: String,
    val slot: String,
    val rarity: String,
    val str: Int = 0,
    val hp: Int = 0,
    val xpPct: Int = 0,
    val coinPct: Int = 0,
    val price: Int = 0,
    val desc: String = ""
)

data class TitleDef(val id: String, val name: String, val desc: String)

data class DailyPreset(val id: String, val name: String, val desc: String)

data class ShadowDef(val id: String, val name: String, val passive: String, val kind: String = "coins", val value: Int = 5)

data class WeeklyDef(val id: String, val title: String, val goal: Int, val coins: Int, val xp: Int)

data class RoutineItem(val name: String, val sets: Int, val count: Int, val unit: String, val km: Float = 0f)

data class RoutineDef(val id: String, val name: String, val tag: String, val items: List<RoutineItem>)

data class DailyMod(val id: String, val name: String, val desc: String)

data class AchievementDef(val id: String, val name: String, val desc: String)

object Catalog {
    const val SLOT_WEAPON = "WEAPON"
    const val SLOT_ARMOR = "ARMOR"
    const val SLOT_RING = "RING"
    val slots = listOf(SLOT_WEAPON, SLOT_ARMOR, SLOT_RING)

    val gear: List<GearDef> = listOf(
        GearDef("g_rusty", "Rusty Dagger", SLOT_WEAPON, "COMMON", str = 1, price = 25, desc = "A blade that has seen better days."),
        GearDef("g_vest", "Worn Vest", SLOT_ARMOR, "COMMON", hp = 10, price = 25, desc = "Thin leather. It still counts."),
        GearDef("g_copper", "Copper Ring", SLOT_RING, "COMMON", coinPct = 5, price = 25, desc = "A small edge on every reward."),
        GearDef("g_hunter", "Hunter's Blade", SLOT_WEAPON, "RARE", str = 3, xpPct = 5, price = 70, desc = "Forged for those who clear the gate."),
        GearDef("g_coat", "Reinforced Coat", SLOT_ARMOR, "RARE", hp = 25, price = 70, desc = "Layered plates under dark cloth."),
        GearDef("g_silver", "Silver Ring", SLOT_RING, "RARE", coinPct = 10, xpPct = 3, price = 70, desc = "Cold light, steady gain."),
        GearDef("g_fang", "Shadow Fang", SLOT_WEAPON, "EPIC", str = 6, xpPct = 10, price = 180, desc = "It hums when a gate is near."),
        GearDef("g_cloak", "Abyss Cloak", SLOT_ARMOR, "EPIC", hp = 50, xpPct = 5, price = 180, desc = "The dark parts around you."),
        GearDef("g_greed", "Ring of Greed", SLOT_RING, "EPIC", coinPct = 15, xpPct = 5, price = 180, desc = "You always find a little more."),
        GearDef("g_monarch", "Monarch's Edge", SLOT_WEAPON, "LEGENDARY", str = 12, xpPct = 20, price = 450, desc = "A blade that answers to no gate."),
        GearDef("g_armor", "Monarch's Armor", SLOT_ARMOR, "LEGENDARY", hp = 100, xpPct = 10, str = 3, price = 450, desc = "Shadow woven into plate."),
        GearDef("g_ring", "Ring of the Monarch", SLOT_RING, "LEGENDARY", coinPct = 25, xpPct = 15, price = 450, desc = "Rule over every reward.")
    )

    fun gearById(id: String): GearDef? = gear.firstOrNull { it.id == id }

    val titles: List<TitleDef> = listOf(
        TitleDef("t_awakened", "Awakened", "You accepted the System."),
        TitleDef("t_e", "E-Rank Hunter", "Reach Level 5."),
        TitleDef("t_d", "D-Rank Hunter", "Reach Level 10."),
        TitleDef("t_c", "C-Rank Hunter", "Reach Level 20."),
        TitleDef("t_b", "B-Rank Hunter", "Reach Level 35."),
        TitleDef("t_a", "A-Rank Hunter", "Reach Level 50."),
        TitleDef("t_s", "S-Rank Hunter", "Reach Level 70."),
        TitleDef("t_monarch", "Shadow Monarch", "Reach Level 100."),
        TitleDef("t_iron", "Iron Will", "Hold a 7-day streak."),
        TitleDef("t_unbroken", "Unbroken", "Hold a 30-day streak."),
        TitleDef("t_gate", "Gate Breaker", "Clear 10 gates."),
        TitleDef("t_slayer", "Shadow Slayer", "Clear 25 gates.")
    )

    fun titleById(id: String): TitleDef? = titles.firstOrNull { it.id == id }

    val bosses = listOf("Goblin Scout", "Cave Wolf", "Stone Golem", "Frost Bear", "Wyvern", "Demon Knight", "Gate Guardian", "Monarch's Herald")
    val minions = listOf("Goblin", "Wraith", "Cave Wolf", "Golem", "Shade")
    val strengthExercises = listOf("Push-ups", "Sit-ups", "Squats", "Plank", "Pull-ups", "Bench Press", "Deadlift")
    val cardioExercises = listOf("Running", "In-place Cardio")
    val exercises = strengthExercises + cardioExercises
    val cardioVariants = listOf("Jumping Jacks", "High Knees", "Shadow Boxing", "Skipping", "Stairs", "Burpees", "Mountain Climbers")

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("a_first_gate", "First Gate", "Clear your first Focus Gate."),
        AchievementDef("a_gate10", "Gate Breaker", "Clear 10 Focus Gates."),
        AchievementDef("a_gate25", "Gate Slayer", "Clear 25 Focus Gates."),
        AchievementDef("a_focus100", "Focused", "Spend 100 minutes inside gates."),
        AchievementDef("a_focus500", "Deep Focus", "Spend 500 minutes inside gates."),
        AchievementDef("a_streak7", "Iron Will", "Hold a 7-day streak."),
        AchievementDef("a_streak30", "Unbroken", "Hold a 30-day streak."),
        AchievementDef("a_lv10", "D-Rank", "Reach Level 10."),
        AchievementDef("a_lv25", "C-Rank", "Reach Level 25."),
        AchievementDef("a_shadow3", "Shadow Squad", "Arise 3 shadows."),
        AchievementDef("a_shadow6", "Full Shadow Army", "Arise all 6 shadows."),
        AchievementDef("a_workout10", "Iron Habit", "Log 10 workouts."),
        AchievementDef("a_workout25", "Gym Rat", "Log 25 workouts."),
        AchievementDef("a_coin500", "Treasury", "Hold 500 coins at once.")
    )

    val dailyMods: List<DailyMod> = listOf(
        DailyMod("mod_coins", "COIN RUSH", "+25% coins from quests and gates today."),
        DailyMod("mod_xp", "XP SURGE", "+20% XP from everything today."),
        DailyMod("mod_gate", "GATE FRENZY", "+25% gate XP and coins today."),
        DailyMod("mod_loot", "LOOT LUCK", "+10% loot chance inside gates today.")
    )

    val presets: List<DailyPreset> = listOf(
        DailyPreset("p_light", "Light", "Short day: 15 push-ups, sit-ups, squats and 10 min in-place cardio."),
        DailyPreset("p_standard", "Standard", "The Daily Quest: 30 push-ups, sit-ups, squats and 20 min in-place cardio. No road needed."),
        DailyPreset("p_hard", "Hard", "60 push-ups, sit-ups, squats, a 90 sec plank and 30 min in-place cardio."),
        DailyPreset("p_runner", "Runner", "30 push-ups, sit-ups, squats plus a 5 km run for days you have a route."),
        DailyPreset("p_stairs", "Stairs", "30 push-ups, sit-ups, squats and 15 min of stairs or skipping in place."),
        DailyPreset("p_power", "Power", "45 push-ups, sit-ups, squats, a 60 sec plank and 25 min in-place cardio.")
    )

    val routines: List<RoutineDef> = listOf(
        RoutineDef(
            "r_beginner", "Home Beginner", "EASY",
            listOf(
                RoutineItem("Push-ups", 3, 10, "REPS"),
                RoutineItem("Sit-ups", 3, 10, "REPS"),
                RoutineItem("Squats", 3, 10, "REPS"),
                RoutineItem("Plank", 3, 30, "SEC")
            )
        ),
        RoutineDef(
            "r_standard", "Home Standard", "NORMAL",
            listOf(
                RoutineItem("Push-ups", 3, 20, "REPS"),
                RoutineItem("Sit-ups", 3, 20, "REPS"),
                RoutineItem("Squats", 3, 20, "REPS"),
                RoutineItem("Plank", 3, 60, "SEC"),
                RoutineItem("In-place Cardio", 4, 5, "MIN")
            )
        ),
        RoutineDef(
            "r_hard", "Home Hard", "HARD",
            listOf(
                RoutineItem("Push-ups", 4, 30, "REPS"),
                RoutineItem("Sit-ups", 4, 30, "REPS"),
                RoutineItem("Squats", 4, 30, "REPS"),
                RoutineItem("Plank", 4, 90, "SEC"),
                RoutineItem("In-place Cardio", 6, 5, "MIN")
            )
        ),
        RoutineDef(
            "r_cardio", "Cardio In-Place", "20 MIN",
            listOf(
                RoutineItem("In-place Cardio", 4, 5, "MIN")
            )
        ),
        RoutineDef(
            "r_quick", "Quick 10", "EASY",
            listOf(
                RoutineItem("Push-ups", 2, 10, "REPS"),
                RoutineItem("Sit-ups", 2, 10, "REPS"),
                RoutineItem("Squats", 2, 10, "REPS"),
                RoutineItem("Plank", 2, 30, "SEC"),
                RoutineItem("In-place Cardio", 2, 5, "MIN")
            )
        ),
        RoutineDef(
            "r_shadow", "Shadow Circuit", "HARD",
            listOf(
                RoutineItem("Push-ups", 5, 25, "REPS"),
                RoutineItem("Sit-ups", 5, 25, "REPS"),
                RoutineItem("Squats", 5, 25, "REPS"),
                RoutineItem("Plank", 5, 60, "SEC"),
                RoutineItem("In-place Cardio", 6, 5, "MIN")
            )
        ),
        RoutineDef(
            "r_runner", "Runner", "CARDIO",
            listOf(
                RoutineItem("Push-ups", 3, 20, "REPS"),
                RoutineItem("Sit-ups", 3, 20, "REPS"),
                RoutineItem("Squats", 3, 20, "REPS"),
                RoutineItem("Running", 1, 0, "KM", 5f)
            )
        )
    )

    val shadows: List<ShadowDef> = listOf(
        ShadowDef("s_ash", "Ash Wraith", "+5% gate coins", "coins", 5),
        ShadowDef("s_iron", "Iron Shade", "+5% gate XP", "gatexp", 5),
        ShadowDef("s_gloom", "Gloom Knight", "+10 max HP", "hp", 10),
        ShadowDef("s_dusk", "Dusk Stalker", "+10% gate coins", "coins", 10),
        ShadowDef("s_bone", "Bone Warden", "+10% gate XP", "gatexp", 10),
        ShadowDef("s_night", "Night Reaper", "+25 max HP", "hp", 25)
    )

    fun shadowById(id: String): ShadowDef? = shadows.firstOrNull { it.id == id }

    val weeklies: List<WeeklyDef> = listOf(
        WeeklyDef("w_gates", "Clear 5 Gates this week", 5, 80, 60),
        WeeklyDef("w_daily", "Hold the Daily Quest 3 days this week", 3, 120, 100)
    )

    fun weeklyById(id: String): WeeklyDef? = weeklies.firstOrNull { it.id == id }

    fun presetById(id: String): DailyPreset? = presets.firstOrNull { it.id == id }

    fun routineById(id: String): RoutineDef? = routines.firstOrNull { it.id == id }

    fun presetQuests(id: String): MutableList<DailyQuest> = when (id) {
        "p_light" -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 15.0, "REPS", false, 20),
            DailyQuest("d_sit", "Sit-ups", 15.0, "REPS", false, 20),
            DailyQuest("d_squat", "Squats", 15.0, "REPS", false, 20),
            DailyQuest("d_run", "Cardio", 10.0, "MIN", false, 25, "INPLACE", "Jumping Jacks")
        )
        "p_hard" -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 60.0, "REPS", false, 20),
            DailyQuest("d_sit", "Sit-ups", 60.0, "REPS", false, 20),
            DailyQuest("d_squat", "Squats", 60.0, "REPS", false, 20),
            DailyQuest("d_plank", "Plank", 90.0, "SEC", false, 20),
            DailyQuest("d_run", "Cardio", 30.0, "MIN", false, 25, "INPLACE", "Burpees")
        )
        "p_runner" -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_sit", "Sit-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_squat", "Squats", 30.0, "REPS", false, 20),
            DailyQuest("d_run", "Cardio", 5.0, "KM", false, 25, "RUN", "")
        )
        "p_power" -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 45.0, "REPS", false, 24),
            DailyQuest("d_sit", "Sit-ups", 45.0, "REPS", false, 24),
            DailyQuest("d_squat", "Squats", 45.0, "REPS", false, 24),
            DailyQuest("d_plank", "Plank", 60.0, "SEC", false, 24),
            DailyQuest("d_run", "Cardio", 25.0, "MIN", false, 25, "INPLACE", "Mountain Climbers")
        )
        "p_stairs" -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_sit", "Sit-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_squat", "Squats", 30.0, "REPS", false, 20),
            DailyQuest("d_run", "Cardio", 15.0, "MIN", false, 25, "INPLACE", "Stairs")
        )
        else -> mutableListOf(
            DailyQuest("d_push", "Push-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_sit", "Sit-ups", 30.0, "REPS", false, 20),
            DailyQuest("d_squat", "Squats", 30.0, "REPS", false, 20),
            DailyQuest("d_run", "Cardio", 20.0, "MIN", false, 25, "INPLACE", "High Knees")
        )
    }
    val difficulties = listOf("EASY" to 10, "NORMAL" to 20, "HARD" to 35, "BOSS" to 60)

    fun difficultyXp(diff: String): Int = difficulties.firstOrNull { it.first == diff }?.second ?: 20
}

fun rarityColor(r: String): Color = when (r) {
    "LEGENDARY" -> Color(0xFFF4C95D)
    "EPIC" -> Color(0xFFA78BFA)
    "RARE" -> Color(0xFF38BDF8)
    else -> Color(0xFF9CA3AF)
}

fun gearBonus(g: GearDef): String {
    val parts = ArrayList<String>()
    if (g.str != 0) parts.add("+${g.str} STR")
    if (g.hp != 0) parts.add("+${g.hp} HP")
    if (g.xpPct != 0) parts.add("+${g.xpPct}% XP")
    if (g.coinPct != 0) parts.add("+${g.coinPct}% COINS")
    return if (parts.isEmpty()) "No bonus" else parts.joinToString(" · ")
}

fun shadowTitle(level: Int): String = when {
    level < 5 -> "DORMANT"
    level < 10 -> "SHADOW SOLDIER"
    level < 20 -> "SHADOW KNIGHT"
    level < 35 -> "SHADOW GENERAL"
    level < 50 -> "SHADOW MARSHAL"
    level < 100 -> "SHADOW COMMANDER"
    else -> "SHADOW MONARCH"
}

data class DailyQuest(
    val id: String,
    val title: String,
    var target: Double,
    var unit: String,
    var done: Boolean = false,
    val xp: Int = 20,
    var mode: String = "",
    var variant: String = ""
)

data class CustomQuest(
    val id: String,
    var title: String,
    var difficulty: String,
    var xp: Int,
    var done: Boolean = false
)

data class WorkoutSet(val count: Int, val weight: Float, val km: Float = 0f, val unit: String = "")

data class WorkoutEntry(
    val id: String,
    val exercise: String,
    val date: String,
    val sets: List<WorkoutSet>,
    val xp: Int,
    val ts: Long
)

data class FocusSession(
    val id: String,
    val date: String,
    val minutes: Int,
    val rank: String,
    val boss: String,
    val xp: Int,
    val coins: Int,
    val ts: Long
)

data class AppEntry(val label: String, val pkg: String)

data class SysNotice(val id: Long, val title: String, val lines: List<String>, val kind: String)

data class AriseEvent(val level: Int, val rank: String, val rankLabel: String, val name: String, val mode: String)

fun defaultDaily(): MutableList<DailyQuest> = Catalog.presetQuests("p_standard")

fun dailyLabel(q: DailyQuest): String {
    if (q.id == "d_run") {
        return if (q.mode == "INPLACE") "Cardio · " + q.variant.ifEmpty { "In-place" } else "Cardio · Run"
    }
    return q.title
}

fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun millisToMidnight(now: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = now
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return (cal.timeInMillis - now).coerceAtLeast(0L)
}

fun shortDate(ts: Long): String = SimpleDateFormat("MMM d", Locale.US).format(Date(ts))

fun mmss(total: Int): String = "%02d:%02d".format(total / 60, total % 60)

fun hms(ms: Long): String {
    val s = (ms / 1000L).toInt()
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

fun fmtNum(d: Double): String = if (d == Math.floor(d)) d.toInt().toString() else String.format(Locale.US, "%.1f", d)

fun fmtW(w: Float): String = if (w == 0f) "-" else if (w == Math.floor(w.toDouble()).toFloat()) w.toInt().toString() else String.format(Locale.US, "%.1f", w)

fun weekKeyNow(): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val diff = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
    cal.add(Calendar.DAY_OF_YEAR, -diff)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun dayOffsetStr(offset: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, offset)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun dayLetter(offset: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, offset)
    return SimpleDateFormat("EE", Locale.US).format(cal.time).substring(0, 1).uppercase(Locale.US)
}

fun todayModifier(): DailyMod {
    val idx = Math.floorMod(todayStr().hashCode(), Catalog.dailyMods.size)
    return Catalog.dailyMods[idx]
}

fun millisToMonday(now: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = now
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val add = if (dow == Calendar.MONDAY) 7 else (Calendar.MONDAY - dow + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, add)
    return (cal.timeInMillis - now).coerceAtLeast(0L)
}

fun fmtDaysHrs(ms: Long): String {
    val h = (ms / 3600000L).toInt()
    return "${h / 24}D ${"%02d".format(h % 24)}H"
}

fun weekDates(): List<String> {
    val base = weekKeyNow()
    val out = ArrayList<String>()
    try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val d = sdf.parse(base)
        if (d != null) {
            val cal = Calendar.getInstance()
            cal.time = d
            for (i in 0..6) {
                out.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return out
        }
    } catch (_: Throwable) {
    }
    for (i in 0..6) out.add(base)
    return out
}
