package com.ace.system

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

object Shortcuts {
    fun ensure(ctx: Context) {
        try {
            val sm = ctx.getSystemService(Context.SHORTCUT_SERVICE) as? ShortcutManager ?: return
            val intent = Intent(ctx, MainActivity::class.java)
                .setAction("com.ace.system.START_GATE")
                .putExtra("open_tab", "gate")
            val info = ShortcutInfo.Builder(ctx, "start_gate")
                .setShortLabel("Start Gate")
                .setLongLabel("Enter a Focus Gate")
                .setIcon(Icon.createWithResource(ctx, R.drawable.ic_launcher_foreground))
                .setIntent(intent)
                .setRank(0)
                .build()
            sm.setDynamicShortcuts(listOf(info))
        } catch (_: Throwable) {
        }
    }
}
