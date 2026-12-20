package cn.campus.pocket;
import java.time.*;import java.util.*;
public class NewFeaturesTest {
 static int checks;static void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}static long at(String s){return LocalDateTime.parse(s).atZone(Planner.ZONE).toInstant().toEpochMilli();}
 static Planner.Event event(String id,String date,String start,String end,int lead){return new Planner.Event(id,"示例课程","示例教室","course",date,start,end,"once",date,lead);}
 public static void main(String[] args){
  ok(OccurrenceRules.schoolId("A12","示例课程",1,3,5).equals("imported-69063cd2"),"same UTF-16 identity as JavaScript");ok(OccurrenceRules.key("id-1","2026-11-02").equals("902d0fee"),"same change key as JavaScript");
  List<Planner.Event> base=Arrays.asList(event("id-1","2026-11-02","10:00","11:00",10),event("id-1","2026-11-09","10:00","11:00",10));
  OccurrenceRules.Change cancel=new OccurrenceRules.Change("id-1","2026-11-02","cancel","","","","","示例课程","course",10);
  List<Planner.Event> rows=OccurrenceRules.apply(base,Arrays.asList(cancel),"2026-11-01","2026-11-30");ok(rows.size()==1&&rows.get(0).date.equals("2026-11-09"),"cancel only one occurrence, keep next week");
  OccurrenceRules.Change move=new OccurrenceRules.Change("id-1","2026-11-02","move","2026-11-04","14:00","15:00","新教室","示例课程","course",7);
  rows=OccurrenceRules.apply(base,Arrays.asList(move),"2026-11-01","2026-11-30");ok(rows.size()==2&&rows.get(1).date.equals("2026-11-04"),"move removes original slot and adds destination");ok(rows.get(1).place.equals("新教室"),"room change belongs to replacement");
  List<Planner.Occurrence> alarms=Planner.upcoming(rows,at("2026-11-02T09:00:00"),new HashSet<String>());ok(alarms.get(0).trigger==at("2026-11-04T13:53:00"),"alarm follows new date/time and lead");
  rows=OccurrenceRules.apply(Collections.<Planner.Event>emptyList(),Arrays.asList(move),"2026-11-04","2026-11-10");ok(rows.size()==1,"source before range still contributes a moved destination");
  rows=OccurrenceRules.apply(base,Collections.<OccurrenceRules.Change>emptyList(),"2026-11-01","2026-11-30");ok(rows.size()==2,"undo restores original by removing override");
  WidgetLogic.State state=WidgetLogic.select(Arrays.asList(event("a","2026-11-02","10:00","11:00",-1),event("b","2026-11-02","14:00","15:00",-1)),at("2026-11-02T10:30:00"));ok(state.ongoing&&state.event.id.equals("a"),"widget works with notification-disabled lead and prioritizes ongoing class");ok(state.nextUpdate==at("2026-11-02T11:00:00"),"widget refreshes on class end");
  state=WidgetLogic.select(Arrays.asList(event("a","2026-11-02","10:00","11:00",10),event("b","2026-11-02","14:00","15:00",10)),at("2026-11-02T11:00:00"));ok(!state.ongoing&&state.event.id.equals("b"),"end boundary switches to next class");
  state=WidgetLogic.select(Collections.<Planner.Event>emptyList(),at("2026-11-02T23:59:00"));ok(state.event==null&&state.nextUpdate==at("2026-11-03T00:00:00"),"empty widget has midnight update");
  rows=OccurrenceRules.apply(base,Arrays.asList(move,cancel),"2026-11-01","2026-11-30");ok(rows.size()==1,"latest change wins without a duplicate moved event");
  System.out.println("PASS "+checks+" single-occurrence/alarm/widget boundary checks");
 }
}
