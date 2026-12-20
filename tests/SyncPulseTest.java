package cn.campus.pocket;
public class SyncPulseTest {
 static int checks=0;static void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 public static void main(String[] args){
  SyncPulse p=new SyncPulse();p.navigated();ok(p.acquire(1)==0,"do not inspect previous document while navigating");
  // A committed document can be checked even when onPageFinished never arrives.
  p.committed();long first=p.acquire(100);ok(first>0,"commit starts polling without page finish");ok(p.acquire(500)==0,"one evaluation at a time");
  p.navigated();ok(!p.finish(first),"discard old document callback");p.committed();long second=p.acquire(1000);ok(p.finish(second),"new document resumes independently");
  long third=p.acquire(2000);ok(third>0,"next heartbeat checks current document");long fourth=p.acquire(10000);ok(fourth>third,"lost renderer callback cannot freeze polling");ok(!p.finish(third),"late result cannot override recovered evaluation");ok(p.finish(fourth),"recovered result accepted");
  long finalTicket=p.acquire(11000);p.cancel();ok(!p.finish(finalTicket)&&p.acquire(12000)==0,"cancel invalidates all outstanding work");
  System.out.println("PASS "+checks+" navigation/poll lifecycle checks");
 }
}
