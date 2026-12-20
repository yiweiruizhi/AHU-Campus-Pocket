package cn.campus.pocket;
import java.time.*;import java.util.*;
public class PlannerTest {
 static int checks=0;static void check(boolean c,String m){checks++;if(!c)throw new AssertionError(m);}
 static long at(String t){return ZonedDateTime.parse(t+"+08:00[Asia/Shanghai]").toInstant().toEpochMilli();}
 public static void main(String[] args){
 Planner.Event exam=new Planner.Event("exam1","考试","A101","exam","2026-10-23","08:00","10:00","once","2026-10-23",15);
 check(Planner.occurs(exam,LocalDate.parse("2026-10-23")),"one-off date");check(!Planner.occurs(exam,LocalDate.parse("2026-10-24")),"one-off doesn't repeat");
 Set<String> sent=new HashSet<String>();List<Planner.Event> events=Arrays.asList(exam);
 List<Planner.Occurrence> a=Planner.upcoming(events,at("2026-10-22T22:00:00"),sent);check(a.size()==1,"next day exam exists");check(a.get(0).trigger==at("2026-10-23T07:45:00"),"lead minutes precise in Shanghai timezone");
 check(!Planner.upcoming(events,at("2026-10-23T08:00:00"),sent).isEmpty(),"at-start reminder remains deliverable");check(Planner.upcoming(events,at("2026-10-23T08:01:00"),sent).isEmpty(),"old started event is not delivered late");sent.add("exam1@2026-10-23");check(Planner.upcoming(events,at("2026-10-22T22:00:00"),sent).isEmpty(),"delivered occurrence cannot repeat");
 exam.lead=-1;check(Planner.upcoming(events,at("2026-10-22T22:00:00"),new HashSet<String>()).isEmpty(),"per-event reminders off");
 Planner.Event weekly=new Planner.Event("w","课程","教室","course","2026-10-23","10:00","11:00","weekly","2026-11-06",10);
 check(!Planner.occurs(weekly,LocalDate.parse("2026-10-16")),"weekly not before first date");check(Planner.occurs(weekly,LocalDate.parse("2026-10-30")),"weekly next occurrence");check(Planner.occurs(weekly,LocalDate.parse("2026-11-06")),"weekly end date inclusive");check(!Planner.occurs(weekly,LocalDate.parse("2026-11-13")),"weekly stops after until");
 check(Planner.upcoming(Arrays.asList(weekly),at("2026-10-22T12:00:00"),new HashSet<String>()).size()==3,"weekly reminders expanded through end");
 Planner.Event second=new Planner.Event("b","另一门","B","course","2026-10-23","10:00","11:00","once","2026-10-23",10);check(Planner.upcoming(Arrays.asList(weekly,second),at("2026-10-23T09:50:00"),new HashSet<String>()).size()==4,"simultaneous reminders retained");
 check(Planner.weekMatches("1~5,8~15周",8)&&!Planner.weekMatches("1~5,8~15周",7),"imported split weeks");check(Planner.weekMatches("1~18周(单)",3)&&!Planner.weekMatches("1~18周(单)",4),"odd weeks");
 System.out.println("PASS "+checks+" reminder planning checks");
 }
}
