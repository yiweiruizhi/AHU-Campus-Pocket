package android.content;
import java.util.concurrent.atomic.AtomicInteger;
public abstract class BroadcastReceiver {
 public static final AtomicInteger acquired=new AtomicInteger(),finished=new AtomicInteger();
 private PendingResult pending=new PendingResult();
 public abstract void onReceive(Context c,Intent i);
 public PendingResult goAsync(){acquired.incrementAndGet();PendingResult p=pending;pending=null;return p;}
 public static class PendingResult {public void finish(){finished.incrementAndGet();}}
}
