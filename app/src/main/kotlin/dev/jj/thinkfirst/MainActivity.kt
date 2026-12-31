package dev.jj.thinkfirst

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val WEEK = 7 * 24 * 60 * 60 * 1000L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.light(0, 0))
        setContent { ThinkFirstTheme { Home(Store.get(this)) } }
    }
}

@Composable
private fun Home(store: Store) {
    val context = LocalContext.current
    val apps by produceState<List<AppInfo>?>(null) { value = withContext(Dispatchers.IO) { loadApps(context) } }
    // Chosen apps go first, but only as of opening the screen: rows shouldn't jump while you are tapping them.
    val chosenFirst = remember(apps) { apps?.sortedByDescending { it.id in store.mindful } }

    var showNoticed by rememberSaveable { mutableStateOf(false) }
    var showApps by rememberSaveable { mutableStateOf(false) }
    var editingUsual by rememberSaveable { mutableStateOf(false) }
    var editingApp by rememberSaveable { mutableStateOf<String?>(null) }

    // The phone's own settings background, with white groups on it
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer).safeDrawingPadding()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item {
                Text("Think First", fontSize = 32.sp, color = Look.Black, modifier = Modifier.padding(start = 16.dp, top = 28.dp, bottom = 20.dp))
            }
            if (!WatchService.running) item { SetUp() }
            item {
                Group {
                    ToggleRow("Pauses on", store.on, store::turnOn)
                    Line()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (store.breaths == 1) "1 breath" else "${store.breaths} breaths", fontSize = 16.sp, color = Look.Black)
                            Text("${store.breaths * 10} seconds", fontSize = 14.sp, color = Look.Quiet)
                        }
                        Pill("−", { store.changeBreaths(store.breaths - 1) }, label = "Fewer breaths")
                        Spacer(Modifier.width(8.dp))
                        Pill("+", { store.changeBreaths(store.breaths + 1) }, label = "More breaths")
                    }
                    Line()
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { editingUsual = true }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Usual minutes", fontSize = 16.sp, color = Look.Black)
                            Text(Minutes.words(store.minutes), fontSize = 14.sp, color = Look.Quiet)
                        }
                        Text("Change", fontSize = 14.sp, color = Look.Black)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            item {
                Group(Modifier.animateContentSize()) {
                    DropDown("What you've noticed", "Last 7 days", showNoticed) { showNoticed = !showNoticed }
                    if (showNoticed) WhatYouNoticed(store)
                }
                Spacer(Modifier.height(16.dp))
            }
            val all = chosenFirst.orEmpty()
            val chosen = all.count { it.id in store.mindful }
            item {
                val corner = if (showApps && all.isNotEmpty()) 0.dp else CORNER
                Column(Modifier.clip(RoundedCornerShape(CORNER, CORNER, corner, corner)).background(Look.White)) {
                    val summary = when {
                        chosenFirst == null -> "Finding your apps…"
                        chosen == 0 -> "Tap to choose apps"
                        chosen == 1 -> "1 app"
                        else -> "$chosen apps"
                    }
                    DropDown("Pause before", summary, showApps) { showApps = !showApps }
                }
            }
            if (showApps) {
                itemsIndexed(all, key = { _, app -> app.id }) { i, app ->
                    // One white group, drawn a row at a time so a long list stays quick
                    val bottom = if (i == all.lastIndex) CORNER else 0.dp
                    Column(Modifier.clip(RoundedCornerShape(0.dp, 0.dp, bottom, bottom)).background(Look.White)) {
                        Line(start = if (i == 0) 16.dp else 64.dp)
                        AppRow(app, store) { editingApp = app.id }
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (editingUsual) {
        MinutesDialog("Usual minutes", store.minutes, store::changeMinutes, { editingUsual = false })
    }
    editingApp?.let { id ->
        val own = store.ownMinutes[id]
        MinutesDialog(
            "Minutes for ${appName(context, id)}", own ?: store.minutes, { store.changeOwnMinutes(id, it) }, { editingApp = null },
            usual = own == null, onUsual = { store.changeOwnMinutes(id, if (it) null else store.minutes) },
        )
    }
}

/** An app that is on has two parts, as in Android's Settings: its name opens its minutes, its switch turns it off. */
@Composable
private fun AppRow(app: AppInfo, store: Store, onMinutes: () -> Unit) {
    val icon = @Composable {
        Image(app.icon, null, Modifier.size(32.dp))
        Spacer(Modifier.width(16.dp))
    }
    if (app.id !in store.mindful) {
        ToggleRow(app.name, false, { store.setMindful(app.id, true) }, icon)
        return
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "change minutes", onClick = onMinutes)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Column(Modifier.weight(1f)) {
                Text(app.name, fontSize = 16.sp, color = Look.Black)
                val own = app.id in store.ownMinutes
                Text((if (own) "" else "Usual: ") + Minutes.words(store.minutesFor(app.id)), fontSize = 14.sp, color = Look.Quiet)
            }
        }
        Box(Modifier.width(1.dp).height(28.dp).background(Look.Hairline))
        Box(
            Modifier.toggleable(true, role = Role.Switch) { store.setMindful(app.id, it) }
                .semantics { contentDescription = "Pause before ${app.name}" }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) { PlainSwitch(true) }
    }
}

/** The top of a section that opens and closes. */
@Composable
private fun DropDown(title: String, summary: String, open: Boolean, onClick: () -> Unit) {
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "arrow")
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = if (open) "close" else "open", onClick = onClick)
            .semantics { stateDescription = if (open) "Open" else "Closed" }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = Look.Black)
            Text(summary, fontSize = 14.sp, color = Look.Quiet)
        }
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Look.Black, modifier = Modifier.rotate(turn))
    }
}

