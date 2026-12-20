package cn.campus.pocket;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.content.pm.PackageManager;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.temporal.ChronoUnit;

public final class Reminders {
 static final String ACTION="cn.campus.pocket.REMIND",CHANNEL="study_reminders";
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("campus",Context.MODE_PRIVATE);}
 static JSONObject object(Context c,String key){try{return new JSONObject(prefs(c).getString(key,"{}"));}catch(Exception e){return new JSONObject();}}
 static JSONArray events(Context c){try{return new JSONArray(prefs(c).getString("events","[]"));}catch(Exception e){return new JSONArray();}}
 static JSONObject options(Context c){return object(c,"localSettings");}
 public static void channel(Context c){NotificationChannel ch=new NotificationChannel(CHANNEL,UiText.text(c,"课程与考试提醒"),NotificationManager.IMPORTANCE_HIGH);ch.setDescription(UiText.text(c,"在你设置的时间提醒课程、考试和日程"));((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);}
 public static boolean notificationsAllowed(Context c){return(Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==PackageManager.PERMISSION_GRANTED)&&((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).areNotificationsEnabled();}
 public static boolean exact(Context c){return Build.VERSION.SDK_INT<31||((AlarmManager)c.getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms();}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,100,new Intent(c,ReminderReceiver.class).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 public static List<Planner.Event> all(Context c,long now){return ScheduleData.all(c,now,181);}
 static Set<String> delivered(Context c){return new HashSet<String>(prefs(c).getStringSet("delivered",new HashSet<String>()));}
 public static synchronized void schedule(Context c){try{channel(c);AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);am.cancel(alarm(c));if(!options(c).optBoolean("notify",false)||!notificationsAllowed(c))return;long now=System.currentTimeMillis();List<Planner.Occurrence> list=Planner.upcoming(all(c,now),now,delivered(c));if(list.isEmpty())return;long at=Math.max(now+1000,list.get(0).trigger);if(exact(c))am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm(c));else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm(c));}catch(SecurityException ignored){} }
 public static synchronized void fire(Context c){
  if(!options(c).optBoolean("notify",false)||!notificationsAllowed(c)){schedule(c);return;}
  long now=System.currentTimeMillis();Set<String> sent=delivered(c);List<Planner.Occurrence> due=Planner.upcoming(all(c,now),now,sent);
  for(Planner.Occurrence o:due){if(o.trigger>now)break;Intent open=new Intent(c,MainActivity.class).putExtra("eventKey",o.key);PendingIntent content=PendingIntent.getActivity(c,o.key.hashCode(),open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);String type=UiText.eventType(c,o.type);String text=(UiText.english(c)?"Starts at "+o.time:o.time+" 开始")+(o.place.length()>0?" · "+o.place:"");Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(c.getResources().getIdentifier("notification_icon","drawable",c.getPackageName())).setContentTitle(type+UiText.text(c,"提醒 · ")+o.title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(content).setAutoCancel(true).setCategory(Notification.CATEGORY_EVENT).setVisibility(Notification.VISIBILITY_PRIVATE).build();try{((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(o.key.hashCode(),n);sent.add(o.key);}catch(SecurityException ignored){}
  }
  // Bound retained markers; old dates cannot be scheduled again.
  String cutoff=Instant.ofEpochMilli(now).atZone(Planner.ZONE).toLocalDate().minusDays(2).toString();Iterator<String> it=sent.iterator();while(it.hasNext()){String k=it.next();int p=k.lastIndexOf('@');if(p>=0&&k.substring(p+1).compareTo(cutoff)<0)it.remove();}prefs(c).edit().putStringSet("delivered",sent).apply();schedule(c);
 }
}
