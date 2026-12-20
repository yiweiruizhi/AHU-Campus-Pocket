package cn.campus.pocket;
/** Wall-clock anchors are persisted by SchoolSync, so process restarts do not reset the interval. */
public final class SyncPolicy {
 public static int days(int value){return value==0||value==14?value:7;}
 private static long past(long value,long now){return value>0&&value<=now?value:0;}
 public static long cached(long schedule,long grades){return schedule>0&&grades>0?Math.min(schedule,grades):Math.max(schedule,grades);}
 public static boolean due(int interval,long now,long success,long automaticAttempt,long cached){
  int days=days(interval);if(days==0||now<=0)return false;
  long anchor=Math.max(past(cached,now),Math.max(past(success,now),past(automaticAttempt,now)));
  return anchor==0||now-anchor>=days*86400000L;
 }
}