/** Picks which minutes the pause offers. Every tap is saved at once. [onUsual] is there only for a single app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinutesDialog(
    title: String,
    minutes: List<Int>,
    onChange: (List<Int>) -> Unit,
    onClose: () -> Unit,
    usual: Boolean = false,
    onUsual: ((Boolean) -> Unit)? = null,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    val full = minutes.size >= Minutes.MOST
    val number = typed.toIntOrNull()?.takeIf { it in Minutes.allowed && it !in minutes && !full }
    val add = {
        number?.let { onChange(Minutes.toggle(minutes, it)); typed = "" }
        Unit
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Look.White,
        title = { Text(title, fontSize = 20.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (onUsual != null) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(usual, role = Role.Switch, onValueChange = onUsual).padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use my usual minutes", fontSize = 16.sp, color = Look.Black, modifier = Modifier.weight(1f))
                        PlainSwitch(usual)
                    }
                    if (usual) Text(Minutes.words(minutes), fontSize = 15.sp, color = Look.Quiet)
                }
                if (!usual) {
                    Text(
                        if (full) "That's ${Minutes.MOST}, the most that fit. Tap one to remove it." else "Tap the ones you want to be offered.",
                        fontSize = 15.sp, color = Look.Quiet,
                    )
                    Spacer(Modifier.height(14.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (m in (Minutes.suggested + minutes).distinct().sorted()) {
                            val on = m in minutes
                            Pill(
                                "$m", { onChange(Minutes.toggle(minutes, m)) }, on = on,
                                label = "$m minutes, " + if (on) "offered" else "not offered",
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            typed, { typed = it.filter(Char::isDigit).take(3) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Your own, up to ${Minutes.allowed.last}") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { add() }),
                        )
                        Spacer(Modifier.width(10.dp))
                        Pill("Add", add, on = number != null)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Done", color = Look.Black, fontSize = 16.sp) } },
    )
}

@Composable
private fun SetUp() {
    val context = LocalContext.current
    Group {
        Column(Modifier.padding(16.dp)) {
            Text("One switch to turn on", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Look.Black)
            Spacer(Modifier.height(6.dp))
            Text(
                "Think First needs accessibility access to know which app has just opened. It can't read your screen or what you type, and it can't go online.",
                fontSize = 15.sp, lineHeight = 22.sp, color = Look.Quiet,
            )
            Spacer(Modifier.height(14.dp))
            Pill("Open accessibility settings", { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, Modifier.fillMaxWidth(), on = true)
            Spacer(Modifier.height(16.dp))
            Text(
                "If Android says it's a restricted setting, open App info, tap the three dots at the top, choose Allow restricted settings, then try again.",
                fontSize = 15.sp, lineHeight = 22.sp, color = Look.Quiet,
            )
            Spacer(Modifier.height(14.dp))
            Pill("Open App info", {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            }, Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun WhatYouNoticed(store: Store) {
    var asking by remember { mutableStateOf(false) }
    val noticed = remember(store.checkIns) { notice(store.checkIns, System.currentTimeMillis() - WEEK) }
    Column {
        Line()
        if (noticed.isEmpty()) {
            Text(
                "Your check-ins from the last 7 days will gather here.",
                fontSize = 15.sp, lineHeight = 22.sp, color = Look.Quiet, modifier = Modifier.padding(16.dp),
            )
        }
        noticed.forEachIndexed { i, n ->
            if (i > 0) Line()
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(n.feeling.label, fontSize = 16.sp, color = Look.Black, modifier = Modifier.weight(1f))
                Text(if (n.left == 0) times(n.times) else "${times(n.times)}, left ${times(n.left)}", fontSize = 14.sp, color = Look.Quiet)
            }
        }
        if (store.checkIns.isNotEmpty()) {
            Line()
            Text(
                "Erase check-ins", fontSize = 16.sp, color = Look.Quiet,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { asking = true }.padding(16.dp),
            )
        }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            containerColor = Look.White,
            title = { Text("Erase all check-ins?") },
            text = { Text("They are only on this phone, so they can't be brought back.", color = Look.Quiet) },
            confirmButton = { TextButton({ store.forgetCheckIns(); asking = false }) { Text("Erase", color = Look.Erase) } },
            dismissButton = { TextButton({ asking = false }) { Text("Keep", color = Look.Black) } },
        )
    }
}

private fun times(n: Int) = if (n == 1) "once" else "$n times"

private val CORNER = 20.dp

@Composable
private fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(CORNER)).background(Look.White), content = content)
}

@Composable
private fun Line(start: Dp = 16.dp) = HorizontalDivider(Modifier.padding(start = start), color = Look.Hairline)

@Composable
private fun ToggleRow(text: String, on: Boolean, onChange: (Boolean) -> Unit, leading: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Text(text, fontSize = 16.sp, color = Look.Black, modifier = Modifier.weight(1f))
        PlainSwitch(on)
    }
}

/** Only the picture of a switch: the row around it takes the taps. */
@Composable
private fun PlainSwitch(on: Boolean) = Switch(
    on, null,
    colors = SwitchDefaults.colors(
        checkedTrackColor = Look.Turquoise, checkedThumbColor = Look.White,
        uncheckedTrackColor = Look.Off, uncheckedThumbColor = Look.White, uncheckedBorderColor = Look.Off,
    ),
)
