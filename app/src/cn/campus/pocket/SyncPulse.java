package cn.campus.pocket;
/** Fences renderer callbacks while a native heartbeat owns polling and timeouts. */
public final class SyncPulse {
 private long serial=0,issuedAt=0;private boolean ready=false,busy=false;
 public void navigated(){serial++;ready=false;busy=false;}
 public void committed(){ready=true;}
 public long acquire(long now){
  if(!ready||busy&&now-issuedAt<8000)return 0;
  busy=true;issuedAt=now;return ++serial;
 }
 public boolean finish(long ticket){if(ticket==0||ticket!=serial||!busy)return false;busy=false;return true;}
 public void cancel(){serial++;ready=false;busy=false;}
}
