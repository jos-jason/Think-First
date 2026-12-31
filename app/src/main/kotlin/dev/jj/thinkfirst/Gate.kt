package dev.jj.thinkfirst

/**
 * Decides when a pause is due. No Android in here, so it can be tested on its own.
 * Times are milliseconds on one steady clock (elapsedRealtime in the app).
 */
class Gate {
    private val stays = mutableMapOf<String, Long>()

    /** The app in front, as far as we know. */
    var front: String? = null
        private set

    /** [app] came to the front. True if it should be paused. */
    fun onFront(app: String, now: Long, mindful: Set<String>): Boolean {
        front = app
        return isDue(app, now, mindful)
    }

    /** True if the app in front is a mindful one with no time left. */
    fun frontIsDue(now: Long, mindful: Set<String>) = front?.let { isDue(it, now, mindful) } ?: false

    fun stay(app: String, minutes: Int, now: Long) {
        stays[app] = now + minutes * 60_000L
    }

    /** Milliseconds until the app's time is up, or null if it has none. */
    fun timeLeft(app: String, now: Long): Long? = stays[app]?.minus(now)?.takeIf { it > 0 }

    /** The person left, so the next opening is a fresh one. */
    fun leave(app: String) {
        stays.remove(app)
    }

    private fun isDue(app: String, now: Long, mindful: Set<String>) = app in mindful && timeLeft(app, now) == null
}
