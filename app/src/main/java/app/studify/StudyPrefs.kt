package app.studify
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
data class StudySession(val startedAt:Long,val duration:Long)
object StudyPrefs {
 private const val FILE="studify_local"
 private fun p(c:Context)=c.getSharedPreferences(FILE,0)
 fun active(c:Context)=p(c).getBoolean("active",false)
 fun running(c:Context)=p(c).getBoolean("running",false)
 fun blocked(c:Context):Set<String> = p(c).getStringSet("blocked",emptySet())?.toSet()?:emptySet()
 fun start(c:Context){val n=System.currentTimeMillis();p(c).edit().putBoolean("active",true).putBoolean("running",true).putLong("started_at",n).putLong("session_started_at",n).putLong("elapsed_before",0).apply()}
 fun pause(c:Context){p(c).edit().putBoolean("running",false).putLong("elapsed_before",elapsed(c)).apply()}
 fun resume(c:Context){p(c).edit().putBoolean("running",true).putLong("started_at",System.currentTimeMillis()).apply()}
 fun elapsed(c:Context):Long {val q=p(c);return q.getLong("elapsed_before",0)+(if(q.getBoolean("running",false))(System.currentTimeMillis()-q.getLong("started_at",0)).coerceAtLeast(0) else 0)}
 fun end(c:Context):Long {val q=p(c);val d=elapsed(c);val line="${q.getLong("session_started_at",System.currentTimeMillis())}|$d";val old=q.getString("sessions","")?:"";q.edit().putString("sessions",if(old.isBlank())line else "$old\n$line").putBoolean("active",false).putBoolean("running",false).putLong("started_at",0).putLong("elapsed_before",0).apply();return d}
 fun sessions(c:Context): List<StudySession> =(p(c).getString("sessions","")?:"").lines().mapNotNull{val a=it.split("|");if(a.size!=2)null else {val x=a[0].toLongOrNull();val y=a[1].toLongOrNull();if(x==null||y==null)null else StudySession(x,y)}}.sortedByDescending{it.startedAt}
 fun dayTotal(c:Context,cal:Calendar):Long {val k=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.time);return sessions(c).filter{SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date(it.startedAt))==k}.sumOf{it.duration}}
 fun weekTotal(c:Context):Long {val cal=Calendar.getInstance();cal.set(Calendar.DAY_OF_WEEK,cal.firstDayOfWeek);cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);return sessions(c).filter{it.startedAt>=cal.timeInMillis}.sumOf{it.duration}}
 fun monthTotal(c:Context):Long {val n=Calendar.getInstance();return sessions(c).filter{val x=Calendar.getInstance().apply{timeInMillis=it.startedAt};x.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&x.get(Calendar.MONTH)==n.get(Calendar.MONTH)}.sumOf{it.duration}}
 fun install(c:Context):Long {
  val q=p(c)
  val saved=q.getLong("installed_at",0)
  if(saved!=0L)return saved
  val parser=SimpleDateFormat("yyyy-MM-dd",Locale.US)
  val legacy=q.all.filterKeys{it.startsWith("day_")}.mapNotNull{(key,value)->
   val duration=value as? Long ?: return@mapNotNull null
   val date=try{parser.parse(key.removePrefix("day_"))?.time}catch(_:Exception){null}
   if(date==null||duration<=0)null else StudySession(date,duration)
  }
  val existing=q.getString("sessions","")?:""
  val migrated=legacy.joinToString("\n"){"${it.startedAt}|${it.duration}"}
  val all=listOf(existing,migrated).filter{it.isNotBlank()}.joinToString("\n")
  val first=legacy.minOfOrNull{it.startedAt}?:System.currentTimeMillis()
  q.edit().putString("sessions",all).putLong("installed_at",first).apply()
  return first
 }
 fun saveBlocked(c:Context,s:Set<String>){p(c).edit().putStringSet("blocked",s.toSet()).apply()}
}