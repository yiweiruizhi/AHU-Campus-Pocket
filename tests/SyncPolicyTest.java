package cn.campus.pocket;
public class SyncPolicyTest {
 static int checks=0;static final long DAY=86400000L,NOW=20000*DAY;
 static void ok(boolean b,String text){checks++;if(!b)throw new AssertionError(text);}
 public static void main(String[] args){
  ok(!SyncPolicy.due(7,NOW,0,0,NOW-DAY),"existing cache migrates without immediate login");
  ok(!SyncPolicy.due(7,NOW,0,0,NOW-7*DAY+1),"weekly boundary not reached");
  ok(SyncPolicy.due(7,NOW,0,0,NOW-7*DAY),"weekly boundary reached");
  ok(!SyncPolicy.due(14,NOW,0,0,NOW-13*DAY),"fortnight keeps second week offline");
  ok(SyncPolicy.due(14,NOW,0,0,NOW-14*DAY),"fortnight boundary reached");
  ok(!SyncPolicy.due(0,NOW,0,0,0),"manual only never starts automatic login");
  long persistedAttempt=NOW-DAY;
  ok(!SyncPolicy.due(7,NOW,0,persistedAttempt,NOW-30*DAY),"failed background attempt survives process restart");
  ok(!SyncPolicy.due(7,NOW,NOW-DAY,NOW-9*DAY,NOW-9*DAY),"manual success restarts weekly interval");
  ok(SyncPolicy.due(7,NOW,NOW+DAY,NOW+DAY,NOW+DAY),"clock rollback cannot suppress updates forever");
  ok(SyncPolicy.due(7,NOW,0,0,0),"no timestamp is due");
  ok(SyncPolicy.days(3)==7&&SyncPolicy.days(14)==14&&SyncPolicy.days(0)==0,"known interval values only");
  ok(SyncPolicy.cached(NOW-DAY,NOW-10*DAY)==NOW-10*DAY,"partial timetable refresh cannot disguise old grades");
  ok(SyncPolicy.cached(NOW,0)==NOW,"partial cache avoids refresh on every launch");
  System.out.println("PASS "+checks+" persisted refresh policy checks");
 }
}
