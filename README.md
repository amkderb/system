# System

A Solo Leveling style life app for one phone, built offline.

- Hunter profile: name, level, XP, HP, rank (E -> D -> C -> B -> A -> S -> National Level -> Shadow Monarch), STR / AGI / VIT / INT / SENSE, titles, shadow companion
- Daily Quest with midnight reset, editable targets, custom quests, streak, streak freeze and midnight penalty
- Workout log with sets, per-exercise history, personal records, progress chart and a timer
- Focus Gate: pick a duration, the gate rank and boss follow its length, stay inside to deal damage and earn XP, loot and coins, leave early and nothing counts
- Dark Lock (optional): per-app daily limits with a full-screen seal when the limit is hit (uses Usage Access + overlay, nothing is tracked until you turn it on)
- Armory: gear with rarity (common / rare / epic / legendary), shop, titles, potions, coins
- ARISE level-up / rank-up moment with haptics and the shadow companion
- Ask Pally share button, JSON backup export and import, everything stored on the phone
- No ads, no accounts, no Play Services

Version 1.0 / versionCode 1. Package com.ace.system. Kotlin + Jetpack Compose, minSdk 26, target 35.
Built by GitHub Actions (.github/workflows/build.yml -> release tag latest, gauntlet.yml -> emulator check).
