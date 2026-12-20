package app.studify

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Bg = Color(0xFF000000)
private val Panel = Color(0xFF151515)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFF858585)
private val Line = Color(0xFF292929)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { StudifyApp() } }
}
private data class AppChoice(val label: String, val packageName: String)

@Composable
private fun StudifyApp() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(StudyPrefs.active(context)) }
    var running by remember { mutableStateOf(StudyPrefs.running(context)) }
    var elapsed by remember { mutableLongStateOf(StudyPrefs.elapsed(context)) }
    var today by remember { mutableLongStateOf(StudyPrefs.today(context)) }
    var blocked by remember { mutableStateOf(StudyPrefs.blocked(context)) }
    var showEndDialog by remember { mutableStateOf(false) }
    var endMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(active, running) {
        while (active) { elapsed = StudyPrefs.elapsed(context); today = StudyPrefs.today(context); delay(500) }
    }
    val choices = remember {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(launcher, 0).mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) null else AppChoice(info.loadLabel(context.packageManager).toString(), pkg)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = White, onPrimary = Bg, background = Bg, surface = Panel, onSurface = White, secondary = Muted)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(42.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("studify", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp, color = White)
                    Box(Modifier.size(8.dp).background(if (active) White else Color(0xFF555555), CircleShape))
                }
                Spacer(Modifier.height(20.dp))
                when {
                    active -> TimerScreen(elapsed, true, running, blocked.size, {}, { StudyPrefs.pause(context); running = false; elapsed = StudyPrefs.elapsed(context) }, { StudyPrefs.resume(context); running = true }, { showEndDialog = true })
                    tab == 0 -> TimerScreen(elapsed, false, false, blocked.size, { StudyPrefs.start(context); active = true; running = true; elapsed = 0L }, {}, {}, {})
                    tab == 1 -> StatsScreen(context, today)
                    tab == 2 -> AppsScreen(choices, blocked) { next -> blocked = next; StudyPrefs.saveBlocked(context, next) }
                    else -> SettingsScreen { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                }
                if (!active) {
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp, top = 12.dp).background(Panel, RoundedCornerShape(18.dp)).padding(5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("Focus", "Stats", "Apps", "Setup").forEachIndexed { index, label ->
                            Box(Modifier.weight(1f).background(if (tab == index) White else Color.Transparent, RoundedCornerShape(14.dp)).clickable { tab = index }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (tab == index) Bg else Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                } else Spacer(Modifier.weight(1f))
            }
        }
    }
    if (showEndDialog) AlertDialog(onDismissRequest = { showEndDialog = false }, title = { Text("End session?") }, text = { Text("Your blocked apps will become available.") },
        confirmButton = { TextButton(onClick = {
            val finalTime = StudyPrefs.end(context)
            val hours = TimeUnit.MILLISECONDS.toHours(finalTime)
            endMessage = if (hours >= 3) "Session complete · ${formatDuration(finalTime)}" else "Session saved · ${formatDuration(finalTime)}"
            active = false; running = false; elapsed = 0L; today = StudyPrefs.today(context); tab = 0; showEndDialog = false
        }) { Text("End session") } },
        dismissButton = { TextButton(onClick = { showEndDialog = false }) { Text("Keep studying") } })
    endMessage?.let { message -> AlertDialog(onDismissRequest = { endMessage = null }, title = { Text(message) }, text = { Text("Saved on this device.") }, confirmButton = { TextButton(onClick = { endMessage = null }) { Text("Done") } }) }
}

