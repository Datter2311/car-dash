package vn.dat.cardash

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/** Dịch vụ trợ năng để tự chia đôi màn hình thật trên Android 10 (GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN). */
class SplitService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }

    companion object {
        @Volatile private var instance: SplitService? = null

        fun chiaDoi(): Boolean = try {
            instance?.performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) ?: false
        } catch (e: Exception) { false }

        fun daBat(ctx: Context): Boolean {
            val s = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return s.contains(ComponentName(ctx, SplitService::class.java).flattenToString())
        }

        fun moCaiDat(ctx: Context) {
            try {
                ctx.startActivity(
                    android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {}
        }
    }
}
