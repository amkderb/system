package com.ace.system

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.util.Calendar

object DarkLock {
    fun hasUsageAccess(ctx: Context): Boolean {
        return try {
            val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName)
            } else {
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    fun hasOverlay(ctx: Context): Boolean = try {
        Settings.canDrawOverlays(ctx)
    } catch (_: Throwable) {
        false
    }

    fun start(ctx: Context) {
        try {
            ContextCompat.startForegroundService(ctx.applicationContext, Intent(ctx.applicationContext, DarkLockService::class.java))
        } catch (_: Throwable) {
        }
    }

    fun stop(ctx: Context) {
        try {
            ctx.applicationContext.stopService(Intent(ctx.applicationContext, DarkLockService::class.java))
        } catch (_: Throwable) {
        }
    }

    fun ensure(ctx: Context) {
        try {
            val raw = ctx.applicationContext.getSharedPreferences("system_state", Context.MODE_PRIVATE).getString("state", null)
            if (raw != null) {
                val j = JSONObject(raw)
                if (j.optBoolean("darkLockEnabled", false) && hasUsageAccess(ctx) && hasOverlay(ctx)) start(ctx)
            }
        } catch (_: Throwable) {
        }
    }

    fun loadApps(ctx: Context): List<AppEntry> {
        val out = ArrayList<AppEntry>()
        try {
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            for (ri in list) {
                val p = ri.activityInfo.packageName
                if (p == ctx.packageName) continue
                if (!seen.add(p)) continue
                val label = try { ri.loadLabel(pm).toString() } catch (_: Throwable) { p }
                out.add(AppEntry(label, p))
            }
        } catch (_: Throwable) {
        }
        return out.sortedBy { it.label.lowercase() }
    }
}

class DarkLockService : Service() {
    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var overlay: View? = null
    private var overlayPkg: String? = null
    private val cooldown = HashMap<String, Long>()

    private val loop = object : Runnable {
        override fun run() {
            try { check() } catch (_: Throwable) {}
            handler.postDelayed(this, 3500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("darklock", "Dark Lock", NotificationManager.IMPORTANCE_LOW))
            val n = Notification.Builder(this, "darklock")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle("DARK LOCK")
                .setContentText("The System is watching your daily limits.")
                .setOngoing(true)
                .build()
            startForeground(77, n)
        } catch (_: Throwable) {
        }
        handler.post(loop)
    }

    override fun onDestroy() {
        handler.removeCallbacks(loop)
        removeOverlay()
        super.onDestroy()
    }

    private fun readState(): JSONObject? = try {
        val raw = getSharedPreferences("system_state", Context.MODE_PRIVATE).getString("state", null)
        if (raw == null) null else JSONObject(raw)
    } catch (_: Throwable) {
        null
    }

    private fun check() {
        val j = readState()
        if (j == null) {
            stopSelf()
            return
        }
        if (!j.optBoolean("darkLockEnabled", false)) {
            removeOverlay()
            stopSelf()
            return
        }
        val limits = j.optJSONObject("appLimits") ?: JSONObject()
        val fg = foregroundPackage()
        if (fg == null || fg == packageName) return
        val limit = limits.optInt(fg, 0)
        if (limit == 0) {
            if (overlayPkg == fg) removeOverlay()
            return
        }
        val over = limit == -1 || usageToday(fg) >= limit * 60000L
        if (!over) {
            if (overlayPkg == fg) removeOverlay()
            return
        }
        if (overlayPkg == fg) return
        val now = System.currentTimeMillis()
        if (cooldown[fg] != null && now < (cooldown[fg] ?: 0L)) return
        showOverlay(fg, limit)
    }

    private fun foregroundPackage(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 8000L, now)
            val e = UsageEvents.Event()
            var last: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                if (e.eventType == 1) last = e.packageName
            }
            last
        } catch (_: Throwable) {
            null
        }
    }

    private fun usageToday(pkg: String): Long {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
            stats?.firstOrNull { it.packageName == pkg }?.totalTimeInForeground ?: 0L
        } catch (_: Throwable) {
            0L
        }
    }

    private fun makeText(text: String, size: Float, color: String, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(Color.parseColor(color))
        t.textSize = size
        t.typeface = Typeface.MONOSPACE
        if (bold) t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        t.gravity = Gravity.CENTER
        t.setPadding(48, 12, 48, 12)
        return t
    }

    private fun showOverlay(pkg: String, limit: Int) {
        removeOverlay()
        val label = try {
            val pm = packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Throwable) {
            pkg
        }
        try {
            val root = FrameLayout(this)
            root.setBackgroundColor(Color.parseColor("#F502050B"))
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER
            col.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            col.addView(makeText("DARK LOCK", 34f, "#22D3EE", true))
            col.addView(makeText("THE SYSTEM HAS SEALED", 13f, "#8CA3BF", false))
            col.addView(makeText(label.uppercase(), 26f, "#EAF4FF", true))
            val reason = if (limit == -1) "Blocked for today. Return to your training." else "Daily limit reached ($limit min). Return to your training."
            col.addView(makeText(reason, 13f, "#8CA3BF", false))
            val btn = makeText("RETURN TO TRAINING", 14f, "#22D3EE", true)
            btn.setPadding(40, 28, 40, 28)
            val bg = GradientDrawable()
            bg.cornerRadius = 12f
            bg.setColor(Color.parseColor("#14263F"))
            bg.setStroke(3, Color.parseColor("#4FC3F7"))
            btn.background = bg
            val blp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            blp.topMargin = 72
            btn.layoutParams = blp
            btn.setOnClickListener {
                cooldown[pkg] = System.currentTimeMillis() + 120000L
                removeOverlay()
                try {
                    val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(i)
                } catch (_: Throwable) {
                }
            }
            col.addView(btn)
            root.addView(col)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            wm.addView(root, params)
            overlay = root
            overlayPkg = pkg
            cooldown[pkg] = System.currentTimeMillis() + 90000L
        } catch (_: Throwable) {
        }
    }

    private fun removeOverlay() {
        try {
            overlay?.let { wm.removeView(it) }
        } catch (_: Throwable) {
        }
        overlay = null
        overlayPkg = null
    }
}
