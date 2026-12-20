package android.appwidget;
import android.content.*;
/** Lifecycle recursion follows AOSP AppWidgetProvider.onReceive. No rendering is simulated.
 * https://github.com/aosp-mirror/platform_frameworks_base/blob/master/core/java/android/appwidget/AppWidgetProvider.java
 */
public class AppWidgetProvider extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){String a=i.getAction();
  if("android.appwidget.action.APPWIDGET_ENABLE_AND_UPDATE".equals(a)){
   this.onReceive(c,new Intent(i).setAction("android.appwidget.action.APPWIDGET_ENABLED"));
   this.onReceive(c,new Intent(i).setAction("android.appwidget.action.APPWIDGET_UPDATE"));
  }else if("android.appwidget.action.APPWIDGET_ENABLED".equals(a))onEnabled(c);
  else if("android.appwidget.action.APPWIDGET_UPDATE".equals(a))onUpdate(c,AppWidgetManager.getInstance(c),new int[]{1});
 }
 public void onEnabled(Context c){}public void onUpdate(Context c,AppWidgetManager m,int[] ids){}
}
