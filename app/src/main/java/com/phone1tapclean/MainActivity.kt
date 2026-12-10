package com.phone1tapclean

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48) }
        val info = TextView(this)
        fun btn(t: String, a: () -> Unit) = Button(this).apply { text = t; setOnClickListener { a() }; col.addView(this) }
        col.addView(TextView(this).apply { text = "Phone 1 Tap Clean"; textSize = 24f }); col.addView(info)

        btn("1 TAP CLEAN (bersihkan cache semua app)") {
            val a = CleanerAccessibilityService.instance
            if (a == null) toast("Aktifkan aksesibilitas dulu")
            else a.startCleanAll(SystemInfo.userApps(this).map { it.packageName })
        }
        btn("Cek app berat / boros baterai") {
            val list = SystemInfo.heavyApps(this)
            if (list.isEmpty()) startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            else AlertDialog.Builder(this).setTitle("Paling aktif 24 jam")
                .setItems(list.map { "${it.label} - ${it.foregroundMin} mnt" }.toTypedArray()) { _, i ->
                    // Cegah: buka Info Aplikasi untuk Paksa Henti
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${list[i].pkg}")))
                }.show()
        }
        btn("Aktifkan Aksesibilitas") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btn("Aktifkan Bola Asisten") {
            if (!Settings.canDrawOverlays(this))
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else startForegroundService(Intent(this, FloatingBallService::class.java))
        }
        val p = getSharedPreferences("ball", MODE_PRIVATE)
        col.addView(TextView(this).apply { text = "Ukuran bola" })
        col.addView(SeekBar(this).apply { max = 80; progress = p.getInt("size_dp", 52) - 30
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, v: Int, u: Boolean) { p.edit().putInt("size_dp", v + 30).apply() }
                override fun onStartTrackingTouch(s: SeekBar) {}; override fun onStopTrackingTouch(s: SeekBar) {} }) })
        col.addView(TextView(this).apply { text = "Transparansi bola" })
        col.addView(SeekBar(this).apply { max = 70; progress = p.getInt("opacity", 80) - 30
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, v: Int, u: Boolean) { p.edit().putInt("opacity", v + 30).apply() }
                override fun onStartTrackingTouch(s: SeekBar) {}; override fun onStopTrackingTouch(s: SeekBar) {} }) })
        setContentView(ScrollView(this).apply { addView(col) })
        info.text = "Sisa penyimpanan: ${SystemInfo.freeStorageMb()} MB"
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
