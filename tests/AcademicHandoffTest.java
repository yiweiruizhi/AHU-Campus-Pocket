package cn.campus.pocket;

public final class AcademicHandoffTest {
 public static void main(String[] args){
  AcademicHandoff handoff=new AcademicHandoff();
  handoff.navigated(true,1000);
  handoff.observed("missing");
  require(!handoff.timedOut(18000)&&!handoff.dispatched(),"17 seconds is still waiting for the entry");
  handoff.navigated(true,30000);
  require(!handoff.timedOut(35999)&&handoff.timedOut(36000),"a same-route reload must not extend the deadline");
  handoff.reset();
  require(!handoff.timedOut(100000)&&handoff.clicks()==0&&"none".equals(handoff.result()),"a manual retry starts cleanly");
  handoff.navigated(true,100000);
  require(handoff.mayClick(10),"first document is eligible");
  handoff.clicked(10);
  handoff.notClicked(10);
  require(handoff.mayClick(10)&&handoff.clicks()==0,"if the entry becomes disabled before clicking, it can recover");
  handoff.clicked(10);
  handoff.observed("started");
  require(handoff.dispatched()&&!handoff.mayClick(10),"do not click twice on the same document");
  handoff.navigated(false,105000);
  require(!handoff.timedOut(200000)&&!handoff.mayClick(11),"leaving the academic page disarms its timer");
  handoff.navigated(true,106000);
  require(handoff.mayClick(12)&&!handoff.dispatched(),"a second academic page can start a new handoff");
  handoff.clicked(12);
  require(!handoff.mayClick(13)&&handoff.exhausted(13),"no more than two clicks for one sync");
  handoff.observed("untrusted diagnostic text");
  require("invalid-response".equals(handoff.result()),"diagnostics contain only known status values");
  System.out.println("PASS academic handoff deadline, retry limits and diagnostic values");
 }
 static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
