package com.phone1tapclean

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Otomasi UI Settings: buka App Info -> Penyimpanan -> Hapus Cache, per aplikasi.
 * Teks tombol dicocokkan multi-bahasa karena beda tiap merek HP.
 */
class CleanerAccessibilityService : AccessibilityService() {

    companion object {
        var instance: CleanerAccessibilityService? = null
        private val STORAGE = listOf("storage", "penyimpanan", "memori", "storage & cache")
        private val CLEAR_CACHE = listOf("clear cache", "hapus cache", "kosongkan cache", "bersihkan cache", "hapus data cache")
        private val LOCK = listOf("lock", "kunci", "lock this app", "kunci aplikasi")
    }

    private val handler = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<String>()
    private var step = 0
    private var mode = Mode.IDLE
    private enum class Mode { IDLE, CLEAN, LOCK }

    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onInterrupt() {}

    // ===== 1 TAP CLEAN =====
    fun startCleanAll(packages: List<String>) {
        queue.clear(); queue.addAll(packages); mode = Mode.CLEAN; next()
    }

    private fun next() {
        val pkg = queue.removeFirstOrNull() ?: run { mode = Mode.IDLE; performGlobalAction(GLOBAL_ACTION_HOME); return }
        step = 0
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ===== KUNCI APP DI RECENT =====
    // Buka recent, tahan kartu, klik menu "Kunci". Teks menu beda per merek (MIUI/ColorOS/OneUI/dll).
    fun lockCurrentRecentCard() {
        mode = Mode.LOCK; step = 0
        performGlobalAction(GLOBAL_ACTION_RECENTS)
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        when (mode) {
            Mode.CLEAN -> handler.postDelayed({ cleanStep(root) }, 400)
            Mode.LOCK -> handler.postDelayed({ lockStep(root) }, 400)
            else -> {}
        }
    }

    private fun cleanStep(root: AccessibilityNodeInfo) {
        when (step) {
            0 -> if (clickByText(root, STORAGE)) step = 1
            1 -> if (clickByText(root, CLEAR_CACHE)) {
                step = 2
                handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK); next() }, 600)
            }
        }
    }

    private fun lockStep(root: AccessibilityNodeInfo) {
        if (clickByText(root, LOCK)) { mode = Mode.IDLE }
    }

    private fun clickByText(root: AccessibilityNodeInfo, keys: List<String>): Boolean {
        for (k in keys) {
            for (n in root.findAccessibilityNodeInfosByText(k)) {
                var t: AccessibilityNodeInfo? = n
                while (t != null && !t.isClickable) t = t.parent
                if (t != null && t.isEnabled && t.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
        }
        return false
    }

    // Aksi untuk bola melayang
    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun recents() = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun notifications() = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    fun lockScreen() = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    fun screenshot() = performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
}
