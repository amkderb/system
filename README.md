# System

A Solo Leveling style life app for one phone, built offline.

- Hunter profile: name, level, XP, HP, rank (E -> D -> C -> B -> A -> S -> National Level -> Shadow Monarch), STR / AGI / VIT / INT / SENSE, titles, shadow companion
- Daily Quest with midnight reset, one-tap preset plans (Light, Standard, Hard, Runner, Stairs), streak, streak freeze and midnight penalty; editing and custom quests are optional extras
- Cardio never assumes a road or treadmill: the default Standard plan uses in-place cardio (High Knees 20 min), with Jumping Jacks, Shadow Boxing, Skipping, Stairs, Burpees or Mountain Climbers available; a Runner preset uses km for days you have a route
- Workout log with preset routines (Home Beginner, Home Standard, Home Hard, Cardio In-Place, Runner) that log in one tap, plus manual sets, per-exercise history, personal records, progress chart and a timer
- Focus Gate: pick a duration, the gate rank and boss follow its length, stay inside to deal damage and earn XP, loot and coins, leave early and nothing counts
- Dark Lock (optional): per-app daily limits with a full-screen seal when the limit is hit (uses Usage Access + overlay, nothing is tracked until you turn it on)
- Armory: gear with rarity (common / rare / epic / legendary), shop, titles, potions, coins
- ARISE level-up / rank-up moment with haptics and the shadow companion
- Ask Pally share button, JSON backup export and import, everything stored on the phone
- Weekly quests (5 gates, 3 Daily Quest days), ARISE shadow soldiers from cleared gates, 14-day streak calendar
- Shadow army of 6 named shadows, each with its own passive (+gate coins, +gate XP or +max HP), listed on Status with what is still locked
- Hunter Record totals and a rank ladder from E-Rank to Shadow Monarch, with the level of your next rank
- Focus Gates collapse if you leave the app before the boss falls: no reward, no gate counted, logged in the System Log
- Daily reminders (18:00 Quest nudge, 23:00 penalty warning) with a Settings toggle, workout rest timer, routine last-done dates, timer and rest chimes, reset today's quests
- Persistent System Log in Settings (last 40 events, kept in backups) and a coin reward for every rank up
- Daily modifier (COIN RUSH, XP SURGE, GATE FRENZY, LOOT LUCK) picked for the day and applied to rewards
- Gate boss phases (OPENING, ENRAGED at 66% HP, FINAL STAND at 33%) with a stronger boss aura
- Gate history calendar (last 14 days), weekly reset countdown and this week's cleared days
- Shadow levels: the whole shadow army levels up every 4 gates cleared, up to Lv 10, boosting every shadow passive
- Achievements list with progress (14 achievements, unlocks logged as notices)
- Two extra preset routines (Quick 10, Shadow Circuit) and a Power daily preset
- Reminder times you can change in Settings (quest nudge 16-20, penalty warning 21-23), sound toggles per event (level up, gate, chimes), stat points reset in Settings, share progress card on Status, Start Gate launcher shortcut
- No ads, no accounts, no Play Services

Version 1.4 / versionCode 5. Package com.ace.system. Kotlin + Jetpack Compose, minSdk 26, target 35.
Built by GitHub Actions (.github/workflows/build.yml -> release tag latest, gauntlet.yml -> emulator check).
