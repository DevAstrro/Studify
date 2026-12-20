package app.studify

import android.content.Intent
import android.net.Uri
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
import java.util.concurrent.TimeUnit

private val Ink = Color(0xFF111111)
private val Paper = Color(0xFFF5F5F3)
private val Muted = Color(0xFF777777)
private val Line = Color(0xFFE2E2DF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudifyApp() }
    }
}

private data class AppChoice(val label: String, val packageName: String)

@Composable
private fun StudifyApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(StudyPrefs.active(context)) }
    var running by remember { mutableStateOf(StudyPrefs.running(context)) }
    var elapsed by remember { mutableLongStateOf(StudyPrefs.elapsed(context)) }
    var today by remember { mutableLongStateOf(StudyPrefs.today(context)) }
    var blocked by remember { mutableStateOf(StudyPrefs.blocked(context)) }
    var showEndDialog by remember { mutableStateOf(false) }
    var endMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(active, running) {
        while (active) {
            elapsed = StudyPrefs.elapsed(context)
            today = StudyPrefs.today(context)
            delay(1000)
        }
    }

    val choices = remember {
        val candidates = listOf(
            "Instagram" to "com.instagram.android",
            "YouTube" to "com.google.android.youtube",
            "WhatsApp" to "com.whatsapp",
            "Discord" to "com.discord",
            "Reddit" to "com.reddit.frontpage",
            "Snapchat" to "com.snapchat.android",
            "X" to "com.twitter.android",
            "Facebook" to "com.facebook.katana",
            "Telegram" to "org.telegram.messenger",
            "Chrome" to "com.android.chrome",
            "Minecraft" to "com.mojang.minecraftpe"
        )
        candidates.map { AppChoice(it.first, it.second) }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink, onPrimary = Color.White, background = Paper,
            surface = Color.White, onSurface = Ink, secondary = Muted
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("studify", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp)
                    Box(Modifier.size(9.dp).background(if (active) Ink else Color(0xFFBDBDB8), CircleShape))
                }
                Spacer(Modifier.height(24.dp))
                when (tab) {
                    0 -> TimerScreen(
                        elapsed = elapsed, active = active, running = running,
                        blockedCount = blocked.size,
                        onStart = { StudyPrefs.start(context); active = true; running = true; elapsed = 0L },
                        onPause = { StudyPrefs.pause(context); running = false; elapsed = StudyPrefs.elapsed(context) },
                        onResume = { StudyPrefs.resume(context); running = true },
                        onEnd = { showEndDialog = true }
                    )
                    1 -> StatsScreen(context, today)
                    2 -> AppsScreen(choices, blocked) { next ->
                        blocked = next
                        StudyPrefs.saveBlocked(context, next)
                    }
                    else -> SettingsScreen(
                        onAccessibility = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        onNotifications = { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp, top = 12.dp)
                        .background(Color.White, RoundedCornerShape(18.dp)).padding(5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("Focus", "Stats", "Apps", "Setup").forEachIndexed { index, label ->
                        Box(
                            Modifier.weight(1f).background(if (tab == index) Ink else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { tab = index }.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (tab == index) Color.White else Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            title = { Text("End session?") },
            text = { Text("Your blocked apps will become available.") },
            confirmButton = {
                TextButton(onClick = {
                    val finalTime = StudyPrefs.end(context)
                    val hours = TimeUnit.MILLISECONDS.toHours(finalTime)
                    endMessage = if (hours >= 3) "Session complete · ${formatDuration(finalTime)}" else "Session saved · ${formatDuration(finalTime)}"
                    active = false; running = false; elapsed = 0L
                    today = StudyPrefs.today(context)
                    showEndDialog = false
                }) { Text("End session") }
            },
            dismissButton = { TextButton(onClick = { showEndDialog = false }) { Text("Keep studying") } }
        )
    }
    endMessage?.let { message ->
        AlertDialog(onDismissRequest = { endMessage = null }, title = { Text(message) },
            text = { Text("Your study time has been saved on this device.") },
            confirmButton = { TextButton(onClick = { endMessage = null }) { Text("Done") } })
    }
}

@Composable
private fun TimerScreen(
    elapsed: Long, active: Boolean, running: Boolean, blockedCount: Int,
    onStart: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, onEnd: () -> Unit
) {
    val hours = TimeUnit.MILLISECONDS.toHours(elapsed)
    val milestone = if (hours >= 3) hours else 0
    val message = when (milestone) {
        3L -> "Three hours. Excellent focus."
        4L -> "Four hours. Your effort is adding up."
        5L -> "Five hours. Strong commitment."
        6L -> "Six hours. A serious milestone."
        else -> if (milestone > 6) "${milestone} hours. Keep it steady." else null
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(52.dp))
        Text(if (active) if (running) "SESSION IN PROGRESS" else "SESSION PAUSED" else "READY", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(18.dp))
        Text(formatDuration(elapsed), fontSize = 48.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, color = Ink)
        Spacer(Modifier.height(10.dp))
        Text(if (active) if (running) "STUDY TIME" else "PAUSED" else "TOTAL STUDY TIME", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
        if (message != null) {
            Spacer(Modifier.height(24.dp))
            Text(message, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Ink, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(44.dp))
        if (!active) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
                Text("Start session", fontSize = 14.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = if (running) onPause else onResume, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp)) {
                    Text(if (running) "Pause" else "Resume", color = Ink)
                }
                Button(onClick = onEnd, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
                    Text("End session")
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("$blockedCount apps restricted", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatsScreen(context: android.content.Context, today: Long) {
    val totals = (6 downTo 0).map { StudyPrefs.dayTotal(context, it) }
    val labels = (6 downTo 0).map { offset ->
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
        java.text.SimpleDateFormat("EE", java.util.Locale.getDefault()).format(cal.time)
    }
    val max = (totals.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Column {
        Text("This week", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(formatDuration(totals.sum()), fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            totals.forEachIndexed { index, value ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.fillMaxWidth().height((100f * value / max).coerceAtLeast(if (value > 0) 5f else 2f).dp).background(if (index == 6) Ink else Color(0xFFBDBDB8), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                    Spacer(Modifier.height(8.dp))
                    Text(labels[index], color = Muted, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(30.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(20.dp))
        Text("Today", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text(formatDuration(today), fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppsScreen(choices: List<AppChoice>, blocked: Set<String>, onChange: (Set<String>) -> Unit) {
    Column {
        Text("Blocked apps", fontSize = 24.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.7).sp)
        Spacer(Modifier.height(6.dp))
        Text("Restricted until the session ends.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(choices) { app ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        onChange(if (app.packageName in blocked) blocked - app.packageName else blocked + app.packageName)
                    }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.label, modifier = Modifier.weight(1f), fontSize = 15.sp, color = Ink)
                    Switch(checked = app.packageName in blocked, onCheckedChange = { checked ->
                        onChange(if (checked) blocked + app.packageName else blocked - app.packageName)
                    })
                }
                HorizontalDivider(color = Line)
            }
        }
    }
}

@Composable
private fun SettingsScreen(onAccessibility: () -> Unit, onNotifications: () -> Unit) {
    Column {
        Text("Setup", fontSize = 24.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.7).sp)
        Spacer(Modifier.height(20.dp))
        SetupRow("Accessibility access", "Required to detect blocked apps", onAccessibility)
        HorizontalDivider(color = Line)
        SetupRow("Notification access", "Hides notifications from blocked apps", onNotifications)
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(20.dp))
        Text("Sessions and statistics stay on this device.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SetupRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = 12.sp, color = Muted)
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
}
