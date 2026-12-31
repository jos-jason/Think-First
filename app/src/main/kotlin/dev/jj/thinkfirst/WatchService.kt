package dev.jj.thinkfirst

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Hears which app came to the front and starts a pause when one is due. It cannot read what is on the screen. */
class WatchService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { Store.get(this) }
    private val activities = HashMap<ComponentName, Boolean>()
    private val timeUp = Runnable { pauseIfDue() }

    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = pauseIfDue()
    }

    override fun onServiceConnected() {
        registerReceiver(unlocked, IntentFilter(Intent.ACTION_USER_PRESENT), RECEIVER_NOT_EXPORTED)
        current = this
        running = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handler.removeCallbacks(timeUp)
        if (current === this) {
            runCatching { unregisterReceiver(unlocked) }
            current = null
            running = false
        }
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val app = event.packageName?.toString() ?: return
        val screen = event.className?.toString() ?: return
        // Keyboards, volume sliders, the shade and launchers' floating bars also send this event. Only a real screen counts.
        if (!isActivity(ComponentName(app, screen))) return
        val now = SystemClock.elapsedRealtime()
        if (gate.onFront(app, now, watched())) startPause(app, ranOut = false) else scheduleTimeUp()
    }

    override fun onInterrupt() = Unit

    private fun watched() = if (store.on) store.mindful else emptySet()

    private fun isActivity(name: ComponentName) = activities.getOrPut(name) {
        try {
            packageManager.getActivityInfo(name, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun scheduleTimeUp() {
        handler.removeCallbacks(timeUp)
        val app = gate.front ?: return
        if (app !in watched()) return
        gate.timeLeft(app, SystemClock.elapsedRealtime())?.let { handler.postDelayed(timeUp, it + 50) }
    }

    /** For when time runs out with the app still open. Behind a locked or dark screen it waits for the unlock. */
    private fun pauseIfDue() {
        if (!getSystemService(PowerManager::class.java).isInteractive) return
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) return
        val app = gate.front ?: return
        if (gate.frontIsDue(SystemClock.elapsedRealtime(), watched())) startPause(app, ranOut = true) else scheduleTimeUp()
    }

    private fun startPause(app: String, ranOut: Boolean) {
        handler.removeCallbacks(timeUp)
        startActivity(
            Intent(this, PauseActivity::class.java)
                .putExtra(PauseActivity.APP, app)
                .putExtra(PauseActivity.RAN_OUT, ranOut)
                // NO_USER_ACTION: otherwise a video app takes this for leaving and shrinks to picture-in-picture
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
        )
    }

    companion object {
        val gate = Gate()
        private var current: WatchService? = null

        /** Whether Android has the service switched on and connected. */
        var running by mutableStateOf(false)
            private set
    }
}
