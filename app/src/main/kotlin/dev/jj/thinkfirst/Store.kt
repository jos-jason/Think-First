package dev.jj.thinkfirst

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** The feelings offered on the pause, each with one small thing that might help more than the app would. */
enum class Feeling(val label: String, val kindness: String) {
    BORED("Bored", "Boredom passes by itself. You could let it be for a minute."),
    ANXIOUS("Anxious", "Feel your feet on the floor. You could name one thing you can see."),
    TIRED("Tired", "Rest might help more than a screen. Even closing your eyes counts."),
    LONELY("Lonely", "Is there someone you'd like to message or call?"),
    RESTLESS("Restless", "A stretch, a glass of water or a few steps might be what you need."),
    SAD("Sad", "That's allowed. Be gentle with yourself for a moment."),
    HAPPY("Happy", "Lovely. Take a second to enjoy it."),
    FINE("Fine", "Good to know. You can choose from here."),
    UNSURE("Not sure", "That's fine too. Looking was the point."),
}

/** One finished pause. [minutes] is 0 when the person left. */
data class CheckIn(val time: Long, val app: String, val feeling: Feeling, val minutes: Int) {
    fun line() = "$time\t$app\t${feeling.name}\t$minutes"

    companion object {
        fun parse(line: String): CheckIn? {
            val p = line.split('\t')
            if (p.size != 4) return null
            return CheckIn(
                p[0].toLongOrNull() ?: return null,
                p[1],
                Feeling.entries.find { it.name == p[2] } ?: return null,
                p[3].toIntOrNull() ?: return null,
            )
        }
    }
}

/** How often each feeling came up, and how many of those times ended in leaving. Most common first. */
data class Noticed(val feeling: Feeling, val times: Int, val left: Int)

fun notice(checkIns: List<CheckIn>, since: Long): List<Noticed> = checkIns
    .filter { it.time >= since }
    .groupBy { it.feeling }
    .map { (feeling, all) -> Noticed(feeling, all.size, all.count { it.minutes == 0 }) }
    .sortedWith(compareByDescending<Noticed> { it.times }.thenBy { it.feeling })

/** The minutes offered on the pause: a few different whole numbers, shortest first. */
object Minutes {
    val usual = listOf(5, 10, 20)
    val suggested = listOf(1, 2, 3, 5, 10, 15, 20, 30, 45, 60)
    val allowed = 1..240
    const val MOST = 6

    fun parse(text: String?): List<Int>? =
        text?.split(',')?.mapNotNull { it.trim().toIntOrNull() }?.let(::tidy)?.takeIf { it.isNotEmpty() }

    fun tidy(all: List<Int>) = all.filter { it in allowed }.distinct().sorted().take(MOST)

    /** Adds [m], or takes it away if it is there. There is always at least one and never more than [MOST]. */
    fun toggle(all: List<Int>, m: Int): List<Int> = when {
        m in all -> if (all.size > 1) all - m else all
        all.size >= MOST -> all
        else -> tidy(all + m)
    }

    fun words(all: List<Int>) = all.joinToString(", ") + " min"
}

/** Settings and check-ins, kept in the app's private storage. The service and screens share one process, so one copy. */
class Store private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("thinkfirst", Context.MODE_PRIVATE)

    var mindful by mutableStateOf(prefs.getStringSet("mindful", emptySet())!!.toSet())
        private set
    var on by mutableStateOf(prefs.getBoolean("on", true))
        private set
    var breaths by mutableStateOf(prefs.getInt("breaths", 2))
        private set
    var checkIns by mutableStateOf(prefs.getString("checkIns", "")!!.lines().mapNotNull(CheckIn::parse))
        private set

    /** What the pause offers, unless the app has its own. */
    var minutes by mutableStateOf(Minutes.parse(prefs.getString("minutes", null)) ?: Minutes.usual)
        private set

    /** Apps with minutes of their own. */
    var ownMinutes by mutableStateOf(
        prefs.all.keys.filter { it.startsWith(OWN) }
            .mapNotNull { key -> Minutes.parse(prefs.getString(key, null))?.let { key.removePrefix(OWN) to it } }
            .toMap(),
    )
        private set

    fun minutesFor(app: String) = ownMinutes[app] ?: minutes

    fun changeMinutes(all: List<Int>) {
        minutes = all
        prefs.edit { putString("minutes", all.joinToString(",")) }
    }

    /** Null goes back to the usual minutes. */
    fun changeOwnMinutes(app: String, all: List<Int>?) {
        ownMinutes = if (all == null) ownMinutes - app else ownMinutes + (app to all)
        prefs.edit { if (all == null) remove(OWN + app) else putString(OWN + app, all.joinToString(",")) }
    }

    fun setMindful(app: String, yes: Boolean) {
        mindful = if (yes) mindful + app else mindful - app
        prefs.edit { putStringSet("mindful", mindful) }
    }

    fun turnOn(yes: Boolean) {
        on = yes
        prefs.edit { putBoolean("on", yes) }
    }

    fun changeBreaths(count: Int) {
        breaths = count.coerceIn(1, 6)
        prefs.edit { putInt("breaths", breaths) }
    }

    fun add(checkIn: CheckIn) = keep((checkIns + checkIn).takeLast(1000))

    fun forgetCheckIns() = keep(emptyList())

    private fun keep(all: List<CheckIn>) {
        checkIns = all
        prefs.edit { putString("checkIns", all.joinToString("\n") { it.line() }) }
    }

    companion object {
        private const val OWN = "minutes:"
        private var instance: Store? = null

        /** Main thread only. */
        fun get(context: Context) = instance ?: Store(context.applicationContext).also { instance = it }
    }
}