@Composable
private fun TimerScreen(elapsed: Long, active: Boolean, running: Boolean, blockedCount: Int, onStart: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, onEnd: () -> Unit) {
    val hours = TimeUnit.MILLISECONDS.toHours(elapsed)
    val message = when (hours) { 3L -> "Three hours. Excellent focus."; 4L -> "Four hours. Your effort is adding up."; 5L -> "Five hours. Strong commitment."; 6L -> "Six hours. A serious milestone."; else -> if (hours > 6) "$hours hours. Keep it steady." else null }
    Column(Modifier.fillMaxWidth().padding(top = 105.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (!active) "READY" else if (running) "SESSION IN PROGRESS" else "SESSION PAUSED", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(25.dp))
        Text(formatDuration(elapsed), fontSize = 54.sp, fontWeight = FontWeight.Light, letterSpacing = (-2.5).sp, color = White)
        Spacer(Modifier.height(13.dp))
        Text(if (active && !running) "PAUSED" else "STUDY TIME", color = Muted, fontSize = 11.sp, letterSpacing = 1.8.sp)
        if (message != null) { Spacer(Modifier.height(24.dp)); Text(message, fontSize = 14.sp, color = White, textAlign = TextAlign.Center) }
        Spacer(Modifier.height(54.dp))
        if (!active) Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) { Text("Start session") }
        else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = if (running) onPause else onResume, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = White)) { Text(if (running) "Pause" else "Resume") }
                Button(onClick = onEnd, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) { Text("End session") }
            }
            Spacer(Modifier.height(17.dp)); Text("$blockedCount apps restricted", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatsScreen(context: android.content.Context, today: Long) {
    val rows = remember(today) { StudyPrefs.allDays(context) }
    val week = rows.take(7).sumOf { it.total }
    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    val month = rows.filter { it.key.startsWith(monthKey) }.sumOf { it.total }
    Column(Modifier.fillMaxSize()) {
        Text("Statistics", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = White)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatTile("THIS WEEK", formatCompact(week), Modifier.weight(1f)); StatTile("THIS MONTH", formatCompact(month), Modifier.weight(1f)) }
        Spacer(Modifier.height(12.dp)); StatTile("TODAY", formatDuration(today), Modifier.fillMaxWidth())
        Spacer(Modifier.height(22.dp)); Text("Daily history", color = White, fontSize = 16.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(rows, key = { it.key }) { day ->
                Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).padding(horizontal = 13.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(day.label, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium); Text("${day.sessions.size} session${if (day.sessions.size == 1) "" else "s"}", color = Muted, fontSize = 11.sp) }
                        Text(formatCompact(day.total), color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    day.sessions.forEachIndexed { index, session -> Text("Session ${index + 1}  ·  ${formatDuration(session.duration)}  ·  ${session.startLabel}–${session.endLabel}", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)) }
                }
            }
        }
    }
}
@Composable private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(12.dp)).padding(14.dp)) { Text(label, color = Muted, fontSize = 10.sp, letterSpacing = 1.sp); Spacer(Modifier.height(7.dp)); Text(value, color = White, fontSize = 20.sp, fontWeight = FontWeight.Medium) }
}
@Composable
private fun AppsScreen(choices: List<AppChoice>, blocked: Set<String>, onChange: (Set<String>) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Blocked apps", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = White); Spacer(Modifier.height(6.dp)); Text("Restricted until the session ends.", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(15.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) { items(choices) { app ->
            Row(Modifier.fillMaxWidth().clickable { onChange(if (app.packageName in blocked) blocked - app.packageName else blocked + app.packageName) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(app.label, modifier = Modifier.weight(1f), fontSize = 15.sp, color = White)
                Switch(checked = app.packageName in blocked, onCheckedChange = { checked -> onChange(if (checked) blocked + app.packageName else blocked - app.packageName) }, colors = SwitchDefaults.colors(checkedThumbColor = Bg, checkedTrackColor = White, uncheckedThumbColor = Muted, uncheckedTrackColor = Panel))
            }; HorizontalDivider(color = Line)
        } }
    }
}
@Composable private fun SettingsScreen(onAccessibility: () -> Unit) {
    Column { Text("Setup", fontSize = 24.sp, fontWeight = FontWeight.Medium, color = White); Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().clickable(onClick = onAccessibility).padding(vertical = 16.dp)) { Text("Accessibility access", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = White); Spacer(Modifier.height(4.dp)); Text("Required to detect blocked apps", fontSize = 12.sp, color = Muted) }
        HorizontalDivider(color = Line); Spacer(Modifier.height(20.dp)); Text("Stored locally on this device.", color = Muted, fontSize = 12.sp)
    }
}
private fun formatDuration(ms: Long): String { val sec = (ms / 1000).coerceAtLeast(0); return String.format(Locale.US, "%02d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60) }
private fun formatCompact(ms: Long): String { val mins = ms / 60000; return if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m" }
