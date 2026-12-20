package cn.campus.pocket;
import android.content.*;import java.util.*;
public class WidgetReceiverTest {
 public static void main(String[] args)throws Exception{
  final List<Throwable> errors=Collections.synchronizedList(new ArrayList<Throwable>());
  Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler(){public void uncaughtException(Thread t,Throwable e){errors.add(e);System.err.println(t.getName()+": "+e);}});
  String[] actions={"android.appwidget.action.APPWIDGET_ENABLE_AND_UPDATE","android.appwidget.action.APPWIDGET_UPDATE","android.appwidget.action.APPWIDGET_ENABLED","android.appwidget.action.APPWIDGET_UPDATE_OPTIONS","android.appwidget.action.APPWIDGET_RESTORED","cn.campus.pocket.WIDGET_UPDATE"};
  for(String action:actions){BroadcastReceiver.acquired.set(0);BroadcastReceiver.finished.set(0);new CourseWidget().onReceive(new Context(),new Intent(action));long deadline=System.nanoTime()+2000000000L;while(BroadcastReceiver.finished.get()==0&&System.nanoTime()<deadline)Thread.yield();
   if(BroadcastReceiver.acquired.get()!=1||BroadcastReceiver.finished.get()!=1)throw new AssertionError(action+": acquisitions="+BroadcastReceiver.acquired+", completions="+BroadcastReceiver.finished);
  }
  BroadcastReceiver.acquired.set(0);new CourseWidget().onReceive(new Context(),new Intent("unknown"));new CourseWidget().onReceive(new Context(),null);if(BroadcastReceiver.acquired.get()!=0)throw new AssertionError("unrelated broadcast acquired work");
  if(!errors.isEmpty())throw new AssertionError("receiver crashed: "+errors);
  System.out.println("PASS actual CourseWidget receiver: combined lifecycle acquires/completes exactly once; standalone update, enabled, resize, restore, timer, null and unknown actions");
 }
}
