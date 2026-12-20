package app.studify
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
private val BG=Color.Black
private val CARD=Color(0xFF151515)
private val FG=Color(0xFFF5F5F5)
private val DIM=Color(0xFF929292)
private val DIV=Color(0xFF292929)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{StudifyApp()}}}
private data class AppChoice(val label:String,val pkg:String)
@Composable private fun StudifyApp(){
 val c=LocalContext.current
 var tab by remember{mutableIntStateOf(0)}
 var active by remember{mutableStateOf(StudyPrefs.active(c))}
 var running by remember{mutableStateOf(StudyPrefs.running(c))}
 var elapsed by remember{mutableLongStateOf(StudyPrefs.elapsed(c))}
 var blocked by remember{mutableStateOf(StudyPrefs.blocked(c))}
 var confirm by remember{mutableStateOf(false)}
 var message by remember{mutableStateOf<String?>(null)}
 LaunchedEffect(Unit){StudyPrefs.install(c)}
 LaunchedEffect(active,running){while(active){elapsed=StudyPrefs.elapsed(c);delay(500)}}
 val apps=remember{val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);c.packageManager.queryIntentActivities(i,0).mapNotNull{val p=it.activityInfo.packageName;if(p==c.packageName)null else AppChoice(it.loadLabel(c.packageManager).toString(),p)}.distinctBy{it.pkg}.sortedBy{it.label.lowercase()}}
 MaterialTheme(colorScheme=darkColorScheme(primary=FG,onPrimary=BG,background=BG,surface=CARD,onSurface=FG,secondary=DIM)){
  Surface(Modifier.fillMaxSize(),color=BG){
   Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal=22.dp)){
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("studify",fontSize=23.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1).sp);Box(Modifier.size(8.dp).background(if(active)FG else Color(0xFF555555),CircleShape))}
    if(active){
     Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){TimerScreen(elapsed,true,running,blocked.size,{},{StudyPrefs.pause(c);running=false;elapsed=StudyPrefs.elapsed(c)},{StudyPrefs.resume(c);running=true},{confirm=true})}
    }else{
     Box(Modifier.weight(1f).fillMaxWidth()){
      when(tab){
       0->TimerScreen(elapsed,false,false,blocked.size,{StudyPrefs.start(c);active=true;running=true;elapsed=0},{},{},{})
       1->StatsScreen(c)
       2->AppsScreen(apps,blocked){blocked=it;StudyPrefs.saveBlocked(c,it)}
       else->Column{Text("Setup",fontSize=24.sp,fontWeight=FontWeight.Medium);Spacer(Modifier.height(20.dp));Column(Modifier.fillMaxWidth().clickable{c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}.padding(vertical=16.dp)){Text("Accessibility access",fontSize=15.sp);Text("Required to detect blocked apps",fontSize=12.sp,color=DIM)};HorizontalDivider(color=DIV);Column(Modifier.fillMaxWidth().clickable{c.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))}.padding(vertical=16.dp)){Text("Notification access",fontSize=15.sp);Text("Suppress notifications from blocked apps",fontSize=12.sp,color=DIM)};HorizontalDivider(color=DIV);Spacer(Modifier.height(18.dp));Text("All data stays on this device.",fontSize=12.sp,color=DIM)}
      }
     }
     Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=8.dp).background(CARD,RoundedCornerShape(18.dp)).padding(5.dp)){
      listOf("Focus","Stats","Apps","Setup").forEachIndexed{i,s->val selectedColor by animateColorAsState(if(tab==i)FG else Color.Transparent,tween(220),label="nav-bg");val textColor by animateColorAsState(if(tab==i)BG else DIM,tween(220),label="nav-text");Box(Modifier.weight(1f).background(selectedColor,RoundedCornerShape(14.dp)).clickable{tab=i}.padding(vertical=13.dp),contentAlignment=Alignment.Center){Text(s,color=textColor,fontSize=12.sp,fontWeight=FontWeight.Medium)}}
     }
    }
   }
  }
 }
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("End session?")},text={Text("Your blocked apps will become available.")},confirmButton={TextButton(onClick={val d=StudyPrefs.end(c);message=if(TimeUnit.MILLISECONDS.toHours(d)>=3)"Session complete · ${fmt(d)}" else "Session saved · ${fmt(d)}";active=false;running=false;elapsed=0;tab=0;confirm=false}){Text("End session")}},dismissButton={TextButton(onClick={confirm=false}){Text("Keep studying")}})
 message?.let{AlertDialog(onDismissRequest={message=null},title={Text(it)},confirmButton={TextButton(onClick={message=null}){Text("Done")}})}
}
@Composable private fun TimerScreen(elapsed:Long,active:Boolean,running:Boolean,count:Int,start:()->Unit,pause:()->Unit,resume:()->Unit,end:()->Unit){
 val h=TimeUnit.MILLISECONDS.toHours(elapsed)
 val blink = rememberInfiniteTransition(label="pause-button-blink")
 val pauseAlpha by blink.animateFloat(initialValue=1f,targetValue=0.42f,animationSpec=infiniteRepeatable(animation=tween(durationMillis=1500),repeatMode=RepeatMode.Reverse),label="pause-alpha")
 Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Text(if(!active)"READY" else if(running)"SESSION ACTIVE" else "SESSION PAUSED",color=DIM,fontSize=11.sp,letterSpacing=2.sp)
  Spacer(Modifier.height(25.dp));Text(fmt(elapsed),fontSize=58.sp,fontWeight=FontWeight.Light,letterSpacing=(-2.5).sp,textAlign=TextAlign.Center)
  Spacer(Modifier.height(14.dp));Text(if(active&&!running)"PAUSED" else "STUDY TIME",color=DIM,fontSize=11.sp,letterSpacing=1.7.sp)
  if(h>=3){Spacer(Modifier.height(22.dp));Text("${h}h focused. Keep it steady.",fontSize=14.sp)}
  Spacer(Modifier.height(52.dp))
  if(!active)Button(onClick=start,modifier=Modifier.fillMaxWidth().height(58.dp),shape=RoundedCornerShape(17.dp),colors=ButtonDefaults.buttonColors(containerColor=FG,contentColor=BG)){Text("Start session",fontWeight=FontWeight.SemiBold)}
  else{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){OutlinedButton(onClick=if(running)pause else resume,modifier=Modifier.weight(1f).height(56.dp).alpha(if(!running)pauseAlpha else 1f),shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.outlinedButtonColors(contentColor=FG)){Text(if(running)"Pause" else "Resume")};Button(onClick=end,modifier=Modifier.weight(1f).height(56.dp),shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=FG,contentColor=BG)){Text("End session")}};Spacer(Modifier.height(18.dp));Text("$count apps restricted",color=DIM,fontSize=12.sp)}
 }
}
@Composable private fun StatsScreen(c:android.content.Context){
 val sessions=StudyPrefs.sessions(c);val install=StudyPrefs.install(c)
 val start=Calendar.getInstance().apply{timeInMillis=install;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
 val days=mutableListOf<Pair<Calendar,Long>>();val cursor=start.clone() as Calendar;val today=Calendar.getInstance();var guard=0
 while(cursor.timeInMillis<=today.timeInMillis&&guard<2000){days.add((cursor.clone() as Calendar) to StudyPrefs.dayTotal(c,cursor));cursor.add(Calendar.DAY_OF_YEAR,1);guard++}
 LazyColumn(verticalArrangement=Arrangement.spacedBy(13.dp),contentPadding=PaddingValues(bottom=18.dp)){
  item{Text("Statistics",fontSize=25.sp,fontWeight=FontWeight.Medium);Spacer(Modifier.height(16.dp));Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Metric("THIS WEEK",StudyPrefs.weekTotal(c),Modifier.weight(1f));Metric("THIS MONTH",StudyPrefs.monthTotal(c),Modifier.weight(1f))}}
  item{Text("Daily history",fontSize=17.sp,fontWeight=FontWeight.Medium);Text("Since installation",fontSize=11.sp,color=DIM)}
  items(days.asReversed()){(day,total)->val key=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(day.time);val rows=sessions.filter{SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.startedAt))==key};Column(Modifier.fillMaxWidth().background(CARD,RoundedCornerShape(13.dp)).padding(14.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(SimpleDateFormat("EEE, dd MMM yyyy",Locale.getDefault()).format(day.time),fontSize=13.sp,fontWeight=FontWeight.Medium);Text(compact(total),fontSize=13.sp)};if(rows.isEmpty())Text("No sessions",color=DIM,fontSize=11.sp,modifier=Modifier.padding(top=5.dp)) else rows.sortedBy{it.startedAt}.forEachIndexed{i,s->Text("Session ${i+1} · ${SimpleDateFormat("h:mm a",Locale.getDefault()).format(Date(s.startedAt))} · ${fmt(s.duration)}",fontSize=11.sp,color=DIM,modifier=Modifier.padding(top=5.dp))}}}
 }
}
@Composable private fun Metric(label:String,value:Long,modifier:Modifier){Column(modifier.background(CARD,RoundedCornerShape(14.dp)).padding(14.dp)){Text(label,fontSize=10.sp,color=DIM,letterSpacing=1.sp);Spacer(Modifier.height(9.dp));Text(compact(value),fontSize=21.sp,fontWeight=FontWeight.Medium)}}
@Composable
private fun AppsScreen(
    apps: List<AppChoice>,
    blocked: Set<String>,
    change: (Set<String>) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("Blocked apps", fontSize = 24.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text("Restricted until the session ends.", fontSize = 12.sp, color = DIM)
        Spacer(Modifier.height(16.dp))
        LazyColumn {
            items(apps) { app ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            change(
                                if (app.pkg in blocked) blocked - app.pkg
                                else blocked + app.pkg
                            )
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.label, Modifier.weight(1f), fontSize = 15.sp)
                    Switch(
                        checked = app.pkg in blocked,
                        onCheckedChange = { checked ->
                            change(if (checked) blocked + app.pkg else blocked - app.pkg)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BG,
                            checkedTrackColor = FG,
                            uncheckedThumbColor = DIM,
                            uncheckedTrackColor = CARD
                        )
                    )
                }
                HorizontalDivider(color = DIV)
            }
        }
    }
}
private fun fmt(ms:Long):String{val s=(ms/1000).coerceAtLeast(0);return String.format(Locale.US,"%02d:%02d:%02d",s/3600,(s%3600)/60,s%60)}
private fun compact(ms:Long):String{val h=TimeUnit.MILLISECONDS.toHours(ms);val m=TimeUnit.MILLISECONDS.toMinutes(ms)%60;return if(h>0)"${h}h ${m}m" else "${m}m"}
