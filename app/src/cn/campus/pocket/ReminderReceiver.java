package cn.campus.pocket;
import android.content.*;
public final class ReminderReceiver extends BroadcastReceiver {
 @Override public void onReceive(final Context context,Intent intent){final PendingResult pending=goAsync();final String action=intent.getAction();new Thread(new Runnable(){public void run(){try{if(Reminders.ACTION.equals(action))Reminders.fire(context);else Reminders.schedule(context);CourseWidget.refresh(context);}finally{pending.finish();}}}).start();}
}
