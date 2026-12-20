package cn.campus.pocket;
import android.app.*;import android.appwidget.*;import android.content.*;import android.os.*;import org.json.*;
/** Pinning is a request, never proof that the launcher added or rendered a widget. */
public final class WidgetSetup {
 static ComponentName provider(Context c){return new ComponentName(c,CourseWidget.class);}
 static boolean known(Context c,AppWidgetManager m){
  java.util.List<AppWidgetProviderInfo> list=m.getInstalledProvidersForPackage(c.getPackageName(),android.os.Process.myUserHandle());
  if(list==null)return false;
  for(AppWidgetProviderInfo p:list)if(provider(c).equals(p.provider))return true;
  return false;
 }
 static JSONObject status(Context c){JSONObject out=new JSONObject();try{
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  out.put("device",Build.MANUFACTURER+" "+Build.MODEL);out.put("android",Build.VERSION.SDK_INT);
  out.put("vivo",WidgetCompatibility.simpleHost(Build.MANUFACTURER,Build.BRAND));
  out.put("registered",known(c,m));out.put("supported",m.isRequestPinAppWidgetSupported());
  out.put("count",m.getAppWidgetIds(provider(c)).length);
  out.put("request",Reminders.prefs(c).getString("widgetPinState","idle"));out.put("pinError",Reminders.prefs(c).getString("widgetPinError",""));
  out.put("mode",Reminders.prefs(c).getString("widgetLastRenderMode","pending"));
  out.put("error",Reminders.prefs(c).getString("widgetLastError",""));
  out.put("updated",Reminders.prefs(c).getLong("widgetLastRenderedAt",0));
 }catch(Exception e){try{out.put("error",e.getClass().getSimpleName());}catch(Exception ignored){}}return out;}
 static String request(Activity a){try{
  AppWidgetManager m=AppWidgetManager.getInstance(a);
  if(!known(a,m))return remember(a,"unregistered");
  if(!m.isRequestPinAppWidgetSupported())return remember(a,"unsupported");
  PendingIntent callback=PendingIntent.getBroadcast(a,703,new Intent(a,CourseWidget.class).setAction(CourseWidget.PINNED),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  // Write before requesting: the success callback can arrive before this method returns.
  remember(a,"requested");
  if(!m.requestPinAppWidget(provider(a),null,callback))return remember(a,"unsupported");
  return "requested";
 }catch(Exception e){Reminders.prefs(a).edit().putString("widgetPinError",e.getClass().getSimpleName()).apply();return remember(a,"error");}}
 static String remember(Context c,String state){Reminders.prefs(c).edit().putString("widgetPinState",state).apply();return state;}
 static String diagnostic(Context c){JSONObject j=status(c);return "安大课间 0.4.1 / Widget\n"+j.toString();}
}
