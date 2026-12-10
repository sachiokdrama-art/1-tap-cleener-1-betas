package com.phone1tapclean

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.*
import android.widget.PopupMenu

/** Bola asisten / Assistive Touch. Bisa digeser, tap = menu aksi. Ukuran & transparansi dari Prefs. */
class FloatingBallService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var ball: View
    private lateinit var lp: WindowManager.LayoutParams

    override fun onBind(i: android.content.Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val ch = NotificationChannel("ball", "Bola Asisten", NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        startForeground(1, Notification.Builder(this, "ball").setContentTitle("Bola asisten aktif")
            .setSmallIcon(android.R.drawable.ic_menu_manage).build())

        val p = getSharedPreferences("ball", Context.MODE_PRIVATE)
        val size = (p.getInt("size_dp", 52) * resources.displayMetrics.density).toInt()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        ball = View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFF2979FF.toInt()) }
            alpha = p.getInt("opacity", 80) / 100f
        }
        lp = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = 400 }

        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        ball.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    if (Math.abs(e.rawX - sx) > 10 || Math.abs(e.rawY - sy) > 10) moved = true
                    lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt()
                    wm.updateViewLayout(ball, lp)
                }
                MotionEvent.ACTION_UP -> if (!moved) showMenu(v)
            }
            true
        }
        wm.addView(ball, lp)
    }

    private fun showMenu(anchor: View) {
        val a = CleanerAccessibilityService.instance
        PopupMenu(this, anchor).apply {
            menu.add(0, 1, 0, "1 Tap Clean"); menu.add(0, 2, 1, "Home"); menu.add(0, 3, 2, "Kembali")
            menu.add(0, 4, 3, "Recent Apps"); menu.add(0, 5, 4, "Kunci App di Recent")
            menu.add(0, 6, 5, "Notifikasi"); menu.add(0, 7, 6, "Screenshot"); menu.add(0, 8, 7, "Kunci Layar")
            setOnMenuItemClickListener {
                when (it.itemId) {
                    1 -> a?.startCleanAll(SystemInfo.userApps(this@FloatingBallService).map { x -> x.packageName })
                    2 -> a?.home(); 3 -> a?.back(); 4 -> a?.recents(); 5 -> a?.lockCurrentRecentCard()
                    6 -> a?.notifications(); 7 -> a?.screenshot(); 8 -> a?.lockScreen()
                }; true
            }
            show()
        }
    }

    override fun onDestroy() { wm.removeView(ball); super.onDestroy() }
}
