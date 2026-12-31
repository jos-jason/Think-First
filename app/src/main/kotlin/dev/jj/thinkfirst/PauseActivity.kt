package dev.jj.thinkfirst

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val BREATHE_IN = 4000
private const val BREATHE_OUT = 6000
private val Gentle = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
private const val LAYERS = 6

/** The pause: a breath, a check-in, then leave or stay a while. */
class PauseActivity : ComponentActivity() {
    private var app by mutableStateOf("")
    private var ranOut by mutableStateOf(false)
    private var visit by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.light(0, 0))
        read(intent)
        setContent {
            ThinkFirstTheme {
                BackHandler { goHome() }
                key(visit) {
                    Pause(remember(app) { appName(this, app) }, ranOut, Store.get(this).breaths, Store.get(this).minutesFor(app), ::leave, ::stay)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // An app that opens on a splash screen announces itself twice; that is still the same pause.
        if (intent.getStringExtra(APP) == app) return
        read(intent)
        visit++
    }

    /** Home, a call or a dark screen ends this pause. Coming back to the app starts a new one. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finishAndRemoveTask()
    }

    private fun read(intent: Intent) {
        app = intent.getStringExtra(APP).orEmpty()
        ranOut = intent.getBooleanExtra(RAN_OUT, false)
    }

    private fun leave(feeling: Feeling) {
        Store.get(this).add(CheckIn(System.currentTimeMillis(), app, feeling, 0))
        goHome()
    }

    private fun stay(feeling: Feeling, minutes: Int) {
        Store.get(this).add(CheckIn(System.currentTimeMillis(), app, feeling, minutes))
        WatchService.gate.stay(app, minutes, SystemClock.elapsedRealtime())
        finishAndRemoveTask()
    }

    private fun goHome() {
        WatchService.gate.leave(app)
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        const val APP = "app"
        const val RAN_OUT = "ranOut"
    }
}

@Composable
private fun Pause(name: String, ranOut: Boolean, breaths: Int, minutes: List<Int>, onLeave: (Feeling) -> Unit, onStay: (Feeling, Int) -> Unit) {
    var breathed by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Look.White).safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Crossfade(breathed, animationSpec = tween(700), label = "pause") { done ->
            if (done) CheckInStep(name, minutes, onLeave, onStay)
            else BreathStep(if (ranOut) "Your time in $name is up" else "Before $name", breaths) { breathed = true }
        }
    }
}

@Composable
private fun BreathStep(title: String, breaths: Int, onDone: () -> Unit) {
    val size = remember { Animatable(0f) }
    var word by remember { mutableStateOf("Breathe in") }
    LaunchedEffect(Unit) {
        repeat(breaths) {
            word = "Breathe in"
            size.animateTo(1f, tween(BREATHE_IN, easing = Gentle))
            word = "Breathe out"
            size.animateTo(0f, tween(BREATHE_OUT, easing = Gentle))
        }
        onDone()
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(32.dp))
        Text(title, fontSize = 18.sp, color = Look.Black, textAlign = TextAlign.Center)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BreathLayers { size.value }
        }
        Text(
            word,
            fontSize = 22.sp,
            color = Look.Black,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(96.dp))
    }
}

/** See-through turquoise circles: gathered into one when empty, opening one after another as the breath fills. */
@Composable
private fun BreathLayers(breath: () -> Float) {
    Canvas(Modifier.size(320.dp)) {
        val full = size.minDimension / 2
        for (i in LAYERS - 1 downTo 0) {
            val far = i / (LAYERS - 1f)
            // The outer layers set off a little later and fold back a little sooner
            val open = ((breath() * 1.2f - 0.2f * far)).coerceIn(0f, 1f)
            val r = full * (0.32f + 0.05f * far + open * (0.08f + 0.55f * far))
            drawCircle(Look.Turquoise.copy(alpha = 0.2f), r)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckInStep(name: String, minutes: List<Int>, onLeave: (Feeling) -> Unit, onStay: (Feeling, Int) -> Unit) {
    var feeling by rememberSaveable { mutableStateOf<Feeling?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        Text("How do you feel right now?", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = Look.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        FlowRow(
            Modifier.widthIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (f in Feeling.entries) Pill(f.label, { feeling = f }, on = feeling == f)
        }
        Spacer(Modifier.height(32.dp))
        val f = feeling ?: return@Column
        Text(
            f.kindness,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            color = Look.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(36.dp))
        Pill("Leave $name", { onLeave(f) }, Modifier.widthIn(max = 420.dp).fillMaxWidth(), on = true)
        Spacer(Modifier.height(28.dp))
        Text("Or stay for", fontSize = 16.sp, color = Look.Black)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Rows of three, except that four sit better as two and two
            for (row in minutes.chunked(if (minutes.size == 4) 2 else 3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (m in row) Pill("$m min", { onStay(f, m) }, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
