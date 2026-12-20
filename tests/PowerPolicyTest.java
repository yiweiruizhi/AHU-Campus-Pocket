package cn.campus.pocket;
import java.time.Instant;

public final class PowerPolicyTest {
  private static long at(String iso){return Instant.parse(iso).toEpochMilli();}
  private static void check(boolean condition,String why){if(!condition)throw new AssertionError(why);}
  public static void main(String[] args){
    long beforeJune=at("2026-05-31T15:59:59Z"),startJune=at("2026-05-31T16:00:00Z"),
      lastSept=at("2026-09-30T15:59:59Z"),startOct=at("2026-09-30T16:00:00Z"),
      nextJune=at("2027-05-31T16:00:00Z");
    check(!PowerPolicy.enabled(PowerPolicy.AC,beforeJune),"Before June in Beijing");
    check(PowerPolicy.enabled(PowerPolicy.AC,startJune),"June starts in Beijing");
    check(PowerPolicy.enabled(PowerPolicy.AC,lastSept),"September still enabled");
    check(!PowerPolicy.enabled(PowerPolicy.AC,startOct),"October starts in Beijing");
    for(int month=1;month<=12;month++){
      long stamp=at(String.format("2026-%02d-15T08:00:00Z",month));
      check(PowerPolicy.enabled(PowerPolicy.LIGHT,stamp),"Room alerts all year");
      check(PowerPolicy.enabled(PowerPolicy.AC,stamp)==(month>=6&&month<=9),"Season by month");
    }
    check(PowerPolicy.DEFAULT.equals("5"),"Default threshold");
    check(PowerPolicy.below("4.999","5.00"),"Strict decimal comparison");
    check(!PowerPolicy.below("5.00","5"),"At threshold no alert");
    check(!PowerPolicy.below("","5"),"Missing reading never alerts");
    check(!PowerPolicy.below("4.75","3"),"Custom threshold affects reading");
    check(PowerPolicy.below("0","5"),"Zero is a valid low reading");
    check(PowerPolicy.number("5.50",true).equals("5.5"),"Decimal custom threshold");
    check(PowerPolicy.number("5.555",true).isEmpty()&&PowerPolicy.number("10000",true).isEmpty(),"Reject invalid thresholds");
    check(PowerPolicy.notifyOnReading(PowerPolicy.AC,"4","5",startJune,""),"First low reading notifies");
    check(!PowerPolicy.notifyOnReading(PowerPolicy.AC,"4","5",lastSept,"2026"),"Repeated low reading does not notify");
    check(!PowerPolicy.notifyOnReading(PowerPolicy.AC,"4","5",startOct,""),"No AC notification October");
    check(PowerPolicy.notifyOnReading(PowerPolicy.AC,"4","5",nextJune,"2026"),"New season may notify");
    check(PowerPolicy.notifyOnReading(PowerPolicy.LIGHT,"4","5",startOct,""),"Room still alerts outside summer");
    check(!PowerPolicy.notifyOnReading(PowerPolicy.LIGHT,"4","5",startOct,"always"),"Room repeated low stays quiet");
    System.out.println("PASS dorm alerts: 12 months, Beijing boundaries, strict customizable thresholds, seasonal deduplication");
  }
}
